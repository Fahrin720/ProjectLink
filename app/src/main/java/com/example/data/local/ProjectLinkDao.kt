package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectLinkDao {

    // --- USERS ---
    @Query("SELECT * FROM users ORDER BY createdAt ASC")
    fun observeAllUsers(): Flow<List<UserAccountEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserAccountEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserAccountEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserAccountEntity>)

    // --- PROFILES ---
    @Query("SELECT * FROM profiles ORDER BY displayName ASC")
    fun observeAllProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE id = :studentId LIMIT 1")
    suspend fun getProfileById(studentId: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfiles(profiles: List<ProfileEntity>)

    // --- SKILLS & STUDENT_SKILLS ---
    @Query("SELECT * FROM skills ORDER BY category ASC, name ASC")
    fun observeAllSkills(): Flow<List<SkillEntity>>

    @Query("SELECT * FROM skills ORDER BY category ASC, name ASC")
    suspend fun getAllSkills(): List<SkillEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSkills(skills: List<SkillEntity>)

    @Query("SELECT * FROM student_skills")
    fun observeAllStudentSkills(): Flow<List<StudentSkillEntity>>

    @Query("SELECT * FROM student_skills WHERE studentId = :studentId")
    suspend fun getStudentSkills(studentId: String): List<StudentSkillEntity>

    @Query("DELETE FROM student_skills WHERE studentId = :studentId")
    suspend fun deleteStudentSkills(studentId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentSkills(items: List<StudentSkillEntity>)

    // --- INTERESTS & STUDENT_INTERESTS ---
    @Query("SELECT * FROM interests ORDER BY name ASC")
    fun observeAllInterests(): Flow<List<InterestEntity>>

    @Query("SELECT * FROM interests ORDER BY name ASC")
    suspend fun getAllInterests(): List<InterestEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertInterests(interests: List<InterestEntity>)

    @Query("SELECT * FROM student_interests")
    fun observeAllStudentInterests(): Flow<List<StudentInterestEntity>>

    @Query("SELECT * FROM student_interests WHERE studentId = :studentId")
    suspend fun getStudentInterests(studentId: String): List<StudentInterestEntity>

    @Query("DELETE FROM student_interests WHERE studentId = :studentId")
    suspend fun deleteStudentInterests(studentId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentInterests(items: List<StudentInterestEntity>)

    // --- AVAILABILITY_SLOTS ---
    @Query("SELECT * FROM availability_slots ORDER BY weekday ASC, startTime ASC")
    fun observeAllAvailabilitySlots(): Flow<List<AvailabilitySlotEntity>>

    @Query("SELECT * FROM availability_slots WHERE studentId = :studentId ORDER BY weekday ASC, startTime ASC")
    suspend fun getStudentAvailabilitySlots(studentId: String): List<AvailabilitySlotEntity>

    @Query("DELETE FROM availability_slots WHERE studentId = :studentId")
    suspend fun deleteStudentAvailabilitySlots(studentId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAvailabilitySlots(slots: List<AvailabilitySlotEntity>)

    // --- PROJECTS & NORMALIZED JOINS ---
    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectById(projectId: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjects(projects: List<ProjectEntity>)

    @Query("SELECT * FROM project_required_skills")
    fun observeAllProjectRequiredSkills(): Flow<List<ProjectRequiredSkillEntity>>

    @Query("SELECT * FROM project_required_skills WHERE projectId = :projectId")
    suspend fun getProjectRequiredSkills(projectId: String): List<ProjectRequiredSkillEntity>

    @Query("DELETE FROM project_required_skills WHERE projectId = :projectId")
    suspend fun deleteProjectRequiredSkills(projectId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjectRequiredSkills(items: List<ProjectRequiredSkillEntity>)

    @Query("SELECT * FROM project_interests")
    fun observeAllProjectInterests(): Flow<List<ProjectInterestEntity>>

    @Query("SELECT * FROM project_interests WHERE projectId = :projectId")
    suspend fun getProjectInterests(projectId: String): List<ProjectInterestEntity>

    @Query("DELETE FROM project_interests WHERE projectId = :projectId")
    suspend fun deleteProjectInterests(projectId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjectInterests(items: List<ProjectInterestEntity>)

    @Query("SELECT * FROM project_meeting_slots ORDER BY weekday ASC, startTime ASC")
    fun observeAllProjectMeetingSlots(): Flow<List<ProjectMeetingSlotEntity>>

    @Query("SELECT * FROM project_meeting_slots WHERE projectId = :projectId ORDER BY weekday ASC, startTime ASC")
    suspend fun getProjectMeetingSlots(projectId: String): List<ProjectMeetingSlotEntity>

    @Query("DELETE FROM project_meeting_slots WHERE projectId = :projectId")
    suspend fun deleteProjectMeetingSlots(projectId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjectMeetingSlots(slots: List<ProjectMeetingSlotEntity>)

    // --- APPLICATIONS ---
    @Query("SELECT * FROM applications ORDER BY createdAt DESC")
    fun observeAllApplications(): Flow<List<ApplicationEntity>>

    @Query("SELECT * FROM applications WHERE id = :applicationId LIMIT 1")
    suspend fun getApplicationById(applicationId: String): ApplicationEntity?

    @Query("SELECT * FROM applications WHERE projectId = :projectId AND applicantId = :applicantId LIMIT 1")
    suspend fun getApplicationByProjectAndApplicant(projectId: String, applicantId: String): ApplicationEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertApplication(application: ApplicationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApplications(applications: List<ApplicationEntity>)

    @Update
    suspend fun updateApplication(application: ApplicationEntity)

    // --- PROJECT_MEMBERS ---
    @Query("SELECT * FROM project_members ORDER BY joinedAt ASC")
    fun observeAllProjectMembers(): Flow<List<ProjectMemberEntity>>

    @Query("SELECT * FROM project_members WHERE projectId = :projectId AND studentId = :studentId LIMIT 1")
    suspend fun getProjectMember(projectId: String, studentId: String): ProjectMemberEntity?

    @Query("SELECT COUNT(*) FROM project_members WHERE projectId = :projectId AND memberRole = 'member' AND membershipStatus = 'active'")
    suspend fun countActiveNonOwnerMembers(projectId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProjectMember(member: ProjectMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjectMembers(members: List<ProjectMemberEntity>)

    // --- PROJECT_INVITATIONS ---
    @Query("SELECT * FROM project_invitations ORDER BY createdAt DESC")
    fun observeAllInvitations(): Flow<List<ProjectInvitationEntity>>

    @Query("SELECT * FROM project_invitations WHERE id = :invitationId LIMIT 1")
    suspend fun getInvitationById(invitationId: String): ProjectInvitationEntity?

    @Query("SELECT * FROM project_invitations WHERE projectId = :projectId AND inviteeId = :inviteeId LIMIT 1")
    suspend fun getInvitationByProjectAndInvitee(projectId: String, inviteeId: String): ProjectInvitationEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInvitation(invitation: ProjectInvitationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvitations(invitations: List<ProjectInvitationEntity>)

    @Update
    suspend fun updateInvitation(invitation: ProjectInvitationEntity)

    // --- NOTIFICATIONS ---
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeAllNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE id = :notificationId LIMIT 1")
    suspend fun getNotificationById(notificationId: String): NotificationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(notifications: List<NotificationEntity>)

    @Query("UPDATE notifications SET readAt = :readAt WHERE id = :notificationId AND recipientId = :recipientId")
    suspend fun markNotificationRead(notificationId: String, recipientId: String, readAt: Long): Int

    @Query("UPDATE notifications SET readAt = :readAt WHERE recipientId = :recipientId AND readAt IS NULL")
    suspend fun markAllNotificationsRead(recipientId: String, readAt: Long)

    // --- BETA_TEST_RESULTS ---
    @Query("SELECT * FROM beta_test_results ORDER BY createdAt DESC")
    fun observeAllBetaResults(): Flow<List<BetaTestResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBetaResult(result: BetaTestResultEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBetaResults(results: List<BetaTestResultEntity>)

    // --- PROJECT_TASKS ---
    @Query("SELECT * FROM project_tasks ORDER BY position ASC, createdAt ASC")
    fun observeAllProjectTasks(): Flow<List<ProjectTaskEntity>>

    @Query("SELECT * FROM project_tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): ProjectTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: ProjectTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<ProjectTaskEntity>)

    @Query("DELETE FROM project_tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)

    // --- PROJECT_MESSAGES ---
    @Query("SELECT * FROM project_messages ORDER BY createdAt ASC")
    fun observeAllProjectMessages(): Flow<List<ProjectMessageEntity>>

    @Query("SELECT * FROM project_messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): ProjectMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: ProjectMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ProjectMessageEntity>)

    // --- SAVED_PROJECTS ---
    @Query("SELECT * FROM saved_projects")
    fun observeAllSavedProjects(): Flow<List<SavedProjectEntity>>

    @Query("SELECT * FROM saved_projects WHERE studentId = :studentId AND projectId = :projectId LIMIT 1")
    suspend fun getSavedProject(studentId: String, projectId: String): SavedProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedProject(saved: SavedProjectEntity)

    @Query("DELETE FROM saved_projects WHERE studentId = :studentId AND projectId = :projectId")
    suspend fun deleteSavedProject(studentId: String, projectId: String)

    // --- REPORTS ---
    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun observeAllReports(): Flow<List<ReportEntity>>

    @Query("SELECT * FROM reports WHERE id = :reportId LIMIT 1")
    suspend fun getReportById(reportId: String): ReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReport(report: ReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReports(reports: List<ReportEntity>)
}
