package com.example.domain.matching

import com.example.data.local.FullProject
import com.example.data.local.FullStudentProfile
import com.example.data.local.TimeWindowSlot
import kotlin.math.roundToInt

data class MatchBreakdown(
    val totalScorePercent: Int, // 0..100
    val skillScorePoints: Double, // out of 40.0
    val interestScorePoints: Double, // out of 25.0
    val scheduleScorePoints: Double, // out of 20.0
    val goalScorePoints: Double, // out of 15.0
    val matchedSkillNames: List<String>,
    val missingMandatorySkillNames: List<String>,
    val missingOptionalSkillNames: List<String>,
    val sharedInterestNames: List<String>,
    val overlappingSlotDescriptions: List<String>,
    val totalOverlapMinutes: Int,
    val totalRequiredMeetingMinutes: Int,
    val projectTypeMatched: Boolean,
    val explanationChips: List<String>
)

data class MatchEvaluation(
    val student: FullStudentProfile,
    val project: FullProject,
    val isEligible: Boolean,
    val ineligibilityReasons: List<String>,
    val breakdown: MatchBreakdown
)

object MatchingEngine {

    const val WEIGHT_SKILLS = 40.0
    const val WEIGHT_INTERESTS = 25.0
    const val WEIGHT_SCHEDULE = 20.0
    const val WEIGHT_GOALS = 15.0

    /**
     * Parses "HH:mm" into minutes from midnight [0..1440].
     */
    fun parseMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun formatMinutes(mins: Int): String {
        val h = (mins / 60).coerceIn(0, 23)
        val m = (mins % 60).coerceIn(0, 59)
        return "%02d:%02d".format(h, m)
    }

    /**
     * Merges overlapping or adjacent [start, end] minute intervals on a single weekday
     * so overlapping windows are never double-counted.
     */
    fun mergeIntervals(intervals: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
        val valid = intervals.filter { it.first < it.second }.sortedBy { it.first }
        if (valid.isEmpty()) return emptyList()
        val merged = mutableListOf<Pair<Int, Int>>()
        var current = valid.first()
        for (i in 1 until valid.size) {
            val next = valid[i]
            if (next.first <= current.second) {
                current = current.first to maxOf(current.second, next.second)
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }

    /**
     * Computes exact non-double-counted interval intersections across weekdays 1..7 (Asia/Kuching).
     */
    fun computeScheduleOverlap(
        studentSlots: List<TimeWindowSlot>,
        projectSlots: List<TimeWindowSlot>
    ): Triple<Int, Int, List<String>> {
        if (projectSlots.isEmpty()) {
            return Triple(0, 0, listOf("Flexible schedule (no fixed meeting slots)"))
        }

        var totalProjectMinutes = 0
        var totalOverlapMinutes = 0
        val overlapDescriptions = mutableListOf<String>()

        for (day in 1..7) {
            val projDayIntervals = mergeIntervals(
                projectSlots.filter { it.weekday == day }.mapNotNull { slot ->
                    val s = parseMinutes(slot.startTime)
                    val e = parseMinutes(slot.endTime)
                    if (s != null && e != null && s < e) s to e else null
                }
            )
            if (projDayIntervals.isEmpty()) continue

            totalProjectMinutes += projDayIntervals.sumOf { it.second - it.first }

            val studDayIntervals = mergeIntervals(
                studentSlots.filter { it.weekday == day }.mapNotNull { slot ->
                    val s = parseMinutes(slot.startTime)
                    val e = parseMinutes(slot.endTime)
                    if (s != null && e != null && s < e) s to e else null
                }
            )
            if (studDayIntervals.isEmpty()) continue

            val dayName = when (day) {
                1 -> "Mon"
                2 -> "Tue"
                3 -> "Wed"
                4 -> "Thu"
                5 -> "Fri"
                6 -> "Sat"
                7 -> "Sun"
                else -> "Day $day"
            }

            for (pInt in projDayIntervals) {
                for (sInt in studDayIntervals) {
                    val start = maxOf(pInt.first, sInt.first)
                    val end = minOf(pInt.second, sInt.second)
                    if (start < end) {
                        val mins = end - start
                        totalOverlapMinutes += mins
                        overlapDescriptions.add(
                            "$dayName ${formatMinutes(start)}–${formatMinutes(end)} overlaps (${mins}m)"
                        )
                    }
                }
            }
        }

        return Triple(totalOverlapMinutes, totalProjectMinutes, overlapDescriptions)
    }

    /**
     * Evaluates a student against a project for either direction:
     * - Candidate discovery (checkCandidateConsent = true)
     * - Project recommendation for signed-in student (checkCandidateConsent = false)
     */
    fun evaluate(
        student: FullStudentProfile,
        project: FullProject,
        checkCandidateConsent: Boolean,
        hasPendingApplication: Boolean = false,
        hasPendingInvitation: Boolean = false
    ): MatchEvaluation {
        val reasons = mutableListOf<String>()

        // 1. Open project check
        if (project.project.status != "open" || project.project.isHiddenByAdmin) {
            reasons.add("Project is not currently open (${project.project.status})")
        }

        // 2. Self-match check
        if (project.project.ownerId == student.profile.id) {
            reasons.add("Student is the project owner")
        }

        // 3. Existing active member check
        val isActiveMember = project.activeMembers.any {
            it.member.studentId == student.profile.id && it.member.membershipStatus == "active"
        }
        if (isActiveMember) {
            reasons.add("Already an active member of this project")
        }

        // 4. Capacity check
        if (project.isFull) {
            reasons.add("Project team capacity is full (${project.filledMemberSlots}/${project.project.slotsNeeded} slots)")
        }

        // 5. Discovery opt-in consent check (when listing student as candidate)
        if (checkCandidateConsent && (!student.profile.discoverable || student.profile.consentAt == null)) {
            reasons.add("Student has not opted into public candidate discovery")
        }

        // 6. Duplicate active application/invitation check
        if (hasPendingApplication) {
            reasons.add("Pending application already exists")
        }
        if (hasPendingInvitation) {
            reasons.add("Pending invitation already exists")
        }

        // 7. Weekly hours commitment check
        val studentHours = student.profile.weeklyHours ?: 0
        if (project.project.minWeeklyHours > 0 && studentHours < project.project.minWeeklyHours) {
            reasons.add("Declared weekly hours (${studentHours}h/wk) below minimum (${project.project.minWeeklyHours}h/wk)")
        }

        // 8. Skills evaluation (40%) + Mandatory skill gate
        val studentSkillMap = student.skills.associateBy { it.skill.id }
        val matchedSkills = mutableListOf<String>()
        val missingMandatory = mutableListOf<String>()
        val missingOptional = mutableListOf<String>()

        var totalImportanceWeight = 0.0
        var matchedImportanceWeight = 0.0

        for (req in project.requiredSkills) {
            val weight = req.importance.coerceIn(1, 5).toDouble()
            totalImportanceWeight += weight
            val studentSkill = studentSkillMap[req.skill.id]
            if (studentSkill != null) {
                matchedImportanceWeight += weight
                matchedSkills.add("${req.skill.name} (${studentSkill.proficiency})")
            } else {
                if (req.mandatory) {
                    missingMandatory.add(req.skill.name)
                } else {
                    missingOptional.add(req.skill.name)
                }
            }
        }

        if (missingMandatory.isNotEmpty()) {
            reasons.add("Missing mandatory skill(s): ${missingMandatory.joinToString(", ")}")
        }

        val skillRatio = if (totalImportanceWeight > 0.0) {
            (matchedImportanceWeight / totalImportanceWeight).coerceIn(0.0, 1.0)
        } else {
            1.0
        }
        val skillScore = skillRatio * WEIGHT_SKILLS

        // 9. Shared Interests evaluation (25%)
        val studentInterestIds = student.interests.map { it.id }.toSet()
        val sharedInterests = project.interests.filter { it.id in studentInterestIds }.map { it.name }
        val interestRatio = if (project.interests.isNotEmpty()) {
            (sharedInterests.size.toDouble() / project.interests.size.toDouble()).coerceIn(0.0, 1.0)
        } else {
            1.0
        }
        val interestScore = interestRatio * WEIGHT_INTERESTS

        // 10. Schedule Overlap evaluation (20%) + Meeting overlap gate if project defines meeting slots
        val (overlapMins, requiredMins, overlapDescs) = computeScheduleOverlap(
            studentSlots = student.availabilitySlots,
            projectSlots = project.meetingSlots
        )
        if (project.meetingSlots.isNotEmpty() && overlapMins <= 0) {
            reasons.add("No weekly meeting-time overlap in Asia/Kuching schedule")
        }
        val scheduleRatio = if (requiredMins > 0) {
            (overlapMins.toDouble() / requiredMins.toDouble()).coerceIn(0.0, 1.0)
        } else {
            1.0
        }
        val scheduleScore = scheduleRatio * WEIGHT_SCHEDULE

        // 11. Project Type / Goal Alignment (15%)
        val preferredTypes = student.profile.preferredProjectTypes
        val typeMatched = project.project.projectType in preferredTypes
        val goalRatio = when {
            typeMatched -> 1.0
            preferredTypes.isEmpty() -> 0.5
            else -> 0.0
        }
        val goalScore = goalRatio * WEIGHT_GOALS

        val totalScore = (skillScore + interestScore + scheduleScore + goalScore)
            .roundToInt()
            .coerceIn(0, 100)

        val chips = mutableListOf<String>()
        if (project.requiredSkills.isNotEmpty()) {
            chips.add("Matches ${matchedSkills.size}/${project.requiredSkills.size} required skills")
        } else {
            chips.add("Open skill requirements")
        }
        if (overlapDescs.isNotEmpty()) {
            chips.add(overlapDescs.first())
        }
        if (sharedInterests.isNotEmpty()) {
            chips.add("Interested in ${sharedInterests.take(2).joinToString(", ")}")
        }
        if (typeMatched) {
            chips.add("Matches ${project.project.projectType} preference")
        }

        val breakdown = MatchBreakdown(
            totalScorePercent = totalScore,
            skillScorePoints = (skillScore * 10.0).roundToInt() / 10.0,
            interestScorePoints = (interestScore * 10.0).roundToInt() / 10.0,
            scheduleScorePoints = (scheduleScore * 10.0).roundToInt() / 10.0,
            goalScorePoints = (goalScore * 10.0).roundToInt() / 10.0,
            matchedSkillNames = matchedSkills,
            missingMandatorySkillNames = missingMandatory,
            missingOptionalSkillNames = missingOptional,
            sharedInterestNames = sharedInterests,
            overlappingSlotDescriptions = overlapDescs,
            totalOverlapMinutes = overlapMins,
            totalRequiredMeetingMinutes = requiredMins,
            projectTypeMatched = typeMatched,
            explanationChips = chips
        )

        return MatchEvaluation(
            student = student,
            project = project,
            isEligible = reasons.isEmpty(),
            ineligibilityReasons = reasons,
            breakdown = breakdown
        )
    }

    /**
     * Direction 1: Project Owner selects one of their projects and sees ranked consenting candidates.
     */
    fun rankCandidatesForProject(
        project: FullProject,
        allProfiles: List<FullStudentProfile>,
        pendingApplicantIdsForProject: Set<String>,
        pendingInviteeIdsForProject: Set<String>,
        includeIneligibleForOwnerDiagnostics: Boolean = false
    ): List<MatchEvaluation> {
        // Privacy Rule: Never expose non-consenting profiles in candidate lists!
        val consentingProfiles = allProfiles.filter {
            it.profile.id != project.project.ownerId &&
                it.profile.discoverable &&
                it.profile.consentAt != null
        }

        val evaluations = consentingProfiles.map { candidate ->
            evaluate(
                student = candidate,
                project = project,
                checkCandidateConsent = true,
                hasPendingApplication = candidate.profile.id in pendingApplicantIdsForProject,
                hasPendingInvitation = candidate.profile.id in pendingInviteeIdsForProject
            )
        }

        val filtered = if (includeIneligibleForOwnerDiagnostics) {
            evaluations
        } else {
            evaluations.filter { it.isEligible }
        }

        return filtered.sortedWith(
            compareByDescending<MatchEvaluation> { it.isEligible }
                .thenByDescending { it.breakdown.totalScorePercent }
                .thenByDescending { it.breakdown.skillScorePoints }
                .thenBy { it.student.profile.displayName }
        )
    }

    /**
     * Direction 2: Student looking for a project receives ranked open project recommendations.
     */
    fun rankProjectsForStudent(
        student: FullStudentProfile,
        allProjects: List<FullProject>,
        pendingAppliedProjectIds: Set<String>,
        pendingInvitedProjectIds: Set<String>,
        includeIneligible: Boolean = false
    ): List<MatchEvaluation> {
        val evaluations = allProjects
            .filter { !it.project.isHiddenByAdmin && it.project.ownerId != student.profile.id }
            .map { project ->
                evaluate(
                    student = student,
                    project = project,
                    checkCandidateConsent = false,
                    hasPendingApplication = project.project.id in pendingAppliedProjectIds,
                    hasPendingInvitation = project.project.id in pendingInvitedProjectIds
                )
            }

        val filtered = if (includeIneligible) {
            evaluations
        } else {
            evaluations.filter { it.isEligible }
        }

        return filtered.sortedWith(
            compareByDescending<MatchEvaluation> { it.isEligible }
                .thenByDescending { it.breakdown.totalScorePercent }
                .thenByDescending { it.breakdown.skillScorePoints }
                .thenByDescending { it.project.project.createdAt }
        )
    }
}
