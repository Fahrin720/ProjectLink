package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.ProjectLinkDatabase
import com.example.data.repository.ProjectLinkRepository
import com.example.ui.screens.*
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.CoralCrimsonLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessLight
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.ProjectLinkViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                ProjectLinkUMSApp()
            }
        }
    }
}

@Composable
fun ProjectLinkUMSApp(
    injectedRepository: ProjectLinkRepository? = null
) {
    val context = LocalContext.current
    val repository = remember(injectedRepository) {
        injectedRepository ?: ProjectLinkRepository(ProjectLinkDatabase.getInstance(context))
    }
    val viewModel: ProjectLinkViewModel = viewModel(
        factory = ProjectLinkViewModel.Factory(repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // BackHandler for non-root screens per navigation guidelines
    BackHandler(
        enabled = uiState.activeScreen != AppScreen.DASHBOARD && uiState.activeScreen != AppScreen.LANDING
    ) {
        if (uiState.activeScreen == AppScreen.PROJECT_DETAIL) {
            viewModel.navigateTo(AppScreen.PROJECTS)
        } else {
            viewModel.navigateTo(AppScreen.DASHBOARD)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                SyntheticDemoDisclosureBanner(
                    currentUser = uiState.currentUser,
                    allUsers = uiState.allUsers,
                    onSwitchPersona = { uid -> viewModel.switchDemoPersona(uid) },
                    onSignOut = { viewModel.signOut() }
                )

                AnimatedVisibility(visible = uiState.statusMessage != null) {
                    val msg = uiState.statusMessage ?: ""
                    Surface(
                        color = if (uiState.isErrorStatus) CoralCrimsonLight else EmeraldSuccessLight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("status_feedback_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (uiState.isErrorStatus) CoralCrimson else EmeraldSuccess,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.clearStatusMessage() },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss notification",
                                    tint = if (uiState.isErrorStatus) CoralCrimson else EmeraldSuccess,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (uiState.currentUser != null && uiState.activeScreen != AppScreen.LANDING) {
                val pendingActionCount =
                    uiState.incomingApplicationsToMyProjects.count { it.application.status == "pending" } +
                        uiState.myIncomingInvitations.count { it.invitation.status == "pending" } +
                        uiState.unreadNotificationCount

                NavigationBar {
                    NavigationBarItem(
                        selected = uiState.activeScreen == AppScreen.DASHBOARD,
                        onClick = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = "Home") },
                        label = { Text("Home") },
                        modifier = Modifier.testTag("nav_home")
                    )
                    NavigationBarItem(
                        selected = uiState.activeScreen == AppScreen.PROJECTS || uiState.activeScreen == AppScreen.PROJECT_DETAIL,
                        onClick = { viewModel.navigateTo(AppScreen.PROJECTS) },
                        icon = { Icon(Icons.Default.Workspaces, contentDescription = "Projects") },
                        label = { Text("Projects") },
                        modifier = Modifier.testTag("nav_projects")
                    )
                    NavigationBarItem(
                        selected = uiState.activeScreen == AppScreen.MATCH_HUB,
                        onClick = { viewModel.navigateTo(AppScreen.MATCH_HUB) },
                        icon = { Icon(Icons.Default.AutoGraph, contentDescription = "Matches") },
                        label = { Text("Matches") },
                        modifier = Modifier.testTag("nav_matches")
                    )
                    NavigationBarItem(
                        selected = uiState.activeScreen == AppScreen.REQUESTS,
                        onClick = { viewModel.navigateTo(AppScreen.REQUESTS) },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (pendingActionCount > 0) {
                                        Badge { Text("$pendingActionCount") }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Inbox, contentDescription = "Requests")
                            }
                        },
                        label = { Text("Inbox") },
                        modifier = Modifier.testTag("nav_requests")
                    )
                    NavigationBarItem(
                        selected = uiState.activeScreen == AppScreen.PROFILE,
                        onClick = { viewModel.navigateTo(AppScreen.PROFILE) },
                        icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text("Profile") },
                        modifier = Modifier.testTag("nav_profile")
                    )
                    NavigationBarItem(
                        selected = uiState.activeScreen == AppScreen.FEEDBACK_AND_ADMIN,
                        onClick = { viewModel.navigateTo(AppScreen.FEEDBACK_AND_ADMIN) },
                        icon = { Icon(Icons.Default.FactCheck, contentDescription = "Beta & Admin") },
                        label = { Text("Pilot") },
                        modifier = Modifier.testTag("nav_pilot")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.activeScreen) {
                AppScreen.LANDING -> LandingAndAuthScreen(uiState = uiState, viewModel = viewModel)
                AppScreen.DASHBOARD -> DashboardScreen(uiState = uiState, viewModel = viewModel)
                AppScreen.PROJECTS -> DiscoverProjectsScreen(uiState = uiState, viewModel = viewModel)
                AppScreen.PROJECT_DETAIL -> ProjectDetailAndWorkspaceScreen(uiState = uiState, viewModel = viewModel)
                AppScreen.MATCH_HUB -> MatchAndCandidateHubScreen(uiState = uiState, viewModel = viewModel)
                AppScreen.REQUESTS -> RequestsAndNotificationsScreen(uiState = uiState, viewModel = viewModel)
                AppScreen.PROFILE -> ProfileAndOnboardingScreen(uiState = uiState, viewModel = viewModel)
                AppScreen.FEEDBACK_AND_ADMIN -> FeedbackAndAdminScreen(uiState = uiState, viewModel = viewModel)
            }
        }
    }
}
