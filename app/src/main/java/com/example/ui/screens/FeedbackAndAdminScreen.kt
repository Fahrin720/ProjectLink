package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.ui.viewmodel.ProjectLinkUiState
import com.example.ui.viewmodel.ProjectLinkViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackAndAdminScreen(
    uiState: ProjectLinkUiState,
    viewModel: ProjectLinkViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val isAdmin = uiState.currentUser?.role == "admin"

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Beta Feedback (T01–T05)") },
                modifier = Modifier.testTag("more_tab_beta_feedback")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Moderator Console ${if (isAdmin) "✓" else "🔒"}") },
                modifier = Modifier.testTag("more_tab_admin_console")
            )
        }

        when (selectedTab) {
            0 -> BetaTestFeedbackTab(uiState = uiState, viewModel = viewModel)
            1 -> AdminModerationConsoleTab(uiState = uiState, viewModel = viewModel, isAdmin = isAdmin)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BetaTestFeedbackTab(
    uiState: ProjectLinkUiState,
    viewModel: ProjectLinkViewModel
) {
    var taskCode by remember { mutableStateOf("T01") }
    var success by remember { mutableStateOf(true) }
    var durationText by remember { mutableStateOf("60") }
    var difficulty by remember { mutableIntStateOf(2) }
    var comment by remember { mutableStateOf("") }

    val taskDescriptions = mapOf(
        "T01" to "T01: Onboarding & Normalized Profile Save",
        "T02" to "T02: Project Creation & Discovery Search",
        "T03" to "T03: Explainable 40/25/20/15 Match Inspection",
        "T04" to "T04: Apply / Invite & Mutual Consent Team Formation",
        "T05" to "T05: Kanban Task Board & Team Chat Collaboration"
    )

    val myResults = uiState.allBetaResults.filter { it.testerId == uiState.currentUser?.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Submit Pilot Task Feedback (beta_test_results)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Stored with explicit user consent. Individual tester rows are isolated to your account; moderators see aggregate task trends.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("Select Evaluation Task Code:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("T01", "T02", "T03", "T04", "T05").forEach { code ->
                            FilterChip(
                                selected = taskCode == code,
                                onClick = { taskCode = code },
                                label = { Text(code) },
                                modifier = Modifier.testTag("beta_task_chip_$code")
                            )
                        }
                    }
                    Text(
                        text = taskDescriptions[taskCode] ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Task Completed Successfully:", style = MaterialTheme.typography.labelLarge)
                        Switch(checked = success, onCheckedChange = { success = it })
                    }

                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text("Duration (seconds, 0–86400)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Perceived Difficulty (1 = Very Easy, 5 = Very Difficult):", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (1..5).forEach { d ->
                            FilterChip(
                                selected = difficulty == d,
                                onClick = { difficulty = d },
                                label = { Text("$d / 5") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Usability Comment (<= 1000 chars)") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("beta_comment_input")
                    )

                    Button(
                        onClick = {
                            viewModel.submitBetaFeedback(
                                taskCode = taskCode,
                                success = success,
                                durationSeconds = durationText.toIntOrNull()?.coerceIn(0, 86400) ?: 60,
                                difficulty1To5 = difficulty,
                                comment = comment
                            )
                            comment = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_beta_feedback_btn")
                    ) {
                        Icon(Icons.Default.RateReview, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Record Task Result")
                    }
                }
            }
        }

        item {
            Text(
                text = "Your Recorded Beta Feedback (${myResults.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(myResults, key = { it.id }) { res ->
            ElevatedCard(
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${res.taskCode} • Difficulty ${res.difficulty1To5}/5 • ${res.durationSeconds}s",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        StatusChip(status = if (res.success) "Success" else "Blocked")
                    }
                    if (!res.comment.isNullOrBlank()) {
                        Text(text = res.comment, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminModerationConsoleTab(
    uiState: ProjectLinkUiState,
    viewModel: ProjectLinkViewModel,
    isAdmin: Boolean
) {
    if (!isAdmin) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            OutlinedCard(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "403 Forbidden: Moderator Role Required",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Normal student accounts cannot self-assign admin privileges or access the moderation queue. Tap 'Admin Moderator' in the Persona Switcher bar at the top to test moderator tools.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    var adminNote by remember { mutableStateOf("Reviewed against UMS pilot community guidelines.") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Text(
                text = "Moderator Trust & Safety Console",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Least-privilege moderation queue, project visibility controls, and aggregate beta metrics.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Reports Queue
        item {
            Text(
                text = "Community Abuse & Quality Reports (${uiState.allReports.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(uiState.allReports, key = { it.id }) { rep ->
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${rep.targetType.uppercase()}: ${rep.targetLabel}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        StatusChip(status = rep.status)
                    }
                    Text(
                        text = "Reason: ${rep.reason}\nDetails: ${rep.details}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (rep.status == "open") {
                        OutlinedTextField(
                            value = adminNote,
                            onValueChange = { adminNote = it },
                            label = { Text("Mandatory Audit Note") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.resolveReportAsAdmin(
                                        reportId = rep.id,
                                        newStatus = "resolved",
                                        adminNote = adminNote,
                                        hideTargetProject = true
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_resolve_hide_btn_${rep.id}")
                            ) {
                                Text("Resolve & Hide")
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.resolveReportAsAdmin(
                                        reportId = rep.id,
                                        newStatus = "dismissed",
                                        adminNote = adminNote,
                                        hideTargetProject = false
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Dismiss")
                            }
                        }
                    } else if (!rep.adminNote.isNullOrBlank()) {
                        Text(
                            text = "Audit Note: ${rep.adminNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Aggregate Anonymized Beta Test Summary
        item {
            val total = uiState.allBetaResults.size
            val passCount = uiState.allBetaResults.count { it.success }
            val avgDiff = if (total > 0) {
                uiState.allBetaResults.map { it.difficulty1To5 }.average()
            } else 0.0

            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Aggregate Beta Task Summary (Synthetic & Pilot Entries)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Total Task Submissions: $total • Successful: $passCount • Mean Difficulty: ${"%.1f".format(avgDiff)}/5.0",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Note: Synthetic fixture entries are explicitly labeled and never presented as real UMS survey outcomes.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
