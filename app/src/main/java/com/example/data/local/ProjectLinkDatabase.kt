package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserAccountEntity::class,
        ProfileEntity::class,
        SkillEntity::class,
        StudentSkillEntity::class,
        InterestEntity::class,
        StudentInterestEntity::class,
        AvailabilitySlotEntity::class,
        ProjectEntity::class,
        ProjectRequiredSkillEntity::class,
        ProjectInterestEntity::class,
        ProjectMeetingSlotEntity::class,
        ApplicationEntity::class,
        ProjectMemberEntity::class,
        ProjectInvitationEntity::class,
        NotificationEntity::class,
        BetaTestResultEntity::class,
        ProjectTaskEntity::class,
        ProjectMessageEntity::class,
        SavedProjectEntity::class,
        ReportEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ProjectLinkDatabase : RoomDatabase() {
    abstract fun dao(): ProjectLinkDao

    companion object {
        @Volatile
        private var INSTANCE: ProjectLinkDatabase? = null

        fun getInstance(context: Context): ProjectLinkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ProjectLinkDatabase::class.java,
                    "projectlink_ums_normalized.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
