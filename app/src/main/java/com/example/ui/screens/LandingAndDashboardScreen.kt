package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FullProject
import com.example.data.local.SyntheticSeedData
import com.example.domain.matching.MatchingEngine
import com.example.ui.theme.BorneoTeal
import com.example.ui.theme.UmsSapphire
import com.example.ui.theme.UmsSapphireDark
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.ProjectLinkUiState
import com.example.ui.viewmodel.ProjectLinkViewModel

@Composable
fun LandingAndAuthScreen(
    uiState: ProjectLinkUiState,
    viewModel: ProjectLinkViewModel
) {
    var isSignUpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("aisyah.fci@demo.ums.edu.my") }
    var password by remember { mutableStateOf("demo123") }
    var displayName by remember { mutableStateOf("") }
    var selectedFaculty by remember { mutableStateOf(SyntheticSeedData.umsFaculties.first()) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        // Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(UmsSapphireDark, UmsSapphire, BorneoTeal)
                        )
                    )
                    .padding(24.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "UNIVERSITI MALAYSIA SABAH • FCI & CAMPUS PILOT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "ProjectLinkUMS",
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Discover interdisciplinary teammates beyond your social circle, inspect transparent 40/25/20/15 match explanations, obtain mutual consent, and coordinate your team's Kanban tasks & chat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        AssistChip(
                            onClick = { showPrivacyDialog = true },
                            label = { Text("Privacy & Consent Charter", color = Color.White) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.PrivacyTip,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = Color.White.copy(alpha = 0.15f)
                            )
                        )
                    }
                }
            }
        }

        // Instant Demo Persona Switcher Card
        item {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.SwitchAccount,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "1-Tap Evaluation Personas (Synthetic Demo Accounts)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Test multi-user owner, applicant, invitee, privacy opt-out, and admin flows.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    uiState.allUsers.forEach { acc ->
                        OutlinedCard(
                            onClick = { viewModel.switchDemoPersona(acc.id) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("landing_persona_${acc.email.substringBefore("@")}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.personaBadge.ifBlank { acc.email },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = acc.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Sign in as ${acc.email}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Email / Password Sign-In or Sign-Up Card
        item {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isSignUpMode) "Create Student Account" else "Sign In with Email",
                            style = MaterialTheme.typography.titleLarge
                        )
                        TextButton(
                            onClick = { isSignUpMode = !isSignUpMode },
                            modifier = Modifier.testTag("toggle_auth_mode_button")
                        ) {
                            Text(if (isSignUpMode) "Have an account? Sign In" else "New student? Sign Up")
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("UMS Email Address") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input")
                    )

                    if (isSignUpMode) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Full Display Name (2–120 chars)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signup_name_input")
                        )
                        OutlinedTextField(
                            value = selectedFaculty,
                            onValueChange = { selectedFaculty = it },
                            label = { Text("UMS Faculty") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("signup_faculty_input")
                        )
                    }

                    Button(
                        onClick = {
                            if (isSignUpMode) {
                                viewModel.signUp(email, password, displayName, selectedFaculty)
                            } else {
                                viewModel.signIn(email, password)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auth_submit_button")
                    ) {
                        Icon(
                            imageVector = if (isSignUpMode) Icons.Default.PersonAdd else Icons.Default.Login,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isSignUpMode) "Create Account & Start Onboarding" else "Sign In")
                    }
                }
            }
        }

        // How It Works Section
        item {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "How ProjectLinkUMS Works",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "1. Normalized Profile & Opt-In Consent: Declare skills with proficiency, interests, and recurring Asia/Kuching weekly availability. Public discovery is strictly opt-in.\n" +
                            "2. Explainable Matching (40/25/20/15): Inspect exact skill coverage, shared interests, non-double-counted meeting overlap, and project goal alignment.\n" +
                            "3. Mutual Consent Team Formation: Apply to open projects or invite consenting candidates with atomic capacity locks.\n" +
                            "4. Integrated Team Workspace: Coordinate Kanban tasks, team chat, notifications, and beta task feedback.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy, Consent & Synthetic Data Charter") },
            text = {
                Text(
                    "• Zero Public Contact Scraping: Matriculation numbers, phone numbers, and personal emails are never exposed in public profile rows.\n" +
                        "• Explicit Opt-In Discovery: Students are invisible in candidate search unless 'discoverable' is explicitly checked (which records 'consent_at'). Opt-out takes effect immediately.\n" +
                        "• Heuristic Transparency: Match percentages use deterministic weights (40% skills, 25% interests, 20% schedule overlap, 15% project type) and are never misrepresented as AI predictions.\n" +
                        "• Synthetic Demo Notice: Preloaded student personas are strictly fictional for competition evaluation."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Understood")
                }
            }
        )
    }
}

@Composable
fun DashboardScreen(
    uiState: ProjectLinkUiState,
    viewModel: ProjectLinkViewModel
) {
    val profile = uiState.currentFullProfile?.profile
    val pendingInCount = uiState.incomingApplicationsToMyProjects.count { it.application.status == "pending" } +
        uiState.myIncomingInvitations.count { it.invitation.status == "pending" }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("All") }
    var onlyOpenRecruiting by remember { mutableStateOf(false) }
    var showCreateProjectModal by remember { mutableStateOf(false) }

    val activeStudentProjects = remember(
        uiState.allProjects,
        searchQuery,
        selectedTypeFilter,
        onlyOpenRecruiting
    ) {
        uiState.allProjects.filter { fp ->
            val isActiveStatus = fp.project.status in setOf("open", "full")
            val matchesOpen = !onlyOpenRecruiting || (fp.project.status == "open" && !fp.isFull)
            val matchesType = selectedTypeFilter == "All" || fp.project.projectType.equals(selectedTypeFilter, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                fp.project.title.contains(searchQuery, ignoreCase = true) ||
                fp.project.description.contains(searchQuery, ignoreCase = true) ||
                fp.ownerName.contains(searchQuery, ignoreCase = true) ||
                fp.requiredSkills.any { it.skill.name.contains(searchQuery, ignoreCase = true) } ||
                fp.interests.any { it.name.contains(searchQuery, ignoreCase = true) }

            isActiveStatus && matchesOpen && matchesType && matchesSearch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("dashboard_projects_lazy_column"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        // Hero Welcome Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(UmsSapphireDark, UmsSapphire, BorneoTeal)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "UMS Student Project Dashboard",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = profile?.displayName ?: uiState.currentUser?.email ?: "UMS Student",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${profile?.faculty ?: "UMS"} • ${profile?.programme ?: "Complete your onboarding profile"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        FilledTonalButton(
                            onClick = { showCreateProjectModal = true },
                            modifier = Modifier.testTag("dashboard_new_project_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Post Project")
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.navigateTo(AppScreen.MATCH_HUB) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_explore_matches_btn")
                        ) {
                            Icon(Icons.Default.AutoGraph, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Explainable Matches")
                        }
                        FilledTonalButton(
                            onClick = { viewModel.navigateTo(AppScreen.PROFILE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_edit_profile_btn")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (profile?.discoverable == true) "Discovery: ON" else "Discovery: OFF")
                        }
                    }
                }
            }
        }

        // 4 KPI Cards Row
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DashboardStatCard(
                    title = "Active Projects",
                    value = "${uiState.allProjects.count { it.project.status in setOf("open", "full") }}",
                    icon = Icons.Default.RocketLaunch,
                    onClick = { viewModel.navigateTo(AppScreen.PROJECTS) },
                    modifier = Modifier.weight(1f)
                )
                DashboardStatCard(
                    title = "My Teams",
                    value = "${uiState.myJoinedProjects.size}",
                    icon = Icons.Default.Groups,
                    onClick = { viewModel.navigateTo(AppScreen.PROJECTS) },
                    modifier = Modifier.weight(1f)
                )
                DashboardStatCard(
                    title = "Inbox Actions",
                    value = "$pendingInCount",
                    icon = Icons.Default.MarkEmailUnread,
                    onClick = { viewModel.navigateTo(AppScreen.REQUESTS) },
                    modifier = Modifier.weight(1f)
                )
                DashboardStatCard(
                    title = "Saved",
                    value = "${uiState.savedProjects.size}",
                    icon = Icons.Default.Bookmark,
                    onClick = { viewModel.navigateTo(AppScreen.PROJECTS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Section Header + Search & Filter Controls for Active Student Projects
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Active Student Projects (${activeStudentProjects.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Live UMS academic, competition, research & hackathon teams",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { viewModel.navigateTo(AppScreen.PROJECTS) },
                        modifier = Modifier.testTag("dashboard_view_all_projects_btn")
                    ) {
                        Text("Full Directory")
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search active projects by title, skill, faculty, or owner...") },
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
                        .testTag("dashboard_active_projects_search")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = onlyOpenRecruiting,
                        onClick = { onlyOpenRecruiting = !onlyOpenRecruiting },
                        label = { Text("Recruiting Now") },
                        leadingIcon = if (onlyOpenRecruiting) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.testTag("dashboard_filter_recruiting")
                    )
                    val projectTypes = listOf("All") + SyntheticSeedData.validProjectTypes
                    projectTypes.forEach { type ->
                        FilterChip(
                            selected = selectedTypeFilter == type,
                            onClick = { selectedTypeFilter = type },
                            label = { Text(type.replaceFirstChar { it.uppercase() }) },
                            modifier = Modifier.testTag("dashboard_filter_type_$type")
                        )
                    }
                }
            }
        }

        // LazyColumn items for Active Student Projects
        if (activeStudentProjects.isEmpty()) {
            item {
                OutlinedCard(
                    shape = RoundedCornerShape(16.dp),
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
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No active student projects match your filter.",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(
                            onClick = {
                                searchQuery = ""
                                selectedTypeFilter = "All"
                                onlyOpenRecruiting = false
                            }
                        ) {
                            Text("Reset Filters")
                        }
                    }
                }
            }
        } else {
            items(
                items = activeStudentProjects,
                key = { "dashboard_active_proj_${it.project.id}" }
            ) { fullProj ->
                ActiveStudentProjectDashboardCard(
                    fullProject = fullProj,
                    uiState = uiState,
                    onOpenDetail = { viewModel.openProjectDetail(fullProj.project.id) },
                    onToggleSave = { viewModel.toggleSavedProject(fullProj.project.id) },
                    onFindCandidates = {
                        viewModel.selectOwnerProjectForCandidateMatching(fullProj.project.id)
                        viewModel.navigateTo(AppScreen.MATCH_HUB)
                    }
                )
            }
        }

        // Top Explainable Project Recommendations Section
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Top Explainable Matches For You",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "40% Skills • 25% Interests • 20% Schedule • 15% Type",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { viewModel.navigateTo(AppScreen.MATCH_HUB) }) {
                    Text("See All")
                }
            }
        }

        if (uiState.recommendedProjectsForMe.isEmpty()) {
            item {
                OutlinedCard(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No additional unjoined open projects match all mandatory requirements right now.",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Tip: Update your skills or weekly availability in Profile, or switch personas in the top bar to compare student match scores.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.recommendedProjectsForMe.take(2),
                key = { "rec_${it.project.project.id}" }
            ) { match ->
                ElevatedCard(
                    onClick = { viewModel.openProjectDetail(match.project.project.id) },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_match_card_${match.project.project.id}")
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
                                    text = match.project.project.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Owner: ${match.project.ownerName} • ${match.project.project.projectType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusChip(status = "${match.project.remainingSlots} slots left")
                        }

                        ExplainableMatchBreakdownPanel(breakdown = match.breakdown)
                    }
                }
            }
        }
    }

    if (showCreateProjectModal) {
        CreateProjectDialog(
            uiState = uiState,
            onDismiss = { showCreateProjectModal = false },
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
                showCreateProjectModal = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveStudentProjectDashboardCard(
    fullProject: FullProject,
    uiState: ProjectLinkUiState,
    onOpenDetail: () -> Unit,
    onToggleSave: () -> Unit,
    onFindCandidates: () -> Unit
) {
    val currentUserId = uiState.currentUser?.id
    val isOwner = fullProject.project.ownerId == currentUserId
    val isActiveMember = fullProject.activeMembers.any { it.member.studentId == currentUserId }
    val currentStudent = uiState.currentFullProfile

    val matchEval = remember(currentStudent, fullProject) {
        if (currentStudent != null && !isOwner) {
            MatchingEngine.evaluate(
                student = currentStudent,
                project = fullProject,
                checkCandidateConsent = false
            )
        } else null
    }

    val capacityProgress = remember(fullProject.filledMemberSlots, fullProject.project.slotsNeeded) {
        if (fullProject.project.slotsNeeded <= 0) 1f
        else (fullProject.filledMemberSlots.toFloat() / fullProject.project.slotsNeeded.toFloat()).coerceIn(0f, 1f)
    }

    ElevatedCard(
        onClick = onOpenDetail,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_active_project_card_${fullProject.project.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top badges + Bookmark action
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
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = fullProject.project.projectType.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (isOwner) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "OWNER",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        } else if (isActiveMember) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "MEMBER",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = fullProject.project.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Lead: ${fullProject.ownerName} • ${fullProject.ownerFaculty}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (matchEval != null) {
                        MatchScoreBadge(scorePercent = matchEval.breakdown.totalScorePercent)
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier.testTag("dashboard_bookmark_${fullProject.project.id}")
                    ) {
                        Icon(
                            imageVector = if (fullProject.isSavedByCurrentUser) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save Project",
                            tint = if (fullProject.isSavedByCurrentUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Project description
            Text(
                text = fullProject.project.description,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Required skills FlowRow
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

            // Team Capacity Progress & Schedule Summary
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Team Roster: ${fullProject.filledMemberSlots}/${fullProject.project.slotsNeeded} slots filled (${fullProject.remainingSlots} open)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Min ${fullProject.project.minWeeklyHours}h/wk" +
                            (fullProject.project.deadline?.let { " • Due $it" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { capacityProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
                if (fullProject.meetingSlots.isNotEmpty()) {
                    Text(
                        text = "Schedule (Asia/Kuching): " + fullProject.meetingSlots.joinToString(", ") {
                            "${it.weekdayLabel} ${it.startTime}–${it.endTime}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick Actions Footer
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isActiveMember || isOwner) {
                    FilledTonalButton(
                        onClick = onOpenDetail,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_open_workspace_${fullProject.project.id}")
                    ) {
                        Icon(Icons.Default.SpaceDashboard, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Workspace")
                    }
                } else {
                    Button(
                        onClick = onOpenDetail,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_inspect_apply_${fullProject.project.id}")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (fullProject.isFull) "Inspect Project" else "Inspect & Apply")
                    }
                }

                if (isOwner) {
                    OutlinedButton(
                        onClick = onFindCandidates,
                        modifier = Modifier.testTag("dashboard_find_candidates_${fullProject.project.id}")
                    ) {
                        Icon(Icons.Default.PersonSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Candidates")
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardStatCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
