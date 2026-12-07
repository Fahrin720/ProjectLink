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
import com.example.data.local.SyntheticSeedData
import com.example.data.repository.SkillSelectionInput
import com.example.data.repository.TimeSlotInput
import com.example.ui.viewmodel.ProjectLinkUiState
import com.example.ui.viewmodel.ProjectLinkViewModel

@Composable
fun RequestsAndNotificationsScreen(
    uiState: ProjectLinkUiState,
    viewModel: ProjectLinkViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Owner Inbox (${uiState.incomingApplicationsToMyProjects.size})") },
                modifier = Modifier.testTag("req_tab_owner_inbox")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("My Apps (${uiState.myOutgoingApplications.size})") },
                modifier = Modifier.testTag("req_tab_my_apps")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Invites (${uiState.myIncomingInvitations.size + uiState.mySentInvitations.size})") },
                modifier = Modifier.testTag("req_tab_invites")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Alerts (${uiState.unreadNotificationCount})") },
                modifier = Modifier.testTag("req_tab_notifications")
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        Text(
                            text = "Incoming Applications to Your Projects (decide_application RPC)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (uiState.incomingApplicationsToMyProjects.isEmpty()) {
                        item {
                            Text(
                                text = "No incoming applications for your projects yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(uiState.incomingApplicationsToMyProjects, key = { it.application.id }) { app ->
                            ElevatedCard(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("incoming_app_card_${app.application.id}")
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${app.applicantName} → ${app.projectTitle}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = app.applicantFaculty,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusChip(status = app.application.status)
                                    }

                                    if (app.applicantSkills.isNotEmpty()) {
                                        Text(
                                            text = "Skills: ${app.applicantSkills.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (!app.application.note.isNullOrBlank()) {
                                        Text(
                                            text = "\"${app.application.note}\"",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }

                                    if (app.application.status == "pending") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { viewModel.decideApplication(app.application.id, "accepted") },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("inbox_accept_app_${app.application.id}")
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Accept")
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.decideApplication(app.application.id, "declined") },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("inbox_decline_app_${app.application.id}")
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

                1 -> {
                    item {
                        Text(
                            text = "My Submitted Applications (withdraw_application RPC)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (uiState.myOutgoingApplications.isEmpty()) {
                        item {
                            Text(
                                text = "You haven't applied to any projects yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(uiState.myOutgoingApplications, key = { it.application.id }) { app ->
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
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.projectTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Owner: ${app.projectOwnerName} • ${app.projectType}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusChip(status = app.application.status)
                                    }
                                    if (!app.application.note.isNullOrBlank()) {
                                        Text(
                                            text = "Your note: \"${app.application.note}\"",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    if (app.application.status == "pending") {
                                        OutlinedButton(
                                            onClick = { viewModel.withdrawApplication(app.application.id) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("withdraw_app_btn_${app.application.id}")
                                        ) {
                                            Text("Withdraw Pending Application")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Text(
                            text = "Invitations Received by You (respond_invitation RPC)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (uiState.myIncomingInvitations.isEmpty()) {
                        item {
                            Text(
                                text = "No invitations received yet. (Tip: Switch to Student C Nurul to respond to Aisyah's Borneo Reef AI invitation!)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(uiState.myIncomingInvitations, key = { it.invitation.id }) { inv ->
                            ElevatedCard(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("incoming_inv_card_${inv.invitation.id}")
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = inv.projectTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Invited by ${inv.inviterName} • ${inv.projectType}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusChip(status = inv.invitation.status)
                                    }
                                    if (!inv.invitation.note.isNullOrBlank()) {
                                        Text(
                                            text = "\"${inv.invitation.note}\"",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (inv.invitation.status == "pending") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { viewModel.respondInvitation(inv.invitation.id, "accepted") },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("accept_inv_btn_${inv.invitation.id}")
                                            ) {
                                                Text("Accept Invite")
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.respondInvitation(inv.invitation.id, "declined") },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("decline_inv_btn_${inv.invitation.id}")
                                            ) {
                                                Text("Decline")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Invitations Sent by You (cancel_invitation RPC)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(uiState.mySentInvitations, key = { "sent_${it.invitation.id}" }) { inv ->
                        ElevatedCard(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "To ${inv.inviteeName} → ${inv.projectTitle}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusChip(status = inv.invitation.status)
                                }
                                if (inv.invitation.status == "pending") {
                                    OutlinedButton(
                                        onClick = { viewModel.cancelInvitation(inv.invitation.id) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("cancel_inv_btn_${inv.invitation.id}")
                                    ) {
                                        Text("Cancel Pending Invitation")
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Notifications (${uiState.unreadNotificationCount} unread)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (uiState.unreadNotificationCount > 0) {
                                TextButton(onClick = { viewModel.markAllNotificationsRead() }) {
                                    Text("Mark All Read")
                                }
                            }
                        }
                    }
                    items(uiState.myNotifications, key = { it.id }) { notif ->
                        ElevatedCard(
                            onClick = { viewModel.markNotificationRead(notif.id) },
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
                                        text = notif.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = notif.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusChip(status = if (notif.readAt == null) "Unread" else "Read")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAndOnboardingScreen(
    uiState: ProjectLinkUiState,
    viewModel: ProjectLinkViewModel
) {
    val existing = uiState.currentFullProfile
    val uid = uiState.currentUser?.id ?: ""

    var displayName by remember(uid, existing) {
        mutableStateOf(existing?.profile?.displayName ?: "")
    }
    var faculty by remember(uid, existing) {
        mutableStateOf(existing?.profile?.faculty ?: SyntheticSeedData.umsFaculties.first())
    }
    var programme by remember(uid, existing) {
        mutableStateOf(existing?.profile?.programme ?: "HC00 — Software Engineering")
    }
    var yearText by remember(uid, existing) {
        mutableStateOf((existing?.profile?.yearOfStudy ?: 2).toString())
    }
    var weeklyHoursText by remember(uid, existing) {
        mutableStateOf((existing?.profile?.weeklyHours ?: 10).toString())
    }
    var bio by remember(uid, existing) {
        mutableStateOf(existing?.profile?.bio ?: "")
    }
    var discoverable by remember(uid, existing) {
        mutableStateOf(existing?.profile?.discoverable ?: false)
    }

    val selectedTypes = remember(uid, existing) {
        mutableStateListOf<String>().apply {
            addAll(existing?.profile?.preferredProjectTypes ?: listOf("Innovation"))
        }
    }

    // SkillId -> Proficiency
    val selectedSkills = remember(uid, existing) {
        mutableStateMapOf<String, String>().apply {
            existing?.skills?.forEach { put(it.skill.id, it.proficiency) }
        }
    }

    val selectedInterests = remember(uid, existing) {
        mutableStateListOf<String>().apply {
            existing?.interests?.forEach { add(it.id) }
        }
    }

    val availabilitySlots = remember(uid, existing) {
        mutableStateListOf<TimeSlotInput>().apply {
            existing?.availabilitySlots?.forEach {
                add(TimeSlotInput(it.weekday, it.startTime, it.endTime))
            }
        }
    }

    var newSlotDay by remember { mutableIntStateOf(6) }
    var newSlotStart by remember { mutableStateOf("10:00") }
    var newSlotEnd by remember { mutableStateOf("12:00") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Text(
                text = "Normalized Profile & Onboarding (save_my_profile RPC)",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Atomically updates profiles, student_skills, student_interests, and availability_slots.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Core Identity & Opt-In Discovery Consent Card
        item {
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name (2–120 chars)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    OutlinedTextField(
                        value = faculty,
                        onValueChange = { faculty = it },
                        label = { Text("UMS Faculty (2–120 chars)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_faculty_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = programme,
                            onValueChange = { programme = it },
                            label = { Text("Programme Code/Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = yearText,
                            onValueChange = { yearText = it.filter { c -> c.isDigit() } },
                            label = { Text("Year (1–8)") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                    }

                    OutlinedTextField(
                        value = weeklyHoursText,
                        onValueChange = { weeklyHoursText = it.filter { c -> c.isDigit() } },
                        label = { Text("Available Weekly Commitment Hours (0–168)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_weekly_hours_input")
                    )

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Bio & Project Experience (<= 1500 chars)") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_bio_input")
                    )

                    // Opt-In Discovery Consent Card
                    Surface(
                        color = if (discoverable) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Checkbox(
                                checked = discoverable,
                                onCheckedChange = { discoverable = it },
                                modifier = Modifier.testTag("profile_discoverable_checkbox")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Opt In to Public Student Candidate Discovery",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "When enabled, records consent_at timestamp and allows project owners to see your display profile and send invitations. Uncheck anytime to withdraw immediately.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }

        // Preferred Project Types
        item {
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Preferred Project Types (15% Match Goal Weight)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SyntheticSeedData.validProjectTypes.forEach { t ->
                            val selected = t in selectedTypes
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) selectedTypes.remove(t)
                                    else selectedTypes.add(t)
                                },
                                label = { Text(t) }
                            )
                        }
                    }
                }
            }
        }

        // Normalized Skills & Proficiency Picker
        item {
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Normalized Skills & Proficiency (student_skills • 40% Weight)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap a skill to cycle: Unselected → Beginner → Intermediate → Advanced → Unselected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.allSkills.forEach { skill ->
                            val prof = selectedSkills[skill.id]
                            FilterChip(
                                selected = prof != null,
                                onClick = {
                                    when (prof) {
                                        null -> selectedSkills[skill.id] = "beginner"
                                        "beginner" -> selectedSkills[skill.id] = "intermediate"
                                        "intermediate" -> selectedSkills[skill.id] = "advanced"
                                        else -> selectedSkills.remove(skill.id)
                                    }
                                },
                                label = {
                                    Text(
                                        text = if (prof != null) "${skill.name} ($prof)" else skill.name,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("skill_chip_${skill.id}")
                            )
                        }
                    }
                }
            }
        }

        // Normalized Interests Picker
        item {
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Academic & Project Interests (student_interests • 25% Weight)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.allInterests.forEach { interest ->
                            val selected = interest.id in selectedInterests
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) selectedInterests.remove(interest.id)
                                    else selectedInterests.add(interest.id)
                                },
                                label = { Text(interest.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        // Weekly Availability Scheduler (Asia/Kuching)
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
                        text = "Weekly Availability Slots (Asia/Kuching • 20% Weight)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    availabilitySlots.forEachIndexed { index, slot ->
                        val dayName = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                            .getOrElse(slot.weekday - 1) { "Day ${slot.weekday}" }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "• $dayName: ${slot.startTime} – ${slot.endTime}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            IconButton(
                                onClick = { availabilitySlots.removeAt(index) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Slot")
                            }
                        }
                    }

                    HorizontalDivider()

                    Text("Add Recurring Slot:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
                            .forEach { (d, label) ->
                                FilterChip(
                                    selected = newSlotDay == d,
                                    onClick = { newSlotDay = d },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newSlotStart,
                            onValueChange = { newSlotStart = it },
                            label = { Text("Start (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newSlotEnd,
                            onValueChange = { newSlotEnd = it },
                            label = { Text("End (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                availabilitySlots.add(
                                    TimeSlotInput(
                                        weekday = newSlotDay,
                                        startTime = newSlotStart,
                                        endTime = newSlotEnd
                                    )
                                )
                            }
                        ) {
                            Text("Add")
                        }
                    }
                }
            }
        }

        // Save Profile Button
        item {
            Button(
                onClick = {
                    val skillInputs = selectedSkills.map { (id, prof) ->
                        SkillSelectionInput(skillId = id, proficiency = prof)
                    }
                    viewModel.saveMyProfile(
                        displayName = displayName,
                        faculty = faculty,
                        programme = programme,
                        yearOfStudy = yearText.toIntOrNull()?.coerceIn(1, 8),
                        bio = bio,
                        weeklyHours = weeklyHoursText.toIntOrNull()?.coerceIn(0, 168),
                        preferredProjectTypes = selectedTypes.toList(),
                        discoverable = discoverable,
                        skills = skillInputs,
                        interests = selectedInterests.toList(),
                        slots = availabilitySlots.toList()
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_my_profile_btn")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Profile (save_my_profile RPC)")
            }
        }
    }
}
