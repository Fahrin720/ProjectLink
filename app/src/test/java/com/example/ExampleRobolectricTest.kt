package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ProjectLinkDatabase
import com.example.data.local.SyntheticSeedData
import com.example.data.repository.ProjectLinkRepository
import com.example.data.repository.RequiredSkillInput
import com.example.data.repository.SkillSelectionInput
import com.example.data.repository.TimeSlotInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: ProjectLinkDatabase
    private lateinit var repository: ProjectLinkRepository

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ProjectLinkDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ProjectLinkRepository(db)
        repository.ensureSeeded()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read app_name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("ProjectLinkUMS", context.getString(R.string.app_name))
    }

    @Test
    fun `15-step end-to-end RPC and authorization integration verification`() = runBlocking {
        val dao = db.dao()

        // 1. User A signs in, calls save_my_profile, normalized rows saved without duplicates
        repository.switchActiveUser(SyntheticSeedData.USER_AISYAH_ID)
        val saveRes = repository.saveMyProfile(
            p_display_name = "Aisyah Hakim Updated",
            p_faculty = "Faculty of Computing and Informatics (FCI)",
            p_programme = "HC00 — Software Engineering",
            p_year_of_study = 3,
            p_bio = "Updated normalized profile bio",
            p_weekly_hours = 15,
            p_preferred_project_types = listOf("Innovation", "Competition"),
            p_discoverable = true,
            p_skills = listOf(
                SkillSelectionInput("sk-05-backend", "advanced"),
                SkillSelectionInput("sk-05-backend", "advanced"), // duplicate input deduped
                SkillSelectionInput("sk-13-sql", "advanced")
            ),
            p_interests = listOf("in-01-tech", "in-02-innov", "in-01-tech"),
            p_slots = listOf(
                TimeSlotInput(6, "10:00", "12:00"),
                TimeSlotInput(6, "10:00", "12:00")
            )
        )
        assertTrue(saveRes.isSuccess)
        assertEquals(2, dao.getStudentSkills(SyntheticSeedData.USER_AISYAH_ID).size)
        assertEquals(2, dao.getStudentInterests(SyntheticSeedData.USER_AISYAH_ID).size)
        assertEquals(1, dao.getStudentAvailabilitySlots(SyntheticSeedData.USER_AISYAH_ID).size)

        // 2. A creates project with capacity=1; owner receives project_members owner entry
        val createRes = repository.createProject(
            p_title = "Sabah Smart Flood Sensor Grid",
            p_description = "IoT and web dashboard for flash flood alerts across Kota Kinabalu.",
            p_project_type = "Innovation",
            p_slots_needed = 1, // 1 additional teammate slot
            p_min_weekly_hours = 6,
            p_deadline = "2026-12-30",
            p_required_skills = listOf(RequiredSkillInput("sk-01-uiux", mandatory = true, importance = 5)),
            p_interests = listOf("in-02-innov"),
            p_meeting_slots = listOf(TimeSlotInput(6, "10:00", "12:00"))
        )
        assertTrue(createRes.isSuccess)
        val newProjId = createRes.getOrThrow()
        val ownerMember = dao.getProjectMember(newProjId, SyntheticSeedData.USER_AISYAH_ID)
        assertNotNull(ownerMember)
        assertEquals("owner", ownerMember?.memberRole)

        // 3. B (Daniel) cannot apply to own project, and applies to A's open project -> pending
        repository.switchActiveUser(SyntheticSeedData.USER_DANIEL_ID)
        val selfApply = repository.applyToProject(SyntheticSeedData.PROJ_FINTECH_ID, "Self apply")
        assertTrue(selfApply.isFailure)

        val applyRes = repository.applyToProject(newProjId, "Excited to contribute UI/UX!")
        assertTrue(applyRes.isSuccess)
        val appId = applyRes.getOrThrow()
        assertEquals("pending", dao.getApplicationById(appId)?.status)

        // Duplicate application to same project is rejected
        val dupApply = repository.applyToProject(newProjId, "Applying twice")
        assertTrue(dupApply.isFailure)

        // 4. Unauthorized C (Nurul) cannot decide on B's application
        repository.switchActiveUser(SyntheticSeedData.USER_NURUL_ID)
        val unauthorizedDecide = repository.decideApplication(appId, "accepted")
        assertTrue(unauthorizedDecide.isFailure)

        // 5. A accepts B's application -> membership added once, status = accepted
        repository.switchActiveUser(SyntheticSeedData.USER_AISYAH_ID)
        val acceptRes = repository.decideApplication(appId, "accepted")
        assertTrue(acceptRes.isSuccess)
        assertEquals("accepted", dao.getApplicationById(appId)?.status)
        assertEquals(1, dao.countActiveNonOwnerMembers(newProjId))

        // 6. Capacity enforcement: project has slots_needed=1 and now has 1 active member, so inviting C fails with Team is full
        val overCapacityInvite = repository.inviteCandidate(
            newProjId,
            SyntheticSeedData.USER_NURUL_ID,
            "Join full team"
        )
        assertTrue(overCapacityInvite.isFailure)

        // 7. Non-consenting student D (Hafiz, discoverable=false) cannot be invited to any project
        val inviteOptOut = repository.inviteCandidate(
            SyntheticSeedData.PROJ_SHUTTLE_ID,
            SyntheticSeedData.USER_HAFIZ_ID,
            "Trying to invite opted-out student"
        )
        assertTrue(inviteOptOut.isFailure)

        // 8. Team chat and task creation: non-member D is rejected, active member B succeeds
        repository.switchActiveUser(SyntheticSeedData.USER_HAFIZ_ID)
        assertTrue(repository.sendTeamMessage(newProjId, "Unauthorized message").isFailure)
        assertTrue(repository.createTask(newProjId, "Unauthorized task", "", "Low", null, null).isFailure)

        repository.switchActiveUser(SyntheticSeedData.USER_DANIEL_ID)
        assertTrue(repository.sendTeamMessage(newProjId, "Hello team from Daniel!").isSuccess)
        assertTrue(repository.createTask(newProjId, "Design Flood Sensor Cards", "", "High", null, null).isSuccess)

        // 9. Member B leaves project; owner A cannot leave own project
        assertTrue(repository.leaveProject(newProjId).isSuccess)
        assertEquals(0, dao.countActiveNonOwnerMembers(newProjId))

        repository.switchActiveUser(SyntheticSeedData.USER_AISYAH_ID)
        assertTrue(repository.leaveProject(newProjId).isFailure)

        // 10. Admin tools reject normal students and succeed for Moderator
        assertTrue(repository.toggleProjectVisibilityAsAdmin(newProjId).isFailure)
        repository.switchActiveUser(SyntheticSeedData.USER_ADMIN_ID)
        assertTrue(repository.toggleProjectVisibilityAsAdmin(newProjId).isSuccess)

        // 11. Sign out clears active user and blocks writes
        repository.signOut()
        assertNull(repository.currentUserId.first())
        assertTrue(repository.applyToProject(SyntheticSeedData.PROJ_SHUTTLE_ID, "Logged out").isFailure)
    }
}
