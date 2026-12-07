package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.UserAccountEntity
import com.example.domain.matching.MatchBreakdown
import com.example.ui.theme.*

@Composable
fun SyntheticDemoDisclosureBanner(
    currentUser: UserAccountEntity?,
    allUsers: List<UserAccountEntity>,
    onSwitchPersona: (String) -> Unit,
    onSignOut: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "Synthetic Demo Notice",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SYNTHETIC DEMO DATA • FICTIONAL UMS PROFILES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (currentUser != null) {
                    TextButton(
                        onClick = onSignOut,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .testTag("top_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = "Sign Out",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sign Out", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (allUsers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Persona:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    allUsers.forEach { user ->
                        val selected = currentUser?.id == user.id
                        val shortLabel = when {
                            user.email.startsWith("aisyah") -> "A: Aisyah (Owner)"
                            user.email.startsWith("daniel") -> "B: Daniel (UI/UX)"
                            user.email.startsWith("nurul") -> "C: Nurul (Data)"
                            user.email.startsWith("hafiz") -> "D: Hafiz (Opt-Out)"
                            user.role == "admin" -> "Admin Moderator"
                            else -> user.email.substringBefore("@")
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onSwitchPersona(user.id) },
                            label = {
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("persona_chip_${user.email.substringBefore("@")}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MatchScoreBadge(scorePercent: Int, modifier: Modifier = Modifier) {
    val bgColor = when {
        scorePercent >= 80 -> EmeraldSuccess
        scorePercent >= 60 -> UmsSapphire
        scorePercent >= 40 -> KinabaluGold
        else -> Color(0xFF64748B)
    }
    Surface(
        color = bgColor.copy(alpha = 0.14f),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.border(1.dp, bgColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AutoGraph,
                contentDescription = "Heuristic Match Score",
                tint = bgColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$scorePercent% Heuristic Match",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = bgColor
            )
        }
    }
}

@Composable
fun ExplainableMatchBreakdownPanel(
    breakdown: MatchBreakdown,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Explainable Match Breakdown (40/25/20/15)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                MatchScoreBadge(scorePercent = breakdown.totalScorePercent)
            }

            // 4 weighted metric bars
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                WeightBarRow(
                    label = "Skill Coverage (max 40%)",
                    points = breakdown.skillScorePoints,
                    maxPoints = 40.0,
                    color = UmsSapphire
                )
                WeightBarRow(
                    label = "Shared Interests (max 25%)",
                    points = breakdown.interestScorePoints,
                    maxPoints = 25.0,
                    color = BorneoTeal
                )
                WeightBarRow(
                    label = "Asia/Kuching Schedule Overlap (max 20%)",
                    points = breakdown.scheduleScorePoints,
                    maxPoints = 20.0,
                    color = KinabaluGold
                )
                WeightBarRow(
                    label = "Project Type Alignment (max 15%)",
                    points = breakdown.goalScorePoints,
                    maxPoints = 15.0,
                    color = EmeraldSuccess
                )
            }

            // Explanation bullets
            if (breakdown.explanationChips.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    breakdown.explanationChips.forEach { reason ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Text(
                text = "Note: Scores use transparent heuristic weights (skills, interests, schedule, project type) and are not an AI or guaranteed prediction.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeightBarRow(
    label: String,
    points: Double,
    maxPoints: Double,
    color: Color
) {
    val progress = (points / maxPoints).toFloat().coerceIn(0f, 1f)
    Column {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${points}/${maxPoints.toInt()} pts",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = color.copy(alpha = 0.15f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun StatusChip(status: String) {
    val (bg, fg) = when (status.lowercase()) {
        "open", "accepted", "active", "done", "resolved" ->
            EmeraldSuccessLight to EmeraldSuccess
        "pending", "in_progress", "review" ->
            KinabaluGoldLight to KinabaluGold
        "closed", "declined", "withdrawn", "cancelled", "removed", "left" ->
            CoralCrimsonLight to CoralCrimson
        else ->
            UmsSapphireLight to UmsSapphireDark
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = status.replace('_', ' ').uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
