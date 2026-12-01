package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Campaign
import com.example.model.FxRatesState
import com.example.model.ImpactEvent
import com.example.model.ImpactTranslator
import com.example.model.SupportedCurrency
import com.example.ui.components.CurrencyBadgeSelector
import com.example.ui.components.GoalReachedCelebrationBanner
import com.example.ui.components.MilestoneProgressTracker
import com.example.ui.components.TangibleImpactTranslationCard
import com.example.ui.components.campaignImageRes
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReliefColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CampaignDetailScreen(
    campaign: Campaign?,
    impactEvents: List<ImpactEvent>,
    displayCurrency: SupportedCurrency,
    fxRates: FxRatesState,
    onBack: () -> Unit,
    onOpenCurrencyPicker: () -> Unit,
    onDonateWithUsdAmount: (Campaign, Double?) -> Unit,
    onCelebrateGoal: (Campaign) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val reliefColors = LocalReliefColors.current
    val rate = fxRates.rateFor(displayCurrency)

    if (campaign == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Campaign dossier unavailable", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(onClick = onBack) { Text("Return to Relief") }
        }
        return
    }

    val campaignEvents = impactEvents.filter { it.campaignId == campaign.id }
    val sampleImpact = ImpactTranslator.translate(campaign.unitCostUsd * 3.0, campaign)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, reliefColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back)
                            )
                        }
                        Column {
                            Text(
                                text = "Field Dossier",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = campaign.verifiedAuditCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = reliefColors.verifiedAccent
                            )
                        }
                    }
                    CurrencyBadgeSelector(
                        currency = displayCurrency,
                        fxRates = fxRates,
                        onClick = onOpenCurrencyPicker
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, reliefColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${displayCurrency.formatFromUsd(campaign.unitCostUsd, rate, showDecimals = true)} / unit",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "100% net settlement to ${campaign.partnerName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = { onDonateWithUsdAmount(campaign, null) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics {
                                contentDescription = "Donate to ${campaign.title}, ${displayCurrency.formatFromUsd(campaign.unitCostUsd, rate, showDecimals = true)} ${displayCurrency.code} per ${campaign.unitLabel}"
                            }
                            .testTag("detail_donate_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.donate_cta))
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = campaignImageRes(campaign.imageKey)),
                            contentDescription = campaign.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp),
                            contentScale = ContentScale.Crop
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = stringResource(R.string.cd_verified_badge),
                                    tint = reliefColors.verifiedAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${campaign.partnerName} · ${campaign.region}, ${campaign.country}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = reliefColors.verifiedAccent
                                )
                            }

                            Text(
                                text = campaign.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (campaign.isGoalReached) {
                                GoalReachedCelebrationBanner(
                                    onCelebrateClick = { onCelebrateGoal(campaign) },
                                    modifier = Modifier.testTag("detail_goal_celebration_banner")
                                )
                            }

                            Text(
                                text = campaign.fullBrief,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            HorizontalDivider(color = reliefColors.cardBorder)

                            MilestoneProgressTracker(
                                campaign = campaign,
                                displayCurrency = displayCurrency,
                                rateFromUsd = rate,
                                showMilestoneList = true
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "${campaign.unitsDelivered} / ${campaign.totalUnitsTarget}",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${campaign.unitLabel}s delivered",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Groups,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "${campaign.activeDonorsCount}",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = JetBrainsMonoFontFamily
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "Quiet contributors",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Direct Unit Allocation",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Select an exact physical relief package to pre-fill multi-currency checkout:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 3, 5, 10).forEach { unitCount ->
                                val usdCost = campaign.unitCostUsd * unitCount
                                val formattedTierCost = displayCurrency.formatFromUsd(usdCost, rate)
                                OutlinedButton(
                                    onClick = { onDonateWithUsdAmount(campaign, usdCost) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .semantics {
                                            contentDescription = "Donate $unitCount ${campaign.unitLabel}${if (unitCount > 1) "s" else ""} for $formattedTierCost ${displayCurrency.code} to ${campaign.title}"
                                        }
                                        .testTag("unit_tier_$unitCount"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, reliefColors.cardBorder),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "${unitCount}x",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = formattedTierCost,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Example: 3x (${displayCurrency.formatFromUsd(campaign.unitCostUsd * 3, rate)}) equals ~${sampleImpact.mealsProvided} meals provided",
                            style = MaterialTheme.typography.bodySmall,
                            color = reliefColors.verifiedAccent
                        )
                    }
                }
            }

            item {
                TangibleImpactTranslationCard(translation = sampleImpact)
            }

            item {
                Text(
                    text = "Verified Field Dispatches (${campaignEvents.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(campaignEvents, key = { it.id }) { event ->
                ImpactEventCard(
                    event = event,
                    displayCurrency = displayCurrency,
                    rateFromUsd = rate
                )
            }
        }
    }
}

@Composable
fun ImpactEventCard(
    event: ImpactEvent,
    displayCurrency: SupportedCurrency,
    rateFromUsd: Double,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    val timeFormatter = SimpleDateFormat("MMM d, HH:mm", Locale.US)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("impact_event_${event.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, reliefColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = reliefColors.verifiedContainer
                ) {
                    Text(
                        text = "+${event.unitsDelta} ${event.unitLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = reliefColors.onVerifiedContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = timeFormatter.format(Date(event.timestampMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = event.milestoneTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = event.details,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${event.region} · ${event.verificationSource}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = displayCurrency.formatFromUsd(event.usdEquivalent, rateFromUsd),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
