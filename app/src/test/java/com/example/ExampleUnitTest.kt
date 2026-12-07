package com.example

import com.example.data.local.*
import com.example.domain.matching.MatchingEngine
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    private val skillReact = SkillEntity("sk-react", "React", "Programming")
    private val skillTs = SkillEntity("sk-ts", "TypeScript", "Programming")
    private val skillUi = SkillEntity("sk-ui", "UI/UX Design", "Design")
    private val intInnov = InterestEntity("in-innov", "Innovation")
    private val intWeb = InterestEntity("in-web", "Web Development")

    private fun makeProject(
        ownerId: String = "owner-1",
        status: String = "open",
        slotsNeeded: Int = 2,
        minHours: Int = 6,
        activeMemberIds: List<String> = emptyList()
    ): FullProject {
        val members = listOf(
            EnrichedProjectMember(
                ProjectMemberEntity("proj-1", ownerId, "owner", "active"),
                "Owner",
                "FCI",
                null
            )
        ) + activeMemberIds.map { mid ->
            EnrichedProjectMember(
                ProjectMemberEntity("proj-1", mid, "member", "active"),
                "Member $mid",
                "FCI",
                null
            )
        }
        return FullProject(
            project = ProjectEntity(
                id = "proj-1",
                ownerId = ownerId,
                title = "UMS Shuttle Tracker",
                description = "Campus shuttle arrival tracker for UMS students",
                projectType = "Innovation",
                slotsNeeded = slotsNeeded,
                minWeeklyHours = minHours,
                status = status
            ),
            ownerName = "Aisyah",
            ownerFaculty = "FCI",
            requiredSkills = listOf(
                RequiredSkillWithDetails(skillReact, mandatory = true, importance = 5),
                RequiredSkillWithDetails(skillUi, mandatory = false, importance = 5)
            ),
            interests = listOf(intInnov, intWeb),
            meetingSlots = listOf(
                TimeWindowSlot("m1", weekday = 6, startTime = "10:00", endTime = "12:00")
            ),
            activeMembers = members
        )
    }

    private fun makeStudent(
        id: String = "stud-1",
        discoverable: Boolean = true,
        consentAt: Long? = 1000L,
        weeklyHours: Int = 10,
        hasMandatoryReact: Boolean = true,
        hasOptionalUi: Boolean = true,
        slots: List<TimeWindowSlot> = listOf(
            TimeWindowSlot("s1", weekday = 6, startTime = "10:00", endTime = "12:00")
        )
    ): FullStudentProfile {
        val skills = mutableListOf<SkillWithProficiency>()
        if (hasMandatoryReact) skills.add(SkillWithProficiency(skillReact, "advanced"))
        if (hasOptionalUi) skills.add(SkillWithProficiency(skillUi, "intermediate"))
        return FullStudentProfile(
            profile = ProfileEntity(
                id = id,
                displayName = "Candidate $id",
                faculty = "FCI",
                weeklyHours = weeklyHours,
                preferredProjectTypesCsv = "Innovation,Competition",
                discoverable = discoverable,
                consentAt = consentAt
            ),
            skills = skills,
            interests = listOf(intInnov, intWeb),
            availabilitySlots = slots
        )
    }

    @Test
    fun `perfect match achieves 100 percent heuristic score with 40-25-20-15 breakdown`() {
        val project = makeProject()
        val student = makeStudent()
        val eval = MatchingEngine.evaluate(student, project, checkCandidateConsent = true)

        assertTrue(eval.isEligible)
        assertEquals(100, eval.breakdown.totalScorePercent)
        assertEquals(40.0, eval.breakdown.skillScorePoints, 0.01)
        assertEquals(25.0, eval.breakdown.interestScorePoints, 0.01)
        assertEquals(20.0, eval.breakdown.scheduleScorePoints, 0.01)
        assertEquals(15.0, eval.breakdown.goalScorePoints, 0.01)
    }

    @Test
    fun `missing mandatory skill marks candidate ineligible`() {
        val project = makeProject()
        val student = makeStudent(hasMandatoryReact = false, hasOptionalUi = true)
        val eval = MatchingEngine.evaluate(student, project, checkCandidateConsent = true)

        assertFalse(eval.isEligible)
        assertTrue(eval.ineligibilityReasons.any { it.contains("Missing mandatory skill") })
        assertEquals(20.0, eval.breakdown.skillScorePoints, 0.01)
    }

    @Test
    fun `overlapping availability slots are merged and never double counted`() {
        val projectSlots = listOf(
            TimeWindowSlot("p1", weekday = 6, startTime = "10:00", endTime = "12:00")
        )
        // Two overlapping student slots covering 10:00..11:30 and 10:30..12:00
        val studentSlots = listOf(
            TimeWindowSlot("s1", weekday = 6, startTime = "10:00", endTime = "11:30"),
            TimeWindowSlot("s2", weekday = 6, startTime = "10:30", endTime = "12:00")
        )
        val (overlapMins, requiredMins, _) = MatchingEngine.computeScheduleOverlap(studentSlots, projectSlots)
        assertEquals(120, requiredMins)
        assertEquals(120, overlapMins)
    }

    @Test
    fun `non-consenting student is excluded from candidate discovery`() {
        val project = makeProject()
        val consenting = makeStudent(id = "c1", discoverable = true, consentAt = 12345L)
        val optedOut = makeStudent(id = "c2", discoverable = false, consentAt = null)

        val ranked = MatchingEngine.rankCandidatesForProject(
            project = project,
            allProfiles = listOf(consenting, optedOut),
            pendingApplicantIdsForProject = emptySet(),
            pendingInviteeIdsForProject = emptySet(),
            includeIneligibleForOwnerDiagnostics = true
        )
        assertEquals(1, ranked.size)
        assertEquals("c1", ranked.first().student.profile.id)
    }
}
