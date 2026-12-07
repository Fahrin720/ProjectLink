package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.*
import com.example.domain.matching.MatchingEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class SkillSelectionInput(
    val skillId: String,
    val proficiency: String // beginner | intermediate | advanced
)

data class RequiredSkillInput(
    val skillId: String,
    val mandatory: Boolean = true,
    val importance: Int = 3 // 1..5
)

data class TimeSlotInput(
    val weekday: Int, // 1..7
    val startTime: String, // "HH:mm"
    val endTime: String    // "HH:mm"
)

class ProjectLinkRepository(
    private val db: ProjectLinkDatabase
) {
    val dao: ProjectLinkDao = db.dao()

    private val _currentUserId = MutableStateFlow<String?>(SyntheticSeedData.USER_AISYAH_ID)
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()

    suspend fun ensureSeeded() {
        SyntheticSeedData.seedIfEmpty(dao)
    }

    private fun requireSignedInUser(): String {
        return _currentUserId.value ?: throw IllegalStateException("Please sign in")
    }

    fun switchActiveUser(userId: String?) {
        _currentUserId.value = userId
    }

    suspend fun signInWithEmail(email: String, passwordPlain: String): Result<UserAccountEntity> = runCatching {
        val trimmedEmail = email.trim()
        require(trimmedEmail.isNotEmpty() && passwordPlain.isNotEmpty()) {
            "Email and password are required"
        }
        val existing = dao.getUserByEmail(trimmedEmail)
            ?: throw IllegalArgumentException("No account found for $trimmedEmail")
        _currentUserId.value = existing.id
        existing
    }

    suspend fun signUpNewAccount(
        email: String,
        passwordPlain: String,
        displayName: String,
        faculty: String
    ): Result<UserAccountEntity> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val cleanName = displayName.trim()
        val cleanFaculty = faculty.trim()
        require(cleanEmail.contains("@") && cleanEmail.length >= 5) {
            "Please enter a valid UMS or student email address"
        }
        require(passwordPlain.length >= 6) {
            "Password must be at least 6 characters"
        }
        require(cleanName.length in 2..120) {
            "Display name must be 2–120 characters"
        }
        require(cleanFaculty.length in 2..120) {
            "Faculty must be 2–120 characters"
        }
        if (dao.getUserByEmail(cleanEmail) != null) {
            throw IllegalArgumentException("An account with this email already exists")
        }

        val uid = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val account = UserAccountEntity(
            id = uid,
            email = cleanEmail,
            passwordHash = "sha256-${passwordPlain.hashCode()}",
            role = "student",
            isSyntheticDemo = false,
            personaBadge = "Student • $cleanFaculty",
            createdAt = now
        )
        val initialProfile = ProfileEntity(
            id = uid,
            displayName = cleanName,
            faculty = cleanFaculty,
            programme = null,
            yearOfStudy = 1,
            bio = null,
            weeklyHours = 8,
            preferredProjectTypesCsv = "Innovation,Assignment",
            discoverable = false, // Consent is unchecked by default per spec
            consentAt = null,
            createdAt = now,
            updatedAt = now
        )
        db.withTransaction {
            dao.insertUser(account)
            dao.upsertProfile(initialProfile)
        }
        _currentUserId.value = uid
        account
    }

    fun signOut() {
        _currentUserId.value = null
    }

    private fun validateSlots(slots: List<TimeSlotInput>) {
        require(slots.size <= 30) {
            "Slots must be a list with no more than 30 items"
        }
        for (slot in slots) {
            require(slot.weekday in 1..7) {
                "Invalid slot weekday: ${slot.weekday} (must be 1=Mon..7=Sun)"
            }
            val startMins = MatchingEngine.parseMinutes(slot.startTime)
                ?: throw IllegalArgumentException("Invalid start_time format: ${slot.startTime}")
            val endMins = MatchingEngine.parseMinutes(slot.endTime)
                ?: throw IllegalArgumentException("Invalid end_time format: ${slot.endTime}")
            require(startMins < endMins) {
                "Invalid meeting/availability slot: ${slot.startTime} must be before ${slot.endTime}"
            }
        }
    }

    // =========================================================================
    // CANONICAL RPC 1: save_my_profile(...)
    // Atomic replacement of profiles + student_skills + student_interests + availability_slots
    // =========================================================================
    suspend fun saveMyProfile(
        p_display_name: String,
        p_faculty: String,
        p_programme: String?,
        p_year_of_study: Int?,
        p_bio: String?,
        p_weekly_hours: Int?,
        p_preferred_project_types: List<String>,
        p_discoverable: Boolean,
        p_skills: List<SkillSelectionInput>,
        p_interests: List<String>,
        p_slots: List<TimeSlotInput>
    ): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        val cleanName = p_display_name.trim()
        val cleanFaculty = p_faculty.trim()

        require(cleanName.length in 2..120 && cleanFaculty.length in 2..120) {
            "Display name and faculty must be 2-120 characters"
        }
        if (p_year_of_study != null) {
            require(p_year_of_study in 1..8) { "year_of_study must be 1-8" }
        }
        if (p_weekly_hours != null) {
            require(p_weekly_hours in 0..168) { "weekly_hours must be 0-168" }
        }
        if (p_bio != null) {
            require(p_bio.length <= 1500) { "Bio too long (max 1500 characters)" }
        }
        require(p_skills.size <= 30) { "p_skills must have max 30 items" }
        require(p_interests.size <= 30) { "Maximum 30 interests allowed" }

        val validTypes = setOf("Assignment", "Competition", "Innovation", "Community", "Other")
        require(p_preferred_project_types.size <= 5 && p_preferred_project_types.all { it in validTypes }) {
            "Invalid preferred project type"
        }
        validateSlots(p_slots)

        val validProficiencies = setOf("beginner", "intermediate", "advanced")
        for (skill in p_skills) {
            require(skill.skillId.isNotBlank() && skill.proficiency in validProficiencies) {
                "Each skill needs an existing skill_id and valid proficiency"
            }
        }

        db.withTransaction {
            val now = System.currentTimeMillis()
            val existingProfile = dao.getProfileById(uid)
            val resolvedConsentAt = if (p_discoverable) {
                existingProfile?.consentAt ?: now
            } else {
                null
            }

            val updatedProfile = ProfileEntity(
                id = uid,
                displayName = cleanName,
                faculty = cleanFaculty,
                programme = p_programme?.trim()?.takeIf { it.isNotEmpty() },
                yearOfStudy = p_year_of_study,
                bio = p_bio?.trim()?.takeIf { it.isNotEmpty() },
                avatarUrl = existingProfile?.avatarUrl,
                weeklyHours = p_weekly_hours,
                preferredProjectTypesCsv = p_preferred_project_types.distinct().joinToString(","),
                discoverable = p_discoverable,
                consentAt = resolvedConsentAt,
                createdAt = existingProfile?.createdAt ?: now,
                updatedAt = now
            )
            dao.upsertProfile(updatedProfile)

            dao.deleteStudentSkills(uid)
            val dedupedSkills = p_skills
                .associateBy { it.skillId }
                .values
                .map {
                    StudentSkillEntity(
                        studentId = uid,
                        skillId = it.skillId,
                        proficiency = it.proficiency
                    )
                }
            dao.insertStudentSkills(dedupedSkills)

            dao.deleteStudentInterests(uid)
            val dedupedInterests = p_interests.distinct().map {
                StudentInterestEntity(studentId = uid, interestId = it)
            }
            dao.insertStudentInterests(dedupedInterests)

            dao.deleteStudentAvailabilitySlots(uid)
            val dedupedSlots = p_slots
                .distinctBy { Triple(it.weekday, it.startTime, it.endTime) }
                .map {
                    AvailabilitySlotEntity(
                        id = UUID.randomUUID().toString(),
                        studentId = uid,
                        weekday = it.weekday,
                        startTime = it.startTime,
                        endTime = it.endTime
                    )
                }
            dao.insertAvailabilitySlots(dedupedSlots)
        }
    }

    // =========================================================================
    // CANONICAL RPC 2: create_project(...)
    // Atomic insert of projects + project_required_skills + project_interests +
    // project_meeting_slots + owner project_members row
    // =========================================================================
    suspend fun createProject(
        p_title: String,
        p_description: String,
        p_project_type: String,
        p_slots_needed: Int,
        p_min_weekly_hours: Int,
        p_deadline: String?,
        p_required_skills: List<RequiredSkillInput>,
        p_interests: List<String>,
        p_meeting_slots: List<TimeSlotInput>
    ): Result<String> = runCatching {
        val uid = requireSignedInUser()
        require(dao.getProfileById(uid) != null) {
            "Create your profile before a project"
        }
        val cleanTitle = p_title.trim()
        val cleanDesc = p_description.trim()
        require(cleanTitle.length in 4..150 && cleanDesc.length in 10..5000) {
            "Project title must be 4-150 and description 10-5000 characters"
        }
        val validTypes = setOf("Assignment", "Competition", "Innovation", "Community", "Other")
        require(p_project_type in validTypes) {
            "Unknown project type"
        }
        require(p_slots_needed in 1..50 && p_min_weekly_hours in 0..168) {
            "Invalid team slots or minimum weekly hours"
        }
        require(p_required_skills.size <= 30 && p_interests.size <= 30) {
            "Invalid project skills/interests list"
        }
        for (req in p_required_skills) {
            require(req.skillId.isNotBlank() && req.importance in 1..5) {
                "Invalid required skill"
            }
        }
        validateSlots(p_meeting_slots)

        val projectId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        db.withTransaction {
            dao.upsertProject(
                ProjectEntity(
                    id = projectId,
                    ownerId = uid,
                    title = cleanTitle,
                    description = cleanDesc,
                    projectType = p_project_type,
                    slotsNeeded = p_slots_needed,
                    minWeeklyHours = p_min_weekly_hours,
                    status = "open",
                    deadline = p_deadline?.trim()?.takeIf { it.isNotEmpty() },
                    createdAt = now,
                    updatedAt = now
                )
            )

            dao.insertProjectRequiredSkills(
                p_required_skills.associateBy { it.skillId }.values.map {
                    ProjectRequiredSkillEntity(
                        projectId = projectId,
                        skillId = it.skillId,
                        mandatory = it.mandatory,
                        importance = it.importance
                    )
                }
            )

            dao.insertProjectInterests(
                p_interests.distinct().map {
                    ProjectInterestEntity(projectId = projectId, interestId = it)
                }
            )

            dao.insertProjectMeetingSlots(
                p_meeting_slots.distinctBy { Triple(it.weekday, it.startTime, it.endTime) }.map {
                    ProjectMeetingSlotEntity(
                        id = UUID.randomUUID().toString(),
                        projectId = projectId,
                        weekday = it.weekday,
                        startTime = it.startTime,
                        endTime = it.endTime
                    )
                }
            )

            dao.upsertProjectMember(
                ProjectMemberEntity(
                    projectId = projectId,
                    studentId = uid,
                    memberRole = "owner",
                    membershipStatus = "active",
                    joinedAt = now
                )
            )
        }
        projectId
    }

    // =========================================================================
    // CANONICAL RPC 3: apply_to_project(p_project_id, p_note)
    // =========================================================================
    suspend fun applyToProject(
        p_project_id: String,
        p_note: String?
    ): Result<String> = runCatching {
        val uid = requireSignedInUser()
        val applicantProfile = dao.getProfileById(uid)
            ?: throw IllegalStateException("Complete profile first")
        val cleanNote = p_note?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanNote != null) {
            require(cleanNote.length <= 500) { "Message too long (max 500 chars)" }
        }

        var createdAppId = ""
        db.withTransaction {
            val project = dao.getProjectById(p_project_id)
                ?: throw IllegalArgumentException("Project not found")
            require(project.status == "open" && !project.isHiddenByAdmin) {
                "Project is not open"
            }
            require(project.ownerId != uid) {
                "Cannot join your own project through application"
            }
            val filled = dao.countActiveNonOwnerMembers(p_project_id)
            require(filled < project.slotsNeeded) {
                "Project team is full"
            }
            val existingMember = dao.getProjectMember(p_project_id, uid)
            require(existingMember == null || existingMember.membershipStatus != "active") {
                "Already a member"
            }
            val existingApp = dao.getApplicationByProjectAndApplicant(p_project_id, uid)
            require(existingApp == null) {
                "You have already applied to this project"
            }

            createdAppId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            dao.insertApplication(
                ApplicationEntity(
                    id = createdAppId,
                    projectId = p_project_id,
                    applicantId = uid,
                    note = cleanNote,
                    status = "pending",
                    createdAt = now
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    recipientId = project.ownerId,
                    eventType = "application_received",
                    targetType = "application",
                    targetId = createdAppId,
                    title = "New Application Received",
                    summary = "${applicantProfile.displayName} applied to ${project.title}.",
                    createdAt = now
                )
            )
        }
        createdAppId
    }

    // =========================================================================
    // CANONICAL RPC 4: decide_application(p_application_id, p_decision)
    // =========================================================================
    suspend fun decideApplication(
        p_application_id: String,
        p_decision: String
    ): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        require(p_decision == "accepted" || p_decision == "declined") {
            "Decision must be accepted or declined"
        }

        db.withTransaction {
            val app = dao.getApplicationById(p_application_id)
                ?: throw IllegalArgumentException("Application not found")
            val project = dao.getProjectById(app.projectId)
                ?: throw IllegalArgumentException("Project not found")
            require(project.ownerId == uid) {
                "Only project owner can decide"
            }
            require(app.status == "pending") {
                "Application already processed"
            }

            val now = System.currentTimeMillis()
            if (p_decision == "accepted") {
                require(project.status == "open") { "Project no longer open" }
                val filled = dao.countActiveNonOwnerMembers(project.id)
                require(filled < project.slotsNeeded) { "Team is full" }
                val existingMember = dao.getProjectMember(project.id, app.applicantId)
                require(existingMember == null || existingMember.membershipStatus != "active") {
                    "Already a member"
                }

                dao.upsertProjectMember(
                    ProjectMemberEntity(
                        projectId = project.id,
                        studentId = app.applicantId,
                        memberRole = "member",
                        membershipStatus = "active",
                        joinedAt = now
                    )
                )

                // Sync any pending invitation for the same candidate
                val pendingInvite = dao.getInvitationByProjectAndInvitee(project.id, app.applicantId)
                if (pendingInvite != null && pendingInvite.status == "pending") {
                    dao.updateInvitation(
                        pendingInvite.copy(status = "accepted", respondedAt = now)
                    )
                }
            }

            dao.updateApplication(
                app.copy(status = p_decision, respondedAt = now)
            )

            dao.insertNotification(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    recipientId = app.applicantId,
                    eventType = "application_$p_decision",
                    targetType = "application",
                    targetId = app.id,
                    title = "Application ${p_decision.replaceFirstChar { it.uppercase() }}",
                    summary = "Your application to ${project.title} was $p_decision.",
                    createdAt = now
                )
            )
        }
    }

    // =========================================================================
    // CANONICAL RPC 5: withdraw_application(p_application_id)
    // =========================================================================
    suspend fun withdrawApplication(
        p_application_id: String
    ): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        db.withTransaction {
            val app = dao.getApplicationById(p_application_id)
                ?: throw IllegalArgumentException("Application not found or unauthorized")
            require(app.applicantId == uid) {
                "Application not found or unauthorized"
            }
            require(app.status == "pending") {
                "Only pending applications can be withdrawn"
            }
            dao.updateApplication(
                app.copy(status = "withdrawn", respondedAt = System.currentTimeMillis())
            )
        }
    }

    // =========================================================================
    // CANONICAL RPC 6: invite_candidate(p_project_id, p_invitee_id, p_note)
    // =========================================================================
    suspend fun inviteCandidate(
        p_project_id: String,
        p_invitee_id: String,
        p_note: String?
    ): Result<String> = runCatching {
        val uid = requireSignedInUser()
        val inviterProfile = dao.getProfileById(uid)
            ?: throw IllegalStateException("Complete profile first")
        val cleanNote = p_note?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanNote != null) {
            require(cleanNote.length <= 500) { "Message too long (max 500 chars)" }
        }

        var invitationId = ""
        db.withTransaction {
            val project = dao.getProjectById(p_project_id)
                ?: throw IllegalArgumentException("Not owner of an open project")
            require(project.ownerId == uid && project.status == "open") {
                "Not owner of an open project"
            }
            val filled = dao.countActiveNonOwnerMembers(p_project_id)
            require(filled < project.slotsNeeded) {
                "Team is full"
            }
            require(p_invitee_id.isNotBlank() && p_invitee_id != uid) {
                "Candidate unavailable or has not consented to discovery"
            }
            val inviteeProfile = dao.getProfileById(p_invitee_id)
            require(inviteeProfile != null && inviteeProfile.discoverable && inviteeProfile.consentAt != null) {
                "Candidate unavailable or has not consented to discovery"
            }
            val existingMember = dao.getProjectMember(p_project_id, p_invitee_id)
            require(existingMember == null || existingMember.membershipStatus != "active") {
                "Candidate already joined"
            }
            val existingInvite = dao.getInvitationByProjectAndInvitee(p_project_id, p_invitee_id)
            require(existingInvite == null) {
                "Candidate has already been invited to this project"
            }

            invitationId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            dao.insertInvitation(
                ProjectInvitationEntity(
                    id = invitationId,
                    projectId = p_project_id,
                    inviterId = uid,
                    inviteeId = p_invitee_id,
                    note = cleanNote,
                    status = "pending",
                    createdAt = now
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    recipientId = p_invitee_id,
                    eventType = "project_invitation",
                    targetType = "invitation",
                    targetId = invitationId,
                    title = "Project Invitation Received",
                    summary = "${inviterProfile.displayName} invited you to join ${project.title}.",
                    createdAt = now
                )
            )
        }
        invitationId
    }

    // =========================================================================
    // CANONICAL RPC 7: respond_invitation(p_invitation_id, p_decision)
    // =========================================================================
    suspend fun respondInvitation(
        p_invitation_id: String,
        p_decision: String
    ): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        require(p_decision == "accepted" || p_decision == "declined") {
            "Decision must be accepted or declined"
        }

        db.withTransaction {
            val invitation = dao.getInvitationById(p_invitation_id)
                ?: throw IllegalArgumentException("Invitation not found")
            val project = dao.getProjectById(invitation.projectId)
                ?: throw IllegalArgumentException("Project not found")
            require(invitation.inviteeId == uid) {
                "Not your invitation"
            }
            require(invitation.status == "pending") {
                "Invitation already processed"
            }

            val now = System.currentTimeMillis()
            if (p_decision == "accepted") {
                require(project.status == "open") { "Project no longer open" }
                val filled = dao.countActiveNonOwnerMembers(project.id)
                require(filled < project.slotsNeeded) { "Team full" }
                val existingMember = dao.getProjectMember(project.id, uid)
                require(existingMember == null || existingMember.membershipStatus != "active") {
                    "Already a member"
                }

                dao.upsertProjectMember(
                    ProjectMemberEntity(
                        projectId = project.id,
                        studentId = uid,
                        memberRole = "member",
                        membershipStatus = "active",
                        joinedAt = now
                    )
                )

                val pendingApp = dao.getApplicationByProjectAndApplicant(project.id, uid)
                if (pendingApp != null && pendingApp.status == "pending") {
                    dao.updateApplication(
                        pendingApp.copy(status = "accepted", respondedAt = now)
                    )
                }
            }

            dao.updateInvitation(
                invitation.copy(status = p_decision, respondedAt = now)
            )
            val inviteeName = dao.getProfileById(uid)?.displayName ?: "Candidate"
            dao.insertNotification(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    recipientId = invitation.inviterId,
                    eventType = "invitation_$p_decision",
                    targetType = "invitation",
                    targetId = invitation.id,
                    title = "Invitation ${p_decision.replaceFirstChar { it.uppercase() }}",
                    summary = "$inviteeName $p_decision your invitation to ${project.title}.",
                    createdAt = now
                )
            )
        }
    }

    // =========================================================================
    // CANONICAL RPC 8: set_project_status(p_project_id, p_status)
    // =========================================================================
    suspend fun setProjectStatus(
        p_project_id: String,
        p_status: String
    ): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        require(p_status in setOf("open", "closed", "completed")) {
            "Invalid project status"
        }
        db.withTransaction {
            val project = dao.getProjectById(p_project_id)
                ?: throw IllegalArgumentException("Not project owner")
            require(project.ownerId == uid) {
                "Not project owner"
            }
            dao.upsertProject(
                project.copy(status = p_status, updatedAt = System.currentTimeMillis())
            )
        }
    }

    // =========================================================================
    // CANONICAL RPC 9: cancel_invitation(p_invitation_id)
    // =========================================================================
    suspend fun cancelInvitation(
        p_invitation_id: String
    ): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        db.withTransaction {
            val invitation = dao.getInvitationById(p_invitation_id)
                ?: throw IllegalArgumentException("Invitation not found")
            val project = dao.getProjectById(invitation.projectId)
                ?: throw IllegalArgumentException("Not project owner")
            require(project.ownerId == uid) {
                "Not project owner"
            }
            require(invitation.status == "pending") {
                "Invitation already processed"
            }
            val now = System.currentTimeMillis()
            dao.updateInvitation(
                invitation.copy(status = "cancelled", respondedAt = now)
            )
            dao.insertNotification(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    recipientId = invitation.inviteeId,
                    eventType = "invitation_cancelled",
                    targetType = "invitation",
                    targetId = invitation.id,
                    title = "Invitation Cancelled",
                    summary = "The invitation to ${project.title} was cancelled by the owner.",
                    createdAt = now
                )
            )
        }
    }

    // =========================================================================
    // CANONICAL RPC 10: leave_project(p_project_id)
    // =========================================================================
    suspend fun leaveProject(
        p_project_id: String
    ): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        db.withTransaction {
            val member = dao.getProjectMember(p_project_id, uid)
            require(member != null && member.memberRole == "member" && member.membershipStatus == "active") {
                "Only active non-owner members can leave"
            }
            dao.upsertProjectMember(
                member.copy(membershipStatus = "left")
            )
        }
    }

    // =========================================================================
    // CANONICAL RPC 11: mark_notification_read(p_notification_id)
    // =========================================================================
    suspend fun markNotificationRead(
        p_notification_id: String
    ): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        val updatedCount = dao.markNotificationRead(
            notificationId = p_notification_id,
            recipientId = uid,
            readAt = System.currentTimeMillis()
        )
        require(updatedCount > 0) { "Notification not found" }
    }

    suspend fun markAllNotificationsRead(): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        dao.markAllNotificationsRead(uid, System.currentTimeMillis())
    }

    // =========================================================================
    // WORKSPACE, CHAT, BOOKMARKS, BETA FEEDBACK & MODERATION EXTENSIONS
    // =========================================================================
    private suspend fun requireActiveTeamMembership(projectId: String, uid: String): ProjectEntity {
        val project = dao.getProjectById(projectId)
            ?: throw IllegalArgumentException("Project not found")
        if (project.ownerId == uid) return project
        val member = dao.getProjectMember(projectId, uid)
        require(member != null && member.membershipStatus == "active") {
            "Access denied: Only active project team members can access workspace tasks and chat"
        }
        return project
    }

    suspend fun createTask(
        projectId: String,
        title: String,
        description: String,
        priority: String,
        assigneeId: String?,
        dueAt: String?
    ): Result<String> = runCatching {
        val uid = requireSignedInUser()
        val project = requireActiveTeamMembership(projectId, uid)
        require(project.status != "completed") {
            "Completed projects are read-only for new tasks"
        }
        val cleanTitle = title.trim()
        require(cleanTitle.length in 3..150) { "Task title must be 3-150 characters" }

        val taskId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.upsertTask(
            ProjectTaskEntity(
                id = taskId,
                projectId = projectId,
                creatorId = uid,
                assigneeId = assigneeId,
                title = cleanTitle,
                description = description.trim(),
                priority = priority,
                status = "todo",
                dueAt = dueAt?.trim()?.takeIf { it.isNotEmpty() },
                position = 0,
                createdAt = now,
                updatedAt = now
            )
        )
        if (assigneeId != null && assigneeId != uid) {
            dao.insertNotification(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    recipientId = assigneeId,
                    eventType = "task_assigned",
                    targetType = "project",
                    targetId = projectId,
                    title = "New Task Assigned",
                    summary = "Assigned '$cleanTitle' in ${project.title}.",
                    createdAt = now
                )
            )
        }
        taskId
    }

    suspend fun updateTaskStatus(taskId: String, newStatus: String): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        require(newStatus in setOf("todo", "in_progress", "review", "done")) {
            "Invalid task status"
        }
        val task = dao.getTaskById(taskId) ?: throw IllegalArgumentException("Task not found")
        requireActiveTeamMembership(task.projectId, uid)
        dao.upsertTask(task.copy(status = newStatus, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteTask(taskId: String): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        val task = dao.getTaskById(taskId) ?: throw IllegalArgumentException("Task not found")
        val project = requireActiveTeamMembership(task.projectId, uid)
        require(project.ownerId == uid || task.creatorId == uid) {
            "Only project owner or task creator can delete a task"
        }
        dao.deleteTaskById(taskId)
    }

    suspend fun sendTeamMessage(
        projectId: String,
        content: String,
        attachmentName: String? = null
    ): Result<String> = runCatching {
        val uid = requireSignedInUser()
        requireActiveTeamMembership(projectId, uid)
        val cleanContent = content.trim()
        require(cleanContent.length in 1..1500) { "Message must be 1-1500 characters" }
        val senderProfile = dao.getProfileById(uid)
        val msgId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.upsertMessage(
            ProjectMessageEntity(
                id = msgId,
                projectId = projectId,
                senderId = uid,
                senderName = senderProfile?.displayName ?: "Team Member",
                content = cleanContent,
                attachmentName = attachmentName?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = now,
                updatedAt = now
            )
        )
        msgId
    }

    suspend fun deleteTeamMessage(messageId: String): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        val msg = dao.getMessageById(messageId) ?: throw IllegalArgumentException("Message not found")
        val project = requireActiveTeamMembership(msg.projectId, uid)
        require(msg.senderId == uid || project.ownerId == uid) {
            "Can only delete your own message"
        }
        dao.upsertMessage(
            msg.copy(
                content = "[Message removed]",
                isDeleted = true,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeProjectMember(projectId: String, memberStudentId: String): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        val project = dao.getProjectById(projectId) ?: throw IllegalArgumentException("Project not found")
        require(project.ownerId == uid) { "Only the project owner can remove a member" }
        require(memberStudentId != uid) { "Owner cannot remove themselves" }
        val member = dao.getProjectMember(projectId, memberStudentId)
            ?: throw IllegalArgumentException("Member not found")
        dao.upsertProjectMember(member.copy(membershipStatus = "removed"))
    }

    suspend fun toggleSavedProject(projectId: String): Result<Boolean> = runCatching {
        val uid = requireSignedInUser()
        val existing = dao.getSavedProject(uid, projectId)
        if (existing != null) {
            dao.deleteSavedProject(uid, projectId)
            false
        } else {
            dao.insertSavedProject(SavedProjectEntity(studentId = uid, projectId = projectId))
            true
        }
    }

    suspend fun submitBetaFeedback(
        taskCode: String,
        success: Boolean,
        durationSeconds: Int,
        difficulty1To5: Int,
        comment: String?
    ): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        require(taskCode in setOf("T01", "T02", "T03", "T04", "T05")) {
            "Task code must be T01..T05"
        }
        require(durationSeconds in 0..86400) { "Duration must be 0..86400 seconds" }
        require(difficulty1To5 in 1..5) { "Difficulty must be 1..5" }
        val cleanComment = comment?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanComment != null) {
            require(cleanComment.length <= 1000) { "Comment max 1000 characters" }
        }
        dao.insertBetaResult(
            BetaTestResultEntity(
                id = UUID.randomUUID().toString(),
                testerId = uid,
                taskCode = taskCode,
                success = success,
                durationSeconds = durationSeconds,
                difficulty1To5 = difficulty1To5,
                comment = cleanComment,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetLabel: String,
        reason: String,
        details: String
    ): Result<Unit> = runCatching {
        val uid = requireSignedInUser()
        require(targetType in setOf("project", "profile", "message")) { "Invalid report target type" }
        require(reason.isNotBlank()) { "Please select a reason" }
        dao.upsertReport(
            ReportEntity(
                id = UUID.randomUUID().toString(),
                reporterId = uid,
                targetType = targetType,
                targetId = targetId,
                targetLabel = targetLabel.trim(),
                reason = reason.trim(),
                details = details.trim().take(1000),
                status = "open",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun requireAdminUser(): String {
        val uid = requireSignedInUser()
        val user = dao.getUserById(uid)
        require(user != null && user.role == "admin") {
            "Access denied: Moderator/Admin privileges required"
        }
        return uid
    }

    suspend fun resolveReportAsAdmin(
        reportId: String,
        newStatus: String,
        adminNote: String,
        hideTargetProject: Boolean = false
    ): Result<Unit> = runCatching {
        val adminUid = requireAdminUser()
        require(newStatus in setOf("resolved", "dismissed")) { "Invalid resolution status" }
        require(adminNote.trim().length >= 3) { "Explicit moderation reason is required" }

        db.withTransaction {
            val report = dao.getReportById(reportId)
                ?: throw IllegalArgumentException("Report not found")
            val now = System.currentTimeMillis()
            dao.upsertReport(
                report.copy(
                    status = newStatus,
                    adminNote = adminNote.trim(),
                    resolvedBy = adminUid,
                    resolvedAt = now
                )
            )
            if (hideTargetProject && report.targetType == "project") {
                val proj = dao.getProjectById(report.targetId)
                if (proj != null) {
                    dao.upsertProject(proj.copy(isHiddenByAdmin = true, updatedAt = now))
                }
            }
        }
    }

    suspend fun toggleProjectVisibilityAsAdmin(projectId: String): Result<Boolean> = runCatching {
        requireAdminUser()
        val proj = dao.getProjectById(projectId) ?: throw IllegalArgumentException("Project not found")
        val updated = proj.copy(
            isHiddenByAdmin = !proj.isHiddenByAdmin,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProject(updated)
        updated.isHiddenByAdmin
    }
}
