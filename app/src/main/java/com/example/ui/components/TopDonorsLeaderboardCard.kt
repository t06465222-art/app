package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AnonymousDonorEntry
import com.example.model.DonorPreferences
import com.example.model.LeaderboardScope
import com.example.model.PersonalImpactStats
import com.example.model.SupportedCurrency
import com.example.model.TopDonorsLeaderboardEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReliefColors

@Composable
fun TopDonorsLeaderboardCard(
    personalStats: PersonalImpactStats,
    preferences: DonorPreferences,
    displayCurrency: SupportedCurrency,
    rateFromUsd: Double,
    onParticipateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    var selectedScope by remember { mutableStateOf(LeaderboardScope.ALL_TIME) }
    var showAllEntries by remember { mutableStateOf(false) }

    val leaderboard = remember(selectedScope, personalStats, preferences) {
        TopDonorsLeaderboardEngine.build(
            scope = selectedScope,
            personalStats = personalStats,
            preferences = preferences
        )
    }

    val topContributionUsd = leaderboard.entries.firstOrNull()?.totalContributedUsd?.coerceAtLeast(1.0) ?: 1.0
    val visibleEntries = if (showAllEntries) {
        leaderboard.entries
    } else {
        leaderboard.entries.take(5)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("top_donors_leaderboard_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, reliefColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Box(
                            modifier = Modifier.padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Top donors leaderboard trophy",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Top Anonymous Donors",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${leaderboard.totalCommunityDonors} privacy-shielded contributors (${displayCurrency.code})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = reliefColors.verifiedContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = reliefColors.onVerifiedContainer
                        )
                        Text(
                            text = "Anonymous",
                            style = MaterialTheme.typography.labelSmall,
                            color = reliefColors.onVerifiedContainer
                        )
                    }
                }
            }

            // Scope Filter Chips (All Time / This Month)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LeaderboardScope.entries.forEach { scope ->
                    val selected = scope == selectedScope
                    FilterChip(
                        selected = selected,
                        onClick = { selectedScope = scope },
                        label = { Text(scope.label) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics {
                                contentDescription = "Show anonymous donor leaderboard for ${scope.label}"
                                stateDescription = if (selected) "Selected" else "Not selected"
                            }
                            .testTag("leaderboard_scope_${scope.name.lowercase()}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = reliefColors.cardBorder,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            // Ranked Entries
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                visibleEntries.forEach { entry ->
                    LeaderboardDonorRow(
                        entry = entry,
                        maxUsd = topContributionUsd,
                        displayCurrency = displayCurrency,
                        rateFromUsd = rateFromUsd
                    )
                }
            }

            if (leaderboard.entries.size > 5) {
                TextButton(
                    onClick = { showAllEntries = !showAllEntries },
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .heightIn(min = 48.dp)
                        .testTag("leaderboard_toggle_expand_button")
                ) {
                    Icon(
                        imageVector = if (showAllEntries) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showAllEntries) {
                            "Show Top 5"
                        } else {
                            "View All ${leaderboard.entries.size} Ranked Donors"
                        }
                    )
                }
            }

            HorizontalDivider(color = reliefColors.cardBorder)

            // User Standing & Community Participation Prompt
            val userEntry = leaderboard.currentUserEntry
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (userEntry != null) {
                                    "Your Anonymous Rank: #${userEntry.rank}"
                                } else {
                                    "Join the Anonymous Community"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = when {
                                    userEntry == null ->
                                        "Contribute ${displayCurrency.formatFromUsd(leaderboard.amountToNextRankUsd, rateFromUsd)} to appear on the ${selectedScope.label.lowercase()} board."
                                    userEntry.rank == 1 ->
                                        "Leading all anonymous community stewards (${displayCurrency.formatFromUsd(userEntry.totalContributedUsd, rateFromUsd)})."
                                    else ->
                                        "${displayCurrency.formatFromUsd(leaderboard.amountToNextRankUsd, rateFromUsd)} away from Rank #${userEntry.rank - 1}."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Button(
                        onClick = onParticipateClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics {
                                contentDescription = if (userEntry != null) {
                                    "Make a direct relief donation to boost your anonymous rank from number ${userEntry.rank}"
                                } else {
                                    "Make an anonymous donation to join the Top Donors leaderboard"
                                }
                            }
                            .testTag("leaderboard_participate_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (userEntry != null) {
                                "Boost Rank with Direct Relief"
                            } else {
                                "Give Quietly & Join Leaderboard"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TopDonorsSpotlightCard(
    personalStats: PersonalImpactStats,
    preferences: DonorPreferences,
    displayCurrency: SupportedCurrency,
    rateFromUsd: Double,
    onOpenFullLeaderboard: () -> Unit,
    onParticipateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    val leaderboard = remember(personalStats, preferences) {
        TopDonorsLeaderboardEngine.build(
            scope = LeaderboardScope.ALL_TIME,
            personalStats = personalStats,
            preferences = preferences
        )
    }
    val topThree = leaderboard.entries.take(3)
    val maxUsd = topThree.firstOrNull()?.totalContributedUsd?.coerceAtLeast(1.0) ?: 1.0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("top_donors_spotlight_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, reliefColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Top Anonymous Donors",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Community stewards ranked quietly (${displayCurrency.code})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = onOpenFullLeaderboard,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("spotlight_view_full_leaderboard_button")
                ) {
                    Text("Full Board")
                }
            }

            topThree.forEach { entry ->
                LeaderboardDonorRow(
                    entry = entry,
                    maxUsd = maxUsd,
                    displayCurrency = displayCurrency,
                    rateFromUsd = rateFromUsd
                )
            }

            val userEntry = leaderboard.currentUserEntry
            OutlinedButton(
                onClick = onParticipateClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .semantics {
                        contentDescription = if (userEntry != null) {
                            "Give quietly again to advance your anonymous rank from number ${userEntry.rank}"
                        } else {
                            "Contribute quietly to join the Top Anonymous Donors rankings"
                        }
                    }
                    .testTag("spotlight_join_leaderboard_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (userEntry != null) {
                        "Your Anonymous Rank: #${userEntry.rank} · Give Again"
                    } else {
                        "Contribute Quietly to Join Rankings"
                    },
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun LeaderboardDonorRow(
    entry: AnonymousDonorEntry,
    maxUsd: Double,
    displayCurrency: SupportedCurrency,
    rateFromUsd: Double
) {
    val reliefColors = LocalReliefColors.current
    val fraction = (entry.totalContributedUsd / maxUsd).toFloat().coerceIn(0.06f, 1f)

    val rowBackground = when {
        entry.isCurrentUser -> MaterialTheme.colorScheme.primaryContainer
        entry.rank == 1 -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val rowBorderColor = when {
        entry.isCurrentUser -> MaterialTheme.colorScheme.primary
        entry.rank == 1 -> MaterialTheme.colorScheme.secondary
        else -> reliefColors.cardBorder
    }
    val badgeBg = when (entry.rank) {
        1 -> MaterialTheme.colorScheme.secondary
        2 -> MaterialTheme.colorScheme.primary
        3 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.surface
    }
    val badgeFg = when (entry.rank) {
        1 -> MaterialTheme.colorScheme.onSecondary
        2 -> MaterialTheme.colorScheme.onPrimary
        3 -> MaterialTheme.colorScheme.onTertiary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val barFillColor = when {
        entry.isCurrentUser -> MaterialTheme.colorScheme.primary
        entry.rank == 1 -> MaterialTheme.colorScheme.secondary
        else -> reliefColors.verifiedAccent
    }
    val trackColor = reliefColors.chartTrack

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_row_${entry.id}"),
        shape = RoundedCornerShape(12.dp),
        color = rowBackground,
        border = BorderStroke(if (entry.isCurrentUser || entry.rank == 1) 1.2.dp else 1.dp, rowBorderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "#${entry.rank}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = badgeFg
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.anonymousHandle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${entry.badgeTitle} · ${entry.regionTag}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = displayCurrency.formatFromUsd(entry.totalContributedUsd, rateFromUsd),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${entry.unitsFunded} units · ${entry.giftsCount} gifts",
                        style = MaterialTheme.typography.labelSmall,
                        color = reliefColors.verifiedAccent
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            ) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = barFillColor,
                    topLeft = Offset.Zero,
                    size = Size(size.width * fraction, size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}
