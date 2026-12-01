package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import com.example.model.CampaignCategory
import com.example.model.ImpactTranslator
import com.example.model.WorldwideCollectionSummary
import com.example.ui.MainUiState
import com.example.ui.components.CurrencyBadgeSelector
import com.example.ui.components.TangibleImpactTranslationCard
import com.example.ui.components.TopDonorsLeaderboardCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReliefColors

@Composable
fun ImpactTrackerScreen(
    uiState: MainUiState,
    onSelectImpactCampaignFilter: (String?) -> Unit,
    onOpenCurrencyPicker: () -> Unit,
    onParticipateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    val currency = uiState.preferences.preferredCurrency
    val rate = uiState.fxRates.rateFor(currency)

    val personalSettledUsd = uiState.personalImpactStats.totalSettledUsd
    val personalUnits = uiState.personalImpactStats.totalUnitsFunded
    val totalGlobalRaisedUsd = uiState.campaigns.sumOf { it.raisedUsd }
    val totalGlobalUnits = uiState.campaigns.sumOf { it.unitsDelivered }

    val visibleEvents = if (uiState.selectedImpactCampaignId == null) {
        uiState.impactEvents
    } else {
        uiState.impactEvents.filter { it.campaignId == uiState.selectedImpactCampaignId }
    }

    val sectorTotals = listOf(
        CampaignCategory.WIDOW_RATION,
        CampaignCategory.GIRLS_SUPPORT,
        CampaignCategory.SCHOOL_FEES,
        CampaignCategory.MEDICAL,
        CampaignCategory.WATER
    ).map { cat ->
        cat to uiState.campaigns.filter { it.category == cat }.sumOf { it.raisedUsd }
    }
    val maxSectorUsd = sectorTotals.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0

    val featuredCampaign = uiState.campaigns.firstOrNull()
    val translationTargetUsd = if (personalSettledUsd > 0.0) personalSettledUsd else 100.0
    val personalOrSampleTranslation = featuredCampaign?.let {
        ImpactTranslator.translate(translationTargetUsd, it)
    }
    val worldwideSummary = remember(uiState.campaigns) {
        WorldwideCollectionSummary.build(uiState.campaigns)
    }
    val maxCorridorUsd = worldwideSummary.corridors.maxOfOrNull { it.amountUsd }?.coerceAtLeast(1.0) ?: 1.0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Real-Time Impact",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Live milestones & tangible aid dispatches",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    CurrencyBadgeSelector(
                        currency = currency,
                        fxRates = uiState.fxRates,
                        onClick = onOpenCurrencyPicker
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large,
                        color = reliefColors.heroSurface
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TrackChanges,
                                    contentDescription = null,
                                    tint = reliefColors.heroSubtext,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "YOUR IMPACT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = reliefColors.heroSubtext
                                )
                            }
                            Text(
                                text = currency.formatFromUsd(personalSettledUsd, rate),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = reliefColors.onHeroSurface
                            )
                            Text(
                                text = "$personalUnits units funded",
                                style = MaterialTheme.typography.bodySmall,
                                color = reliefColors.heroSubtext
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, reliefColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "GLOBAL POOL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = currency.formatFromUsd(totalGlobalRaisedUsd, rate),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$totalGlobalUnits total units",
                                style = MaterialTheme.typography.bodySmall,
                                color = reliefColors.verifiedAccent
                            )
                        }
                    }
                }
            }

            item {
                TopDonorsLeaderboardCard(
                    personalStats = uiState.personalImpactStats,
                    preferences = uiState.preferences,
                    displayCurrency = currency,
                    rateFromUsd = rate,
                    onParticipateClick = onParticipateClick
                )
            }

            if (personalOrSampleTranslation != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (personalSettledUsd > 0.0) {
                                "Your Cumulative Tangible Outcomes"
                            } else {
                                "Benchmark: What ${currency.formatFromUsd(100.0, rate)} Delivers"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TangibleImpactTranslationCard(translation = personalOrSampleTranslation)
                    }
                }
            }

            item {
                val primaryBarColor = MaterialTheme.colorScheme.primary
                val secondaryBarColor = MaterialTheme.colorScheme.secondary
                val tertiaryBarColor = MaterialTheme.colorScheme.tertiary
                val trackColor = reliefColors.chartTrack

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Program Allocation (${currency.code})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        sectorTotals.forEachIndexed { idx, (category, amountUsd) ->
                            val fraction = (amountUsd / maxSectorUsd).toFloat().coerceIn(0.05f, 1f)
                            val barColor = when (idx % 3) {
                                0 -> primaryBarColor
                                1 -> secondaryBarColor
                                else -> tertiaryBarColor
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = category.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = currency.formatFromUsd(amountUsd, rate),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                ) {
                                    val radius = CornerRadius(size.height / 2f, size.height / 2f)
                                    drawRoundRect(
                                        color = trackColor,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width, size.height),
                                        cornerRadius = radius
                                    )
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width * fraction, size.height),
                                        cornerRadius = radius
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                val primaryBarColor = MaterialTheme.colorScheme.primary
                val verifiedBarColor = reliefColors.verifiedAccent
                val trackColor = reliefColors.chartTrack

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worldwide_impact_corridors_card"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Worldwide Donor Corridors (${currency.code})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${worldwideSummary.totalInternationalDonors} donors",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = reliefColors.verifiedAccent
                            )
                        }

                        worldwideSummary.corridors.forEachIndexed { idx, corridor ->
                            val fraction = (corridor.amountUsd / maxCorridorUsd).toFloat().coerceIn(0.06f, 1f)
                            val barColor = if (idx % 2 == 0) primaryBarColor else verifiedBarColor
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${corridor.regionName} (${corridor.currencyCodes})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${currency.formatFromUsd(corridor.amountUsd, rate)} · ${corridor.sharePercent}%",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                ) {
                                    val radius = CornerRadius(size.height / 2f, size.height / 2f)
                                    drawRoundRect(
                                        color = trackColor,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width, size.height),
                                        cornerRadius = radius
                                    )
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width * fraction, size.height),
                                        cornerRadius = radius
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(reliefColors.verifiedAccent)
                        )
                        Text(
                            text = "Live Field Milestones & Dispatches",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            val selected = uiState.selectedImpactCampaignId == null
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectImpactCampaignFilter(null) },
                                label = { Text("All Programs") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        contentDescription = "Show field milestones for all relief programs"
                                        stateDescription = if (selected) "Selected" else "Not selected"
                                    }
                                    .testTag("impact_filter_all"),
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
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
                        items(uiState.campaigns, key = { it.id }) { campaign ->
                            val selected = uiState.selectedImpactCampaignId == campaign.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectImpactCampaignFilter(campaign.id) },
                                label = { Text(campaign.category.label) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        contentDescription = "Filter milestones by ${campaign.title} (${campaign.category.label})"
                                        stateDescription = if (selected) "Selected" else "Not selected"
                                    }
                                    .testTag("impact_filter_${campaign.id}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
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
                }
            }

            items(visibleEvents, key = { it.id }) { event ->
                ImpactEventCard(
                    event = event,
                    displayCurrency = currency,
                    rateFromUsd = rate
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
