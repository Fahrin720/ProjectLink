package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FullProject
import com.example.data.local.ProjectTaskEntity
import com.example.domain.matching.MatchingEngine
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.ProjectLinkUiState
import com.example.ui.viewmodel.ProjectLinkViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectDetailAndWorkspaceScreen(
    uiState: ProjectLinkUiState,
    viewModel: ProjectLinkViewModel
) {
    val fullProject = uiState.allProjects.find { it.project.id == uiState.selectedProjectId }
        ?: uiState.allProjects.firstOrNull()

    if (fullProject == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Project not found")
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showApplyDialog by remember { mutableStateOf(false) }
    var showNewTaskDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var messageInput by remember { mutableStateOf("") }

    val activeUid = uiState.currentUser?.id
    val isOwner = fullProject.project.ownerId == activeUid
    val isActiveMember = isOwner || fullProject.activeMembers.any {
        it.member.studentId == activeUid && it.member.membershipStatus == "active"
    }
    val hasApplied = uiState.myOutgoingApplications.any {
        it.application.projectId == fullProject.project.id && it.application.status == "pending"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header Bar
        Surface(
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = { viewModel.navigateTo(AppScreen.PROJECTS) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Projects")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fullProject.project.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = "${fullProject.project.projectType} • ${fullProject.filledMemberSlots}/${fullProject.project.slotsNeeded} teammates (+ Owner)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusChip(status = fullProject.project.status)
                        IconButton(onClick = { showReportDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = "Report Project",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Overview") },
                        modifier = Modifier.testTag("project_tab_overview")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Kanban (${uiState.tasksForSelectedProject.size})") },
                        modifier = Modifier.testTag("project_tab_kanban")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Chat (${uiState.messagesForSelectedProject.size})") },
                        modifier = Modifier.testTag("project_tab_chat")
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("Team (${fullProject.activeMembers.size})") },
                        modifier = Modifier.testTag("project_tab_team")
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> ProjectOverviewTab(
                fullProject = fullProject,
                uiState = uiState,
                isOwner = isOwner,
                isActiveMember = isActiveMember,
                hasApplied = hasApplied,
                onOpenApply = { showApplyDialog = true },
                onSetStatus = { newStatus ->
                    viewModel.setProjectStatus(fullProject.project.id, newStatus)
                },
                onFindCandidates = {
                    viewModel.selectOwnerProjectForCandidateMatching(fullProject.project.id)
                    viewModel.navigateTo(AppScreen.MATCH_HUB)
                },
                onLeaveProject = {
                    viewModel.leaveProject(fullProject.project.id)
                }
            )

            1 -> ProjectKanbanTab(
                fullProject = fullProject,
                uiState = uiState,
                isMemberOrOwner = isActiveMember,
                onOpenCreateTask = { showNewTaskDialog = true },
                onUpdateTaskStatus = { taskId, status ->
                    viewModel.updateTaskStatus(taskId, status)
                },
                onDeleteTask = { taskId ->
                    viewModel.deleteTask(taskId)
                }
            )

            2 -> ProjectTeamChatTab(
                fullProject = fullProject,
                uiState = uiState,
                isMemberOrOwner = isActiveMember,
                messageInput = messageInput,
                onMessageInputChange = { messageInput = it },
                onSendMessage = {
                    if (messageInput.isNotBlank()) {
                        viewModel.sendTeamMessage(fullProject.project.id, messageInput)
                        messageInput = ""
                    }
                },
                onDeleteMessage = { msgId -> viewModel.deleteTeamMessage(msgId) }
            )

            3 -> ProjectRosterAndRequestsTab(
                fullProject = fullProject,
                uiState = uiState,
                isOwner = isOwner,
                isActiveMember = isActiveMember,
                onDecideApplication = { appId, decision ->
                    viewModel.decideApplication(appId, decision)
                },
                onRemoveMember = { studentId ->
                    viewModel.removeProjectMember(fullProject.project.id, studentId)
                },
                onLeaveProject = {
                    viewModel.leaveProject(fullProject.project.id)
                }
            )
        }
    }

    if (showApplyDialog) {
        var note by remember {
            mutableStateOf("Hi ${fullProject.ownerName}, my skills and Asia/Kuching availability align well with ${fullProject.project.title}. I'd love to contribute!")
        }
        AlertDialog(
            onDismissRequest = { showApplyDialog = false },
            title = { Text("Apply to Project (apply_to_project RPC)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Your profile skills and weekly schedule will be shared with the project owner (${fullProject.ownerName}).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Short Note to Owner (<= 500 chars)") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.applyToProject(fullProject.project.id, note)
                        showApplyDialog = false
                    },
                    modifier = Modifier.testTag("confirm_apply_btn")
                ) {
                    Text("Submit Application")
                }
            },
            dismissButton = {
                TextButton(onClick = { showApplyDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showNewTaskDialog) {
        var taskTitle by remember { mutableStateOf("") }
        var taskDesc by remember { mutableStateOf("") }
        var taskPriority by remember { mutableStateOf("High") }
        var taskDue by remember { mutableStateOf("2026-11-15") }

        AlertDialog(
            onDismissRequest = { showNewTaskDialog = false },
            title = { Text("Create Kanban Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = taskTitle,
                        onValueChange = { taskTitle = it },
                        label = { Text("Task Title (3–150 chars)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_task_title_input")
                    )
                    OutlinedTextField(
                        value = taskDesc,
                        onValueChange = { taskDesc = it },
                        label = { Text("Description") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Low", "Medium", "High", "Critical").forEach { p ->
                            FilterChip(
                                selected = taskPriority == p,
                                onClick = { taskPriority = p },
                                label = { Text(p) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = taskDue,
                        onValueChange = { taskDue = it },
                        label = { Text("Due Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createTask(
                            projectId = fullProject.project.id,
                            title = taskTitle,
                            description = taskDesc,
                            priority = taskPriority,
                            assigneeId = uiState.currentUser?.id,
                            dueAt = taskDue
                        )
                        showNewTaskDialog = false
                    },
                    modifier = Modifier.testTag("submit_new_task_btn")
                ) {
                    Text("Add Task")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewTaskDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("Inaccurate or Spam Listing") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report Project to Moderator") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("Details for Moderator Review") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitReport(
                            targetType = "project",
                            targetId = fullProject.project.id,
                            targetLabel = fullProject.project.title,
                            reason = reason,
                            details = details
                        )
                        showReportDialog = false
                    }
                ) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectOverviewTab(
    fullProject: FullProject,
    uiState: ProjectLinkUiState,
    isOwner: Boolean,
    isActiveMember: Boolean,
    hasApplied: Boolean,
    onOpenApply: () -> Unit,
    onSetStatus: (String) -> Unit,
    onFindCandidates: () -> Unit,
    onLeaveProject: () -> Unit
) {
    val currentStudent = uiState.currentFullProfile
    val matchEval = remember(currentStudent, fullProject) {
        if (currentStudent != null && !isOwner) {
            MatchingEngine.evaluate(
                student = currentStudent,
                project = fullProject,
                checkCandidateConsent = false,
                hasPendingApplication = hasApplied
            )
        } else null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        // Action Banner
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
                        text = fullProject.project.description,
                        style = MaterialTheme.typography.bodyLarge
                    )

                    HorizontalDivider()

                    Text(
                        text = "Owner: ${fullProject.ownerName} (${fullProject.ownerFaculty})\n" +
                            "Commitment: Min ${fullProject.project.minWeeklyHours} hrs/week • Deadline: ${fullProject.project.deadline ?: "Flexible"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isOwner) {
                        Text(
                            text = "Owner Lifecycle Controls (set_project_status RPC):",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("open", "closed", "completed").forEach { st ->
                                FilterChip(
                                    selected = fullProject.project.status == st,
                                    onClick = { onSetStatus(st) },
                                    label = { Text(st.uppercase()) },
                                    modifier = Modifier.testTag("set_status_chip_$st")
                                )
                            }
                        }
                        Button(
                            onClick = onFindCandidates,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PersonSearch, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Discover Matching Consenting Candidates")
                        }
                    } else if (isActiveMember) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "You are an active member of this project team.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(
                                onClick = onLeaveProject,
                                modifier = Modifier.testTag("leave_project_btn")
                            ) {
                                Text("Leave Team")
                            }
                        }
                    } else {
                        Button(
                            onClick = onOpenApply,
                            enabled = fullProject.project.status == "open" && !fullProject.isFull && !hasApplied,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apply_to_project_btn")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                when {
                                    hasApplied -> "Application Pending Owner Review"
                                    fullProject.isFull -> "Team Capacity Full"
                                    fullProject.project.status != "open" -> "Project Closed to New Applications"
                                    else -> "Apply to Join Project (apply_to_project RPC)"
                                }
                            )
                        }
                    }
                }
            }
        }

        // Explainable Match Breakdown for non-owner student
        if (matchEval != null) {
            item {
                ExplainableMatchBreakdownPanel(breakdown = matchEval.breakdown)
            }
        }

        // Normalized Required Skills & Interests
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
                        text = "Normalized Skill Requirements (project_required_skills)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    fullProject.requiredSkills.forEach { req ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${req.skill.name} (${req.skill.category})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            StatusChip(
                                status = if (req.mandatory) "Mandatory • Imp ${req.importance}/5" else "Optional • Imp ${req.importance}/5"
                            )
                        }
                    }

                    if (fullProject.meetingSlots.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                            text = "Recurring Meeting Slots (Asia/Kuching UTC+08:00)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        fullProject.meetingSlots.forEach { slot ->
                            Text(
                                text = "• ${slot.weekdayLabel}: ${slot.startTime} – ${slot.endTime}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectKanbanTab(
    fullProject: FullProject,
    uiState: ProjectLinkUiState,
    isMemberOrOwner: Boolean,
    onOpenCreateTask: () -> Unit,
    onUpdateTaskStatus: (String, String) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    if (!isMemberOrOwner) {
        WorkspaceAccessDeniedCard(featureName = "Kanban Task Board")
        return
    }

    val tasks = uiState.tasksForSelectedProject
    val doneCount = tasks.count { it.status == "done" }
    val progress = if (tasks.isNotEmpty()) doneCount.toFloat() / tasks.size.toFloat() else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "Kanban Task Progress ($doneCount/${tasks.size} Done)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Persisted in project_tasks table",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onOpenCreateTask,
                            enabled = fullProject.project.status != "completed",
                            modifier = Modifier.testTag("open_new_task_dialog_btn")
                        ) {
                            Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Task")
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )
                }
            }
        }

        items(tasks, key = { it.id }) { task ->
            KanbanTaskCard(
                task = task,
                onMoveStatus = { next -> onUpdateTaskStatus(task.id, next) },
                onDelete = { onDeleteTask(task.id) }
            )
        }
    }
}

@Composable
private fun KanbanTaskCard(
    task: ProjectTaskEntity,
    onMoveStatus: (String) -> Unit,
    onDelete: () -> Unit
) {
    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kanban_task_${task.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(status = task.status)
            }
            if (task.description.isNotBlank()) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Priority: ${task.priority} ${if (task.dueAt != null) "• Due ${task.dueAt}" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Task",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "todo" to "To Do",
                    "in_progress" to "In Progress",
                    "review" to "Review",
                    "done" to "Done"
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = task.status == code,
                        onClick = { onMoveStatus(code) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectTeamChatTab(
    fullProject: FullProject,
    uiState: ProjectLinkUiState,
    isMemberOrOwner: Boolean,
    messageInput: String,
    onMessageInputChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onDeleteMessage: (String) -> Unit
) {
    if (!isMemberOrOwner) {
        WorkspaceAccessDeniedCard(featureName = "Team Chat & File References")
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(uiState.messagesForSelectedProject, key = { it.id }) { msg ->
                val isMine = msg.senderId == uiState.currentUser?.id
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg.senderName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (isMine && !msg.isDeleted) {
                                IconButton(
                                    onClick = { onDeleteMessage(msg.id) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete message",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = msg.content,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (msg.attachmentName != null) {
                            AssistChip(
                                onClick = {},
                                label = { Text(msg.attachmentName) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.AttachFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = messageInput,
                onValueChange = onMessageInputChange,
                placeholder = { Text("Send message to ${fullProject.project.title} team...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("team_chat_input")
            )
            FilledIconButton(
                onClick = onSendMessage,
                modifier = Modifier.testTag("team_chat_send_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Message")
            }
        }
    }
}

@Composable
private fun ProjectRosterAndRequestsTab(
    fullProject: FullProject,
    uiState: ProjectLinkUiState,
    isOwner: Boolean,
    isActiveMember: Boolean,
    onDecideApplication: (String, String) -> Unit,
    onRemoveMember: (String) -> Unit,
    onLeaveProject: () -> Unit
) {
    val projectApps = uiState.incomingApplicationsToMyProjects.filter {
        it.application.projectId == fullProject.project.id
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Text(
                text = "Active Team Roster (${fullProject.activeMembers.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(fullProject.activeMembers, key = { it.member.studentId }) { em ->
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = em.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${em.faculty} ${em.programme?.let { "• $it" } ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusChip(status = em.member.memberRole)
                        if (isOwner && em.member.memberRole != "owner") {
                            IconButton(onClick = { onRemoveMember(em.member.studentId) }) {
                                Icon(
                                    imageVector = Icons.Default.PersonRemove,
                                    contentDescription = "Remove Member",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!isOwner && isActiveMember) {
            item {
                OutlinedButton(
                    onClick = onLeaveProject,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Leave Project Team (leave_project RPC)")
                }
            }
        }

        if (isOwner) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Applications for This Project (${projectApps.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (projectApps.isEmpty()) {
                item {
                    Text(
                        text = "No applications submitted for this project yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(projectApps, key = { it.application.id }) { app ->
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
                                    text = app.applicantName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusChip(status = app.application.status)
                            }
                            Text(
                                text = app.applicantFaculty,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!app.application.note.isNullOrBlank()) {
                                Text(
                                    text = "\"${app.application.note}\"",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (app.application.status == "pending") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onDecideApplication(app.application.id, "accepted") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("accept_app_${app.application.id}")
                                    ) {
                                        Text("Accept (decide_application)")
                                    }
                                    OutlinedButton(
                                        onClick = { onDecideApplication(app.application.id, "declined") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("decline_app_${app.application.id}")
                                    ) {
                                        Text("Decline")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceAccessDeniedCard(featureName: String) {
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
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Protected Team Workspace",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "$featureName Restricted to Active Team Members",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Per ProjectLinkUMS RLS & team privacy rules (private.can_view_team), only the project owner and accepted active members can view or post in the workspace.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
