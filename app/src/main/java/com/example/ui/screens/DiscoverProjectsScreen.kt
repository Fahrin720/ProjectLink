package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FullProject
import com.example.data.local.SyntheticSeedData
import com.example.data.repository.RequiredSkillInput
import com.example.data.repository.TimeSlotInput
import com.example.domain.matching.MatchingEngine
import com.example.ui.viewmodel.ProjectLinkUiState
import com.example.ui.viewmodel.ProjectLinkViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverProjectsScreen(
    uiState: ProjectLinkUiState,
    viewModel: ProjectLinkViewModel
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("All") }
    var onlyOpenSlots by remember { mutableStateOf(false) }
    var onlySaved by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filteredProjects = remember(
        uiState.allProjects,
        searchQuery,
        selectedType,
        onlyOpenSlots,
        onlySaved
    ) {
        uiState.allProjects.filter { fp ->
            val matchesQuery = searchQuery.isBlank() ||
                fp.project.title.contains(searchQuery, ignoreCase = true) ||
                fp.project.description.contains(searchQuery, ignoreCase = true) ||
                fp.requiredSkills.any { it.skill.name.contains(searchQuery, ignoreCase = true) } ||
                fp.interests.any { it.name.contains(searchQuery, ignoreCase = true) }

            val matchesType = selectedType == "All" || fp.project.projectType == selectedType
            val matchesOpen = !onlyOpenSlots || (fp.project.status == "open" && !fp.isFull)
            val matchesSaved = !onlySaved || fp.isSavedByCurrentUser
            matchesQuery && matchesType && matchesOpen && matchesSaved
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp)
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Discover UMS Projects",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Filter by skill, project type, open capacity & schedule",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("open_create_project_dialog_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Project")
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search title, skill (React, Python), or interest...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("projects_search_input")
                )
            }

            // Filter chips row
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    val types = listOf("All") + SyntheticSeedData.validProjectTypes
                    types.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type) }
                        )
                    }
                    FilterChip(
                        selected = onlyOpenSlots,
                        onClick = { onlyOpenSlots = !onlyOpenSlots },
                        label = { Text("Open Slots Only") },
                        leadingIcon = if (onlyOpenSlots) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                    FilterChip(
                        selected = onlySaved,
                        onClick = { onlySaved = !onlySaved },
                        label = { Text("Saved (${uiState.savedProjects.size})") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (onlySaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            if (filteredProjects.isEmpty()) {
                item {
                    OutlinedCard(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No projects match your current filters",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedType = "All"
                                    onlyOpenSlots = false
                                    onlySaved = false
                                }
                            ) {
                                Text("Reset All Filters")
                            }
                        }
                    }
                }
            } else {
                items(filteredProjects, key = { it.project.id }) { fp ->
                    ProjectDiscoveryCard(
                        fullProject = fp,
                        uiState = uiState,
                        onOpenDetail = { viewModel.openProjectDetail(fp.project.id) },
                        onToggleSave = { viewModel.toggleSavedProject(fp.project.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            uiState = uiState,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, desc, type, slots, hours, deadline, skills, interests, meetingSlots ->
                viewModel.createProject(
                    title = title,
                    description = desc,
                    projectType = type,
                    slotsNeeded = slots,
                    minWeeklyHours = hours,
                    deadline = deadline,
                    requiredSkills = skills,
                    interests = interests,
                    meetingSlots = meetingSlots
                )
                showCreateDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectDiscoveryCard(
    fullProject: FullProject,
    uiState: ProjectLinkUiState,
    onOpenDetail: () -> Unit,
    onToggleSave: () -> Unit
) {
    val currentStudent = uiState.currentFullProfile
    val matchEval = remember(currentStudent, fullProject) {
        if (currentStudent != null && currentStudent.profile.id != fullProject.project.ownerId) {
            MatchingEngine.evaluate(
                student = currentStudent,
                project = fullProject,
                checkCandidateConsent = false
            )
        } else null
    }

    ElevatedCard(
        onClick = onOpenDetail,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${fullProject.project.id}")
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusChip(status = fullProject.project.status)
                        Text(
                            text = fullProject.project.projectType,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (fullProject.project.deadline != null) {
                            Text(
                                text = "• Due ${fullProject.project.deadline}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = fullProject.project.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Initiated by ${fullProject.ownerName} (${fullProject.ownerFaculty})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("bookmark_btn_${fullProject.project.id}")
                ) {
                    Icon(
                        imageVector = if (fullProject.isSavedByCurrentUser) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Save Project",
                        tint = if (fullProject.isSavedByCurrentUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = fullProject.project.description,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3
            )

            // Required skills badges
            if (fullProject.requiredSkills.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    fullProject.requiredSkills.forEach { req ->
                        Surface(
                            color = if (req.mandatory) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${req.skill.name} ${if (req.mandatory) "(Req ★${req.importance})" else "(Opt ★${req.importance})"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (req.mandatory) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Meeting slots & capacity footer
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Capacity: ${fullProject.filledMemberSlots}/${fullProject.project.slotsNeeded} teammates • Min ${fullProject.project.minWeeklyHours}h/wk",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (fullProject.meetingSlots.isNotEmpty()) {
                        Text(
                            text = "Meetings (Asia/Kuching): " + fullProject.meetingSlots.joinToString(", ") {
                                "${it.weekdayLabel} ${it.startTime}–${it.endTime}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (matchEval != null) {
                    MatchScoreBadge(scorePercent = matchEval.breakdown.totalScorePercent)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CreateProjectDialog(
    uiState: ProjectLinkUiState,
    onDismiss: () -> Unit,
    onCreate: (
        title: String,
        description: String,
        projectType: String,
        slotsNeeded: Int,
        minWeeklyHours: Int,
        deadline: String?,
        requiredSkills: List<RequiredSkillInput>,
        interests: List<String>,
        meetingSlots: List<TimeSlotInput>
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var projectType by remember { mutableStateOf("Innovation") }
    var slotsNeededText by remember { mutableStateOf("3") }
    var minWeeklyHoursText by remember { mutableStateOf("6") }
    var deadline by remember { mutableStateOf("2026-12-20") }

    val selectedSkills = remember {
        mutableStateMapOf<String, Pair<Boolean, Int>>(
            "sk-01-uiux" to (true to 5),
            "sk-08-react" to (false to 4)
        )
    }
    val selectedInterests = remember { mutableStateListOf("in-02-innov", "in-03-web") }
    val meetingSlots = remember {
        mutableStateListOf(
            TimeSlotInput(weekday = 6, startTime = "10:00", endTime = "12:00")
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Project (create_project RPC)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Project Title (4–150 chars)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_project_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description & Goals (10–5000 chars)") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_project_desc_input")
                )

                Text("Project Type:", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SyntheticSeedData.validProjectTypes.forEach { t ->
                        FilterChip(
                            selected = projectType == t,
                            onClick = { projectType = t },
                            label = { Text(t) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = slotsNeededText,
                        onValueChange = { slotsNeededText = it.filter { c -> c.isDigit() } },
                        label = { Text("Teammate Slots (1–50)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minWeeklyHoursText,
                        onValueChange = { minWeeklyHoursText = it.filter { c -> c.isDigit() } },
                        label = { Text("Min Weekly Hours") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text("Target Deadline (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Required Skills (Tap to toggle, Mandatory by default):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.allSkills.take(12).forEach { sk ->
                        val isSelected = selectedSkills.containsKey(sk.id)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) selectedSkills.remove(sk.id)
                                else selectedSkills[sk.id] = true to 4
                            },
                            label = { Text(sk.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(
                    text = "Project Interests:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.allInterests.take(10).forEach { interest ->
                        val isSelected = interest.id in selectedInterests
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) selectedInterests.remove(interest.id)
                                else selectedInterests.add(interest.id)
                            },
                            label = { Text(interest.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val slots = slotsNeededText.toIntOrNull()?.coerceIn(1, 50) ?: 2
                    val hours = minWeeklyHoursText.toIntOrNull()?.coerceIn(0, 168) ?: 4
                    val reqList = selectedSkills.map { (id, pair) ->
                        RequiredSkillInput(skillId = id, mandatory = pair.first, importance = pair.second)
                    }
                    onCreate(
                        title,
                        description,
                        projectType,
                        slots,
                        hours,
                        deadline.takeIf { it.isNotBlank() },
                        reqList,
                        selectedInterests.toList(),
                        meetingSlots.toList()
                    )
                },
                modifier = Modifier.testTag("submit_create_project_btn")
            ) {
                Text("Publish Project")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
