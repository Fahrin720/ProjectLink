package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.ProjectLinkRepository
import com.example.data.repository.RequiredSkillInput
import com.example.data.repository.SkillSelectionInput
import com.example.data.repository.TimeSlotInput
import com.example.domain.matching.MatchEvaluation
import com.example.domain.matching.MatchingEngine
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppScreen {
    LANDING,
    DASHBOARD,
    PROJECTS,
    PROJECT_DETAIL,
    MATCH_HUB,
    REQUESTS,
    PROFILE,
    FEEDBACK_AND_ADMIN
}

data class ProjectLinkUiState(
    val isLoading: Boolean = true,
    val activeScreen: AppScreen = AppScreen.DASHBOARD,
    val selectedProjectId: String? = SyntheticSeedData.PROJ_SHUTTLE_ID,
    val selectedProjectForCandidateMatchId: String? = SyntheticSeedData.PROJ_SHUTTLE_ID,
    val includeIneligibleCandidatesForOwner: Boolean = false,
    val currentUser: UserAccountEntity? = null,
    val currentFullProfile: FullStudentProfile? = null,
    val allUsers: List<UserAccountEntity> = emptyList(),
    val allSkills: List<SkillEntity> = emptyList(),
    val allInterests: List<InterestEntity> = emptyList(),
    val discoverableStudents: List<FullStudentProfile> = emptyList(),
    val allProjects: List<FullProject> = emptyList(),
    val myOwnedProjects: List<FullProject> = emptyList(),
    val myJoinedProjects: List<FullProject> = emptyList(),
    val savedProjects: List<FullProject> = emptyList(),
    val recommendedProjectsForMe: List<MatchEvaluation> = emptyList(),
    val candidateMatchesForSelectedProject: List<MatchEvaluation> = emptyList(),
    val myOutgoingApplications: List<EnrichedApplication> = emptyList(),
    val incomingApplicationsToMyProjects: List<EnrichedApplication> = emptyList(),
    val myIncomingInvitations: List<EnrichedInvitation> = emptyList(),
    val mySentInvitations: List<EnrichedInvitation> = emptyList(),
    val myNotifications: List<NotificationEntity> = emptyList(),
    val unreadNotificationCount: Int = 0,
    val tasksForSelectedProject: List<ProjectTaskEntity> = emptyList(),
    val messagesForSelectedProject: List<ProjectMessageEntity> = emptyList(),
    val allBetaResults: List<BetaTestResultEntity> = emptyList(),
    val allReports: List<ReportEntity> = emptyList(),
    val statusMessage: String? = null,
    val isErrorStatus: Boolean = false
)

private data class RawDbSnapshot(
    val users: List<UserAccountEntity>,
    val profiles: List<ProfileEntity>,
    val skills: List<SkillEntity>,
    val studentSkills: List<StudentSkillEntity>,
    val interests: List<InterestEntity>,
    val studentInterests: List<StudentInterestEntity>,
    val availabilitySlots: List<AvailabilitySlotEntity>,
    val projects: List<ProjectEntity>,
    val projectReqSkills: List<ProjectRequiredSkillEntity>,
    val projectInterests: List<ProjectInterestEntity>,
    val projectMeetingSlots: List<ProjectMeetingSlotEntity>,
    val applications: List<ApplicationEntity>,
    val members: List<ProjectMemberEntity>,
    val invitations: List<ProjectInvitationEntity>,
    val notifications: List<NotificationEntity>,
    val betaResults: List<BetaTestResultEntity>,
    val tasks: List<ProjectTaskEntity>,
    val messages: List<ProjectMessageEntity>,
    val savedProjects: List<SavedProjectEntity>,
    val reports: List<ReportEntity>
)

private data class NavLocalState(
    val screen: AppScreen = AppScreen.DASHBOARD,
    val selectedProjectId: String? = SyntheticSeedData.PROJ_SHUTTLE_ID,
    val selectedOwnerMatchProjectId: String? = SyntheticSeedData.PROJ_SHUTTLE_ID,
    val showIneligibleDiagnostics: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

class ProjectLinkViewModel(
    private val repository: ProjectLinkRepository
) : ViewModel() {

    private val _navState = MutableStateFlow(NavLocalState())
    private val _uiState = MutableStateFlow(ProjectLinkUiState())
    val uiState: StateFlow<ProjectLinkUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            observeNormalizedGraph()
        }
    }

    private fun observeNormalizedGraph() {
        val dao = repository.dao

        val catalogAndProfileFlow = combine(
            dao.observeAllUsers(),
            dao.observeAllProfiles(),
            dao.observeAllSkills(),
            dao.observeAllStudentSkills(),
            dao.observeAllInterests()
        ) { users, profiles, skills, studentSkills, interests ->
             Quintuple(users, profiles, skills, studentSkills, interests)
        }

        val studentAndProjectFlow = combine(
            dao.observeAllStudentInterests(),
            dao.observeAllAvailabilitySlots(),
            dao.observeAllProjects(),
            dao.observeAllProjectRequiredSkills(),
            dao.observeAllProjectInterests()
        ) { studentInterests, availSlots, projects, projReqSkills, projInterests ->
            Quintuple(studentInterests, availSlots, projects, projReqSkills, projInterests)
        }

        val collabFlow = combine(
            dao.observeAllProjectMeetingSlots(),
            dao.observeAllApplications(),
            dao.observeAllProjectMembers(),
            dao.observeAllInvitations(),
            dao.observeAllNotifications()
        ) { meetingSlots, apps, members, invites, notifs ->
            Quintuple(meetingSlots, apps, members, invites, notifs)
        }

        val workspaceAndAdminFlow = combine(
            dao.observeAllBetaResults(),
            dao.observeAllProjectTasks(),
            dao.observeAllProjectMessages(),
            dao.observeAllSavedProjects(),
            dao.observeAllReports()
        ) { beta, tasks, messages, saved, reports ->
            Quintuple(beta, tasks, messages, saved, reports)
        }

        val rawSnapshotFlow = combine(
            catalogAndProfileFlow,
            studentAndProjectFlow,
            collabFlow,
            workspaceAndAdminFlow
        ) { g1, g2, g3, g4 ->
            RawDbSnapshot(
                users = g1.a,
                profiles = g1.b,
                skills = g1.c,
                studentSkills = g1.d,
                interests = g1.e,
                studentInterests = g2.a,
                availabilitySlots = g2.b,
                projects = g2.c,
                projectReqSkills = g2.d,
                projectInterests = g2.e,
                projectMeetingSlots = g3.a,
                applications = g3.b,
                members = g3.c,
                invitations = g3.d,
                notifications = g3.e,
                betaResults = g4.a,
                tasks = g4.b,
                messages = g4.c,
                savedProjects = g4.d,
                reports = g4.e
            )
        }

        viewModelScope.launch {
            combine(
                rawSnapshotFlow,
                repository.currentUserId,
                _navState
            ) { raw, activeUid, nav ->
                buildUiState(raw, activeUid, nav)
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    private fun buildUiState(
        raw: RawDbSnapshot,
        activeUid: String?,
        nav: NavLocalState
    ): ProjectLinkUiState {
        val skillMap = raw.skills.associateBy { it.id }
        val interestMap = raw.interests.associateBy { it.id }
        val userMap = raw.users.associateBy { it.id }
        val profileMap = raw.profiles.associateBy { it.id }

        val fullProfiles = raw.profiles.map { prof ->
            val studSkills = raw.studentSkills
                .filter { it.studentId == prof.id }
                .mapNotNull { ss ->
                    skillMap[ss.skillId]?.let { SkillWithProficiency(it, ss.proficiency) }
                }
            val studInterests = raw.studentInterests
                .filter { it.studentId == prof.id }
                .mapNotNull { si -> interestMap[si.interestId] }
            val slots = raw.availabilitySlots
                .filter { it.studentId == prof.id }
                .map { TimeWindowSlot(it.id, it.weekday, it.startTime, it.endTime) }
            FullStudentProfile(
                profile = prof,
                skills = studSkills,
                interests = studInterests,
                availabilitySlots = slots,
                isSyntheticDemo = userMap[prof.id]?.isSyntheticDemo ?: true
            )
        }
        val fullProfileMap = fullProfiles.associateBy { it.profile.id }

        val savedIdsForCurrentUser = raw.savedProjects
            .filter { it.studentId == activeUid }
            .map { it.projectId }
            .toSet()

        val fullProjects = raw.projects.map { proj ->
            val ownerProf = profileMap[proj.ownerId]
            val reqSkills = raw.projectReqSkills
                .filter { it.projectId == proj.id }
                .mapNotNull { prs ->
                    skillMap[prs.skillId]?.let {
                        RequiredSkillWithDetails(it, prs.mandatory, prs.importance)
                    }
                }
            val projInts = raw.projectInterests
                .filter { it.projectId == proj.id }
                .mapNotNull { pi -> interestMap[pi.interestId] }
            val mSlots = raw.projectMeetingSlots
                .filter { it.projectId == proj.id }
                .map { TimeWindowSlot(it.id, it.weekday, it.startTime, it.endTime) }
            val activeMembers = raw.members
                .filter { it.projectId == proj.id && it.membershipStatus == "active" }
                .map { m ->
                    val mp = profileMap[m.studentId]
                    EnrichedProjectMember(
                        member = m,
                        displayName = mp?.displayName ?: "UMS Student",
                        faculty = mp?.faculty ?: "UMS",
                        programme = mp?.programme
                    )
                }

            FullProject(
                project = proj,
                ownerName = ownerProf?.displayName ?: "Project Owner",
                ownerFaculty = ownerProf?.faculty ?: "UMS",
                requiredSkills = reqSkills,
                interests = projInts,
                meetingSlots = mSlots,
                activeMembers = activeMembers,
                isSavedByCurrentUser = proj.id in savedIdsForCurrentUser
            )
        }
        val fullProjectMap = fullProjects.associateBy { it.project.id }

        val currentUser = activeUid?.let { userMap[it] }
        val currentFullProfile = activeUid?.let { fullProfileMap[it] }

        // Privacy enforcement: Only discoverable profiles with non-null consentAt are listed publicly
        val discoverableStudents = fullProfiles.filter {
            it.profile.discoverable && it.profile.consentAt != null
        }

        val visibleProjects = if (currentUser?.role == "admin") {
            fullProjects
        } else {
            fullProjects.filter { !it.project.isHiddenByAdmin || it.project.ownerId == activeUid }
        }

        val myOwnedProjects = fullProjects.filter { it.project.ownerId == activeUid }
        val myJoinedProjects = fullProjects.filter { fp ->
            fp.activeMembers.any { it.member.studentId == activeUid && it.member.membershipStatus == "active" }
        }
        val savedProjects = visibleProjects.filter { it.isSavedByCurrentUser }

        val pendingAppProjectIdsForMe = raw.applications
            .filter { it.applicantId == activeUid && it.status == "pending" }
            .map { it.projectId }
            .toSet()
        val pendingInvProjectIdsForMe = raw.invitations
            .filter { it.inviteeId == activeUid && it.status == "pending" }
            .map { it.projectId }
            .toSet()

        val recommendedProjectsForMe = if (currentFullProfile != null) {
            MatchingEngine.rankProjectsForStudent(
                student = currentFullProfile,
                allProjects = visibleProjects,
                pendingAppliedProjectIds = pendingAppProjectIdsForMe,
                pendingInvitedProjectIds = pendingInvProjectIdsForMe,
                includeIneligible = false
            )
        } else {
            emptyList()
        }

        val resolvedOwnerMatchProject = nav.selectedOwnerMatchProjectId
            ?.let { fullProjectMap[it] }
            ?.takeIf { it.project.ownerId == activeUid }
            ?: myOwnedProjects.firstOrNull()
            ?: visibleProjects.firstOrNull()

        val candidateMatchesForSelectedProject = if (resolvedOwnerMatchProject != null) {
            val pendingApps = raw.applications
                .filter { it.projectId == resolvedOwnerMatchProject.project.id && it.status == "pending" }
                .map { it.applicantId }
                .toSet()
            val pendingInvs = raw.invitations
                .filter { it.projectId == resolvedOwnerMatchProject.project.id && it.status == "pending" }
                .map { it.inviteeId }
                .toSet()

            MatchingEngine.rankCandidatesForProject(
                project = resolvedOwnerMatchProject,
                allProfiles = fullProfiles,
                pendingApplicantIdsForProject = pendingApps,
                pendingInviteeIdsForProject = pendingInvs,
                includeIneligibleForOwnerDiagnostics = nav.showIneligibleDiagnostics
            )
        } else {
            emptyList()
        }

        val enrichedApps = raw.applications.mapNotNull { app ->
            val proj = fullProjectMap[app.projectId] ?: return@mapNotNull null
            val applicant = fullProfileMap[app.applicantId]
            EnrichedApplication(
                application = app,
                projectTitle = proj.project.title,
                projectType = proj.project.projectType,
                projectOwnerId = proj.project.ownerId,
                projectOwnerName = proj.ownerName,
                applicantName = applicant?.profile?.displayName ?: "Student",
                applicantFaculty = applicant?.profile?.faculty ?: "UMS",
                applicantSkills = applicant?.skills?.map { "${it.skill.name} (${it.proficiency})" } ?: emptyList()
            )
        }

        val myOutgoingApplications = enrichedApps.filter { it.application.applicantId == activeUid }
        val incomingApplicationsToMyProjects = enrichedApps.filter { it.projectOwnerId == activeUid }

        val enrichedInvites = raw.invitations.mapNotNull { inv ->
            val proj = fullProjectMap[inv.projectId] ?: return@mapNotNull null
            val inviter = profileMap[inv.inviterId]
            val invitee = profileMap[inv.inviteeId]
            EnrichedInvitation(
                invitation = inv,
                projectTitle = proj.project.title,
                projectType = proj.project.projectType,
                inviterName = inviter?.displayName ?: "Project Owner",
                inviteeName = invitee?.displayName ?: "Candidate",
                inviteeFaculty = invitee?.faculty ?: "UMS"
            )
        }

        val myIncomingInvitations = enrichedInvites.filter { it.invitation.inviteeId == activeUid }
        val mySentInvitations = enrichedInvites.filter { it.invitation.inviterId == activeUid }

        val myNotifications = raw.notifications.filter { it.recipientId == activeUid }
        val unreadCount = myNotifications.count { it.readAt == null }

        val selectedProjectId = nav.selectedProjectId ?: visibleProjects.firstOrNull()?.project?.id
        val selectedProject = selectedProjectId?.let { fullProjectMap[it] }
        val isMemberOfSelected = selectedProject != null && (
            selectedProject.project.ownerId == activeUid ||
                selectedProject.activeMembers.any {
                    it.member.studentId == activeUid && it.member.membershipStatus == "active"
                } ||
                currentUser?.role == "admin"
            )

        val tasksForSelected = if (isMemberOfSelected && selectedProjectId != null) {
            raw.tasks.filter { it.projectId == selectedProjectId }
        } else {
            emptyList()
        }

        val messagesForSelected = if (isMemberOfSelected && selectedProjectId != null) {
            raw.messages.filter { it.projectId == selectedProjectId }
        } else {
            emptyList()
        }

        val resolvedScreen = if (activeUid == null) AppScreen.LANDING else nav.screen

        return ProjectLinkUiState(
            isLoading = false,
            activeScreen = resolvedScreen,
            selectedProjectId = selectedProjectId,
            selectedProjectForCandidateMatchId = resolvedOwnerMatchProject?.project?.id,
            includeIneligibleCandidatesForOwner = nav.showIneligibleDiagnostics,
            currentUser = currentUser,
            currentFullProfile = currentFullProfile,
            allUsers = raw.users,
            allSkills = raw.skills,
            allInterests = raw.interests,
            discoverableStudents = discoverableStudents,
            allProjects = visibleProjects,
            myOwnedProjects = myOwnedProjects,
            myJoinedProjects = myJoinedProjects,
            savedProjects = savedProjects,
            recommendedProjectsForMe = recommendedProjectsForMe,
            candidateMatchesForSelectedProject = candidateMatchesForSelectedProject,
            myOutgoingApplications = myOutgoingApplications,
            incomingApplicationsToMyProjects = incomingApplicationsToMyProjects,
            myIncomingInvitations = myIncomingInvitations,
            mySentInvitations = mySentInvitations,
            myNotifications = myNotifications,
            unreadNotificationCount = unreadCount,
            tasksForSelectedProject = tasksForSelected,
            messagesForSelectedProject = messagesForSelected,
            allBetaResults = raw.betaResults,
            allReports = raw.reports,
            statusMessage = nav.statusMessage,
            isErrorStatus = nav.isError
        )
    }

    fun navigateTo(screen: AppScreen, projectId: String? = null) {
        _navState.update {
            it.copy(
                screen = screen,
                selectedProjectId = projectId ?: it.selectedProjectId
            )
        }
    }

    fun openProjectDetail(projectId: String) {
        _navState.update {
            it.copy(
                screen = AppScreen.PROJECT_DETAIL,
                selectedProjectId = projectId
            )
        }
    }

    fun selectOwnerProjectForCandidateMatching(projectId: String) {
        _navState.update { it.copy(selectedOwnerMatchProjectId = projectId) }
    }

    fun toggleIneligibleDiagnostics(enabled: Boolean) {
        _navState.update { it.copy(showIneligibleDiagnostics = enabled) }
    }

    fun clearStatusMessage() {
        _navState.update { it.copy(statusMessage = null, isError = false) }
    }

    private fun postResultMessage(result: Result<*>, successText: String) {
        result.fold(
            onSuccess = {
                _navState.update { s -> s.copy(statusMessage = successText, isError = false) }
            },
            onFailure = { err ->
                _navState.update { s ->
                    s.copy(
                        statusMessage = err.message ?: "Operation failed",
                        isError = true
                    )
                }
            }
        )
    }

    // --- AUTH & PERSONA SWITCHING ---
    fun switchDemoPersona(userId: String) {
        repository.switchActiveUser(userId)
        _navState.update {
            it.copy(
                screen = AppScreen.DASHBOARD,
                statusMessage = "Switched active session persona",
                isError = false
            )
        }
    }

    fun signIn(email: String, passwordPlain: String) {
        viewModelScope.launch {
            val res = repository.signInWithEmail(email, passwordPlain)
            res.fold(
                onSuccess = { acc ->
                    _navState.update {
                        it.copy(
                            screen = AppScreen.DASHBOARD,
                            statusMessage = "Signed in as ${acc.email}",
                            isError = false
                        )
                    }
                },
                onFailure = { err ->
                    _navState.update {
                        it.copy(statusMessage = err.message ?: "Sign in failed", isError = true)
                    }
                }
            )
        }
    }

    fun signUp(email: String, passwordPlain: String, displayName: String, faculty: String) {
        viewModelScope.launch {
            val res = repository.signUpNewAccount(email, passwordPlain, displayName, faculty)
            res.fold(
                onSuccess = {
                    _navState.update {
                        it.copy(
                            screen = AppScreen.PROFILE,
                            statusMessage = "Account created! Complete your skills, availability, and discovery consent.",
                            isError = false
                        )
                    }
                },
                onFailure = { err ->
                    _navState.update {
                        it.copy(statusMessage = err.message ?: "Registration failed", isError = true)
                    }
                }
            )
        }
    }

    fun signOut() {
        repository.signOut()
        _navState.update {
            it.copy(
                screen = AppScreen.LANDING,
                statusMessage = "Signed out safely",
                isError = false
            )
        }
    }

    // --- 11 CANONICAL RPC ACTIONS ---
    fun saveMyProfile(
        displayName: String,
        faculty: String,
        programme: String?,
        yearOfStudy: Int?,
        bio: String?,
        weeklyHours: Int?,
        preferredProjectTypes: List<String>,
        discoverable: Boolean,
        skills: List<SkillSelectionInput>,
        interests: List<String>,
        slots: List<TimeSlotInput>
    ) {
        viewModelScope.launch {
            val res = repository.saveMyProfile(
                p_display_name = displayName,
                p_faculty = faculty,
                p_programme = programme,
                p_year_of_study = yearOfStudy,
                p_bio = bio,
                p_weekly_hours = weeklyHours,
                p_preferred_project_types = preferredProjectTypes,
                p_discoverable = discoverable,
                p_skills = skills,
                p_interests = interests,
                p_slots = slots
            )
            postResultMessage(
                res,
                "save_my_profile RPC succeeded: Normalized profile, skills, interests & Asia/Kuching slots saved."
            )
        }
    }

    fun createProject(
        title: String,
        description: String,
        projectType: String,
        slotsNeeded: Int,
        minWeeklyHours: Int,
        deadline: String?,
        requiredSkills: List<RequiredSkillInput>,
        interests: List<String>,
        meetingSlots: List<TimeSlotInput>
    ) {
        viewModelScope.launch {
            val res = repository.createProject(
                p_title = title,
                p_description = description,
                p_project_type = projectType,
                p_slots_needed = slotsNeeded,
                p_min_weekly_hours = minWeeklyHours,
                p_deadline = deadline,
                p_required_skills = requiredSkills,
                p_interests = interests,
                p_meeting_slots = meetingSlots
            )
            res.fold(
                onSuccess = { newId ->
                    _navState.update {
                        it.copy(
                            screen = AppScreen.PROJECT_DETAIL,
                            selectedProjectId = newId,
                            selectedOwnerMatchProjectId = newId,
                            statusMessage = "create_project RPC succeeded: Project published & owner membership assigned.",
                            isError = false
                        )
                    }
                },
                onFailure = { err ->
                    _navState.update {
                        it.copy(statusMessage = err.message ?: "Could not create project", isError = true)
                    }
                }
            )
        }
    }

    fun applyToProject(projectId: String, note: String?) {
        viewModelScope.launch {
            val res = repository.applyToProject(projectId, note)
            postResultMessage(res, "apply_to_project RPC succeeded: Application submitted (pending owner review).")
        }
    }

    fun decideApplication(applicationId: String, decision: String) {
        viewModelScope.launch {
            val res = repository.decideApplication(applicationId, decision)
            postResultMessage(res, "decide_application RPC succeeded: Application marked $decision.")
        }
    }

    fun withdrawApplication(applicationId: String) {
        viewModelScope.launch {
            val res = repository.withdrawApplication(applicationId)
            postResultMessage(res, "withdraw_application RPC succeeded: Pending application withdrawn.")
        }
    }

    fun inviteCandidate(projectId: String, inviteeId: String, note: String?) {
        viewModelScope.launch {
            val res = repository.inviteCandidate(projectId, inviteeId, note)
            postResultMessage(res, "invite_candidate RPC succeeded: Invitation sent to consenting student.")
        }
    }

    fun respondInvitation(invitationId: String, decision: String) {
        viewModelScope.launch {
            val res = repository.respondInvitation(invitationId, decision)
            postResultMessage(res, "respond_invitation RPC succeeded: Invitation $decision.")
        }
    }

    fun setProjectStatus(projectId: String, status: String) {
        viewModelScope.launch {
            val res = repository.setProjectStatus(projectId, status)
            postResultMessage(res, "set_project_status RPC succeeded: Project status updated to '$status'.")
        }
    }

    fun cancelInvitation(invitationId: String) {
        viewModelScope.launch {
            val res = repository.cancelInvitation(invitationId)
            postResultMessage(res, "cancel_invitation RPC succeeded: Pending invitation cancelled.")
        }
    }

    fun leaveProject(projectId: String) {
        viewModelScope.launch {
            val res = repository.leaveProject(projectId)
            postResultMessage(res, "leave_project RPC succeeded: You have left the project team.")
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            val res = repository.markAllNotificationsRead()
            postResultMessage(res, "All notifications marked as read.")
        }
    }

    // --- WORKSPACE, BOOKMARKS, FEEDBACK & MODERATION ---
    fun createTask(
        projectId: String,
        title: String,
        description: String,
        priority: String,
        assigneeId: String?,
        dueAt: String?
    ) {
        viewModelScope.launch {
            val res = repository.createTask(projectId, title, description, priority, assigneeId, dueAt)
            postResultMessage(res, "Task added to project Kanban board.")
        }
    }

    fun updateTaskStatus(taskId: String, newStatus: String) {
        viewModelScope.launch {
            val res = repository.updateTaskStatus(taskId, newStatus)
            postResultMessage(res, "Task moved to ${newStatus.replace('_', ' ').uppercase()}.")
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val res = repository.deleteTask(taskId)
            postResultMessage(res, "Task deleted.")
        }
    }

    fun sendTeamMessage(projectId: String, content: String, attachmentName: String? = null) {
        viewModelScope.launch {
            val res = repository.sendTeamMessage(projectId, content, attachmentName)
            if (res.isFailure) {
                postResultMessage(res, "")
            }
        }
    }

    fun deleteTeamMessage(messageId: String) {
        viewModelScope.launch {
            val res = repository.deleteTeamMessage(messageId)
            postResultMessage(res, "Message removed.")
        }
    }

    fun removeProjectMember(projectId: String, memberStudentId: String) {
        viewModelScope.launch {
            val res = repository.removeProjectMember(projectId, memberStudentId)
            postResultMessage(res, "Team member removed from project.")
        }
    }

    fun toggleSavedProject(projectId: String) {
        viewModelScope.launch {
            val res = repository.toggleSavedProject(projectId)
            res.onSuccess { isSaved ->
                _navState.update {
                    it.copy(
                        statusMessage = if (isSaved) "Project bookmarked to Saved list." else "Removed from Saved list.",
                        isError = false
                    )
                }
            }
        }
    }

    fun submitBetaFeedback(
        taskCode: String,
        success: Boolean,
        durationSeconds: Int,
        difficulty1To5: Int,
        comment: String?
    ) {
        viewModelScope.launch {
            val res = repository.submitBetaFeedback(taskCode, success, durationSeconds, difficulty1To5, comment)
            postResultMessage(res, "Beta evaluation task $taskCode recorded in beta_test_results.")
        }
    }

    fun submitReport(
        targetType: String,
        targetId: String,
        targetLabel: String,
        reason: String,
        details: String
    ) {
        viewModelScope.launch {
            val res = repository.submitReport(targetType, targetId, targetLabel, reason, details)
            postResultMessage(res, "Report submitted to Moderator queue.")
        }
    }

    fun resolveReportAsAdmin(
        reportId: String,
        newStatus: String,
        adminNote: String,
        hideTargetProject: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.resolveReportAsAdmin(reportId, newStatus, adminNote, hideTargetProject)
            postResultMessage(res, "Moderation decision logged ($newStatus).")
        }
    }

    fun toggleProjectVisibilityAsAdmin(projectId: String) {
        viewModelScope.launch {
            val res = repository.toggleProjectVisibilityAsAdmin(projectId)
            res.fold(
                onSuccess = { hidden ->
                    _navState.update {
                        it.copy(
                            statusMessage = if (hidden) "Project hidden by moderator." else "Project restored by moderator.",
                            isError = false
                        )
                    }
                },
                onFailure = { err ->
                    _navState.update {
                        it.copy(statusMessage = err.message ?: "Admin action failed", isError = true)
                    }
                }
            )
        }
    }

    class Factory(private val repository: ProjectLinkRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProjectLinkViewModel(repository) as T
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)
