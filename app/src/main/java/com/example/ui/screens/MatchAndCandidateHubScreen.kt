package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FullStudentProfile
import com.example.domain.matching.MatchEvaluation
import com.example.ui.viewmodel.ProjectLinkUiState
import com.example.ui.viewmodel.ProjectLinkViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchAndCandidateHubScreen(
    uiState: ProjectLinkUiState,
    viewModel: ProjectLinkViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var inviteTargetEvaluation by remember { mutableStateOf<MatchEvaluation?>(null) }
    var directorySearch by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Projects for Me (${uiState.recommendedProjectsForMe.size})") },
                modifier = Modifier.testTag("match_tab_projects_for_me")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Candidates for My Project") },
                modifier = Modifier.testTag("match_tab_candidates_for_project")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Opt-In Directory (${uiState.discoverableStudents.size})") },
                modifier = Modifier.testTag("match_tab_directory")
            )
        }

        when (selectedTab) {
            0 -> RecommendedProjectsForStudentList(
                uiState = uiState,
                viewModel = viewModel
            )

            1 -> CandidateMatchesForOwnerList(
                uiState = uiState,
                viewModel = viewModel,
                onInviteClick = { eval -> inviteTargetEvaluation = eval }
            )

            2 -> OptedInStudentDirectoryList(
                uiState = uiState,
                searchQuery = directorySearch,
                onSearchChange = { directorySearch = it },
                onInviteFromDirectory = { student ->
                    val ownerProject = uiState.myOwnedProjects.firstOrNull { it.project.status == "open" }
                    if (ownerProject != null) {
                        viewModel.inviteCandidate(
                            projectId = ownerProject.project.id,
                            inviteeId = student.profile.id,
                            note = "Hi ${student.profile.displayName}, saw your opted-in profile in the UMS directory and would love to invite you to ${ownerProject.project.title}!"
                        )
                    }
                }
            )
        }
    }

    val targetEval = inviteTargetEvaluation
    if (targetEval != null) {
        var note by remember(targetEval) {
            mutableStateOf(
                "Hi ${targetEval.student.profile.displayName}, you are a ${targetEval.breakdown.totalScorePercent}% heuristic match for ${targetEval.project.project.title} (${targetEval.breakdown.explanationChips.firstOrNull() ?: "great skill alignment"}). Would you like to join our team?"
            )
        }
        AlertDialog(
            onDismissRequest = { inviteTargetEvaluation = null },
            title = { Text("Invite Consenting Student (invite_candidate RPC)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Inviting ${targetEval.student.profile.displayName} to ${targetEval.project.project.title}.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Invitation Message (<= 500 chars)") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invite_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.inviteCandidate(
                            projectId = targetEval.project.project.id,
                            inviteeId = targetEval.student.profile.id,
                            note = note
                        )
                        inviteTargetEvaluation = null
                    },
                    modifier = Modifier.testTag("confirm_invite_btn")
                ) {
                    Text("Send Invitation")
                }
            },
            dismissButton = {
                TextButton(onClick = { inviteTargetEvaluation = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun RecommendedProjectsForStudentList(
    uiState: ProjectLinkUiState,
    viewModel: ProjectLinkViewModel
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Direction 2: Open Projects Matched for You",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Screened for open capacity, mandatory skills, declared weekly hours, and Asia/Kuching meeting overlap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (uiState.recommendedProjectsForMe.isEmpty()) {
            item {
                OutlinedCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No additional open projects satisfy all mandatory eligibility gates for this persona.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Switch to Student B (Daniel) or Student C (Nurul) in the top bar, or add more skills/availability slots in your Profile.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(uiState.recommendedProjectsForMe, key = { it.project.project.id }) { eval ->
                ElevatedCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rec_project_card_${eval.project.project.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = eval.project.project.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${eval.project.project.projectType} • Owner: ${eval.project.ownerName} • ${eval.project.remainingSlots} slots open",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        ExplainableMatchBreakdownPanel(breakdown = eval.breakdown)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.openProjectDetail(eval.project.project.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Inspect Project")
                            }
                            Button(
                                onClick = {
                                    viewModel.applyToProject(
                                        projectId = eval.project.project.id,
                                        note = "Applied via Explainable Match Hub (${eval.breakdown.totalScorePercent}% heuristic compatibility)."
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_apply_btn_${eval.project.project.id}")
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("1-Tap Apply")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CandidateMatchesForOwnerList(
    uiState: ProjectLinkUiState,
    viewModel: ProjectLinkViewModel,
    onInviteClick: (MatchEvaluation) -> Unit
) {
    val ownedProjects = uiState.myOwnedProjects.ifEmpty { uiState.allProjects }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Direction 1: Discover Consenting Student Candidates",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Select a project below to rank opted-in UMS students by 40% skills, 25% interests, 20% schedule overlap & 15% project type.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    ownedProjects.forEach { fp ->
                        FilterChip(
                            selected = uiState.selectedProjectForCandidateMatchId == fp.project.id,
                            onClick = { viewModel.selectOwnerProjectForCandidateMatching(fp.project.id) },
                            label = { Text(fp.project.title) },
                            modifier = Modifier.testTag("select_owner_proj_${fp.project.id}")
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Show ineligible candidates & diagnostic reasons",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Switch(
                        checked = uiState.includeIneligibleCandidatesForOwner,
                        onCheckedChange = { viewModel.toggleIneligibleDiagnostics(it) },
                        modifier = Modifier.testTag("toggle_ineligible_candidates_switch")
                    )
                }
            }
        }

        if (uiState.candidateMatchesForSelectedProject.isEmpty()) {
            item {
                OutlinedCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No eligible consenting candidates without an existing pending request/invite.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Turn on 'Show ineligible candidates & diagnostic reasons' above to see why specific students were filtered out (e.g., existing pending application/invitation or missing mandatory skill).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(
                uiState.candidateMatchesForSelectedProject,
                key = { "${it.project.project.id}_${it.student.profile.id}" }
            ) { eval ->
                ElevatedCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("candidate_match_card_${eval.student.profile.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = eval.student.profile.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${eval.student.profile.faculty} • Year ${eval.student.profile.yearOfStudy ?: "-"} • ${eval.student.profile.weeklyHours ?: 0}h/wk",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusChip(status = if (eval.isEligible) "Eligible" else "Filtered")
                        }

                        if (!eval.isEligible && eval.ineligibilityReasons.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Eligibility Screening Diagnostics:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    eval.ineligibilityReasons.forEach { r ->
                                        Text(
                                            text = "• $r",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        ExplainableMatchBreakdownPanel(breakdown = eval.breakdown)

                        Button(
                            onClick = { onInviteClick(eval) },
                            enabled = eval.isEligible && eval.project.project.ownerId == uiState.currentUser?.id,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("invite_candidate_btn_${eval.student.profile.id}")
                        ) {
                            Icon(Icons.Default.PersonAddAlt1, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (eval.project.project.ownerId == uiState.currentUser?.id)
                                    "Invite Candidate (invite_candidate RPC)"
                                else
                                    "Switch to Project Owner to Invite"
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptedInStudentDirectoryList(
    uiState: ProjectLinkUiState,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onInviteFromDirectory: (FullStudentProfile) -> Unit
) {
    val filtered = remember(uiState.discoverableStudents, searchQuery) {
        uiState.discoverableStudents.filter { s ->
            searchQuery.isBlank() ||
                s.profile.displayName.contains(searchQuery, ignoreCase = true) ||
                s.profile.faculty.contains(searchQuery, ignoreCase = true) ||
                s.skills.any { it.skill.name.contains(searchQuery, ignoreCase = true) } ||
                s.interests.any { it.name.contains(searchQuery, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Privacy Guarantee: Only students with discoverable=true and non-null consent_at appear here. Opted-out profiles (e.g. Hafiz Rahman) and private emails/matric numbers are never exposed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search consenting students by skill, faculty, or name...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered, key = { it.profile.id }) { student ->
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("directory_student_card_${student.profile.id}")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = student.profile.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${student.profile.faculty} • ${student.profile.programme ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusChip(status = "${student.profile.weeklyHours ?: 0}h/wk")
                    }

                    if (!student.profile.bio.isNullOrBlank()) {
                        Text(
                            text = student.profile.bio,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        student.skills.forEach { sp ->
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${sp.skill.name} • ${sp.proficiency}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (student.availabilitySlots.isNotEmpty()) {
                        Text(
                            text = "Asia/Kuching Availability: " + student.availabilitySlots.joinToString(", ") {
                                "${it.weekdayLabel} ${it.startTime}–${it.endTime}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (student.profile.id != uiState.currentUser?.id && uiState.myOwnedProjects.any { it.project.status == "open" }) {
                        OutlinedButton(
                            onClick = { onInviteFromDirectory(student) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Invite to My Open Project")
                        }
                    }
                }
            }
        }
    }
}
