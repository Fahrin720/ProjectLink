package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// 00. AUTHENTICATED ACCOUNTS (16th canonical entity equivalent to auth.users + admin role)
@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserAccountEntity(
    @PrimaryKey val id: String,
    val email: String,
    val passwordHash: String,
    val role: String = "student", // "student" | "admin"
    val isSyntheticDemo: Boolean = true,
    val personaBadge: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

// 01. PROFILES (1-to-0/1 from users, created on onboarding or save_my_profile)
@Entity(
    tableName = "profiles",
    indices = [Index(value = ["discoverable"])]
)
data class ProfileEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val faculty: String,
    val programme: String? = null,
    val yearOfStudy: Int? = null, // 1..8
    val bio: String? = null, // <= 1500 chars
    val avatarUrl: String? = null,
    val weeklyHours: Int? = null, // 0..168
    val preferredProjectTypesCsv: String = "", // comma-separated: Assignment,Competition,Innovation,Community,Other
    val discoverable: Boolean = false,
    val consentAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val preferredProjectTypes: List<String>
        get() = if (preferredProjectTypesCsv.isBlank()) emptyList()
        else preferredProjectTypesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

// 02. SKILL CATALOG
@Entity(
    tableName = "skills",
    indices = [Index(value = ["name"], unique = true)]
)
data class SkillEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String
)

// 03. STUDENT_SKILLS (M:N link, composite PK)
@Entity(
    tableName = "student_skills",
    primaryKeys = ["studentId", "skillId"],
    indices = [Index(value = ["skillId", "studentId"])]
)
data class StudentSkillEntity(
    val studentId: String,
    val skillId: String,
    val proficiency: String = "beginner" // beginner | intermediate | advanced
)

// 04. INTEREST CATALOG
@Entity(
    tableName = "interests",
    indices = [Index(value = ["name"], unique = true)]
)
data class InterestEntity(
    @PrimaryKey val id: String,
    val name: String
)

// 05. STUDENT_INTERESTS (M:N link, composite PK)
@Entity(
    tableName = "student_interests",
    primaryKeys = ["studentId", "interestId"],
    indices = [Index(value = ["interestId", "studentId"])]
)
data class StudentInterestEntity(
    val studentId: String,
    val interestId: String
)

// 06. AVAILABILITY_SLOTS (Weekday 1=Mon..7=Sun, Asia/Kuching local HH:mm)
@Entity(
    tableName = "availability_slots",
    indices = [Index(value = ["studentId", "weekday", "startTime", "endTime"], unique = true)]
)
data class AvailabilitySlotEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val weekday: Int, // 1..7
    val startTime: String, // "HH:mm"
    val endTime: String    // "HH:mm"
)

// 07. PROJECTS
@Entity(
    tableName = "projects",
    indices = [
        Index(value = ["ownerId"]),
        Index(value = ["status", "createdAt"])
    ]
)
data class ProjectEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val title: String,
    val description: String,
    val projectType: String, // Assignment | Competition | Innovation | Community | Other
    val slotsNeeded: Int = 1, // 1..50 (additional teammates excluding owner)
    val minWeeklyHours: Int = 0, // 0..168
    val status: String = "open", // open | closed | completed
    val deadline: String? = null, // YYYY-MM-DD
    val isHiddenByAdmin: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 08. PROJECT_REQUIRED_SKILLS (M:N link, composite PK)
@Entity(
    tableName = "project_required_skills",
    primaryKeys = ["projectId", "skillId"],
    indices = [Index(value = ["skillId"])]
)
data class ProjectRequiredSkillEntity(
    val projectId: String,
    val skillId: String,
    val mandatory: Boolean = true,
    val importance: Int = 3 // 1..5
)

// 09. PROJECT_INTERESTS (M:N link, composite PK)
@Entity(
    tableName = "project_interests",
    primaryKeys = ["projectId", "interestId"],
    indices = [Index(value = ["interestId"])]
)
data class ProjectInterestEntity(
    val projectId: String,
    val interestId: String
)

// 10. PROJECT_MEETING_SLOTS
@Entity(
    tableName = "project_meeting_slots",
    indices = [Index(value = ["projectId", "weekday", "startTime", "endTime"], unique = true)]
)
data class ProjectMeetingSlotEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val weekday: Int, // 1..7
    val startTime: String, // "HH:mm"
    val endTime: String    // "HH:mm"
)

// 11. APPLICATIONS
@Entity(
    tableName = "applications",
    indices = [
        Index(value = ["projectId", "applicantId"], unique = true),
        Index(value = ["applicantId"]),
        Index(value = ["projectId", "status"])
    ]
)
data class ApplicationEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val applicantId: String,
    val note: String? = null,
    val status: String = "pending", // pending | accepted | declined | withdrawn
    val createdAt: Long = System.currentTimeMillis(),
    val respondedAt: Long? = null
)

// 12. PROJECT_MEMBERS
@Entity(
    tableName = "project_members",
    primaryKeys = ["projectId", "studentId"],
    indices = [Index(value = ["studentId"])]
)
data class ProjectMemberEntity(
    val projectId: String,
    val studentId: String,
    val memberRole: String, // owner | member
    val membershipStatus: String = "active", // active | left | removed
    val joinedAt: Long = System.currentTimeMillis()
)

// 13. PROJECT_INVITATIONS
@Entity(
    tableName = "project_invitations",
    indices = [
        Index(value = ["projectId", "inviteeId"], unique = true),
        Index(value = ["inviteeId"]),
        Index(value = ["inviterId"])
    ]
)
data class ProjectInvitationEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val inviterId: String,
    val inviteeId: String,
    val note: String? = null,
    val status: String = "pending", // pending | accepted | declined | cancelled
    val createdAt: Long = System.currentTimeMillis(),
    val respondedAt: Long? = null
)

// 14. NOTIFICATIONS
@Entity(
    tableName = "notifications",
    indices = [Index(value = ["recipientId", "createdAt"])]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    val recipientId: String,
    val eventType: String,
    val targetType: String, // application | invitation | project
    val targetId: String,
    val title: String,
    val summary: String,
    val readAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// 15. BETA_TEST_RESULTS
@Entity(
    tableName = "beta_test_results",
    indices = [Index(value = ["testerId"])]
)
data class BetaTestResultEntity(
    @PrimaryKey val id: String,
    val testerId: String,
    val taskCode: String, // T01..T05
    val success: Boolean,
    val durationSeconds: Int,
    val difficulty1To5: Int, // 1..5
    val comment: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// 16. ADDITIVE EXTENSION: PROJECT_TASKS (Kanban Workspace)
@Entity(
    tableName = "project_tasks",
    indices = [Index(value = ["projectId", "status"])]
)
data class ProjectTaskEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val creatorId: String,
    val assigneeId: String? = null,
    val title: String,
    val description: String = "",
    val priority: String = "Medium", // Low | Medium | High | Critical
    val status: String = "todo", // todo | in_progress | review | done
    val dueAt: String? = null, // YYYY-MM-DD
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 17. ADDITIVE EXTENSION: PROJECT_MESSAGES (Team Chat)
@Entity(
    tableName = "project_messages",
    indices = [Index(value = ["projectId", "createdAt"])]
)
data class ProjectMessageEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val senderId: String,
    val senderName: String,
    val content: String,
    val attachmentName: String? = null,
    val isEdited: Boolean = false,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 18. ADDITIVE EXTENSION: SAVED_PROJECTS (Bookmarks)
@Entity(
    tableName = "saved_projects",
    primaryKeys = ["studentId", "projectId"]
)
data class SavedProjectEntity(
    val studentId: String,
    val projectId: String,
    val savedAt: Long = System.currentTimeMillis()
)

// 19. ADDITIVE EXTENSION: REPORTS (Moderation & Trust)
@Entity(
    tableName = "reports",
    indices = [Index(value = ["status", "createdAt"])]
)
data class ReportEntity(
    @PrimaryKey val id: String,
    val reporterId: String,
    val targetType: String, // project | profile | message
    val targetId: String,
    val targetLabel: String,
    val reason: String,
    val details: String,
    val status: String = "open", // open | resolved | dismissed
    val adminNote: String? = null,
    val resolvedBy: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
)

// DOMAIN COMPOSITE MODELS FOR NORMALIZED JOINS

data class SkillWithProficiency(
    val skill: SkillEntity,
    val proficiency: String // beginner | intermediate | advanced
)

data class RequiredSkillWithDetails(
    val skill: SkillEntity,
    val mandatory: Boolean,
    val importance: Int // 1..5
)

data class TimeWindowSlot(
    val id: String = "",
    val weekday: Int, // 1=Mon..7=Sun
    val startTime: String, // "HH:mm"
    val endTime: String    // "HH:mm"
) {
    val weekdayLabel: String
        get() = when (weekday) {
            1 -> "Mon"
            2 -> "Tue"
            3 -> "Wed"
            4 -> "Thu"
            5 -> "Fri"
            6 -> "Sat"
            7 -> "Sun"
            else -> "Day $weekday"
        }
}

data class FullStudentProfile(
    val profile: ProfileEntity,
    val skills: List<SkillWithProficiency>,
    val interests: List<InterestEntity>,
    val availabilitySlots: List<TimeWindowSlot>,
    val isSyntheticDemo: Boolean = true
)

data class EnrichedProjectMember(
    val member: ProjectMemberEntity,
    val displayName: String,
    val faculty: String,
    val programme: String?
)

data class FullProject(
    val project: ProjectEntity,
    val ownerName: String,
    val ownerFaculty: String,
    val requiredSkills: List<RequiredSkillWithDetails>,
    val interests: List<InterestEntity>,
    val meetingSlots: List<TimeWindowSlot>,
    val activeMembers: List<EnrichedProjectMember>,
    val isSavedByCurrentUser: Boolean = false
) {
    // Non-owner active members count towards slotsNeeded
    val filledMemberSlots: Int
        get() = activeMembers.count { it.member.memberRole == "member" && it.member.membershipStatus == "active" }

    val remainingSlots: Int
        get() = (project.slotsNeeded - filledMemberSlots).coerceAtLeast(0)

    val isFull: Boolean
        get() = filledMemberSlots >= project.slotsNeeded
}

data class EnrichedApplication(
    val application: ApplicationEntity,
    val projectTitle: String,
    val projectType: String,
    val projectOwnerId: String,
    val projectOwnerName: String,
    val applicantName: String,
    val applicantFaculty: String,
    val applicantSkills: List<String>
)

data class EnrichedInvitation(
    val invitation: ProjectInvitationEntity,
    val projectTitle: String,
    val projectType: String,
    val inviterName: String,
    val inviteeName: String,
    val inviteeFaculty: String
)
