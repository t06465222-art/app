package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Campaign
import com.example.model.SupportedCurrency
import com.example.model.TangibleImpactTranslation
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReliefColors

/**
 * Real-time animated milestone progress tracker with solid opaque checkpoint markers
 * (25%, 50%, 75%, 100%) and remaining-to-milestone callout.
 */
@Composable
fun MilestoneProgressTracker(
    campaign: Campaign,
    displayCurrency: SupportedCurrency,
    rateFromUsd: Double,
    showMilestoneList: Boolean = true,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = campaign.progressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "campaign_milestone_progress"
    )
    val trackColor = reliefColors.chartTrack
    val fillColor = MaterialTheme.colorScheme.primary
    val milestoneReachedColor = reliefColors.verifiedAccent
    val milestonePendingColor = reliefColors.cardBorder

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
        ) {
            val barHeight = 8.dp.toPx()
            val barTop = (size.height - barHeight) / 2f
            val corner = CornerRadius(barHeight / 2f, barHeight / 2f)

            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, barTop),
                size = Size(size.width, barHeight),
                cornerRadius = corner
            )
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(0f, barTop),
                size = Size(size.width * animatedProgress, barHeight),
                cornerRadius = corner
            )

            // Milestone nodes at 25%, 50%, 75%, 100%
            val checkpoints = listOf(0.25f, 0.50f, 0.75f, 0.99f)
            val nodeRadius = 6.dp.toPx()
            checkpoints.forEach { checkpoint ->
                val cx = (size.width * checkpoint).coerceIn(nodeRadius, size.width - nodeRadius)
                val reached = animatedProgress >= checkpoint
                drawCircle(
                    color = if (reached) milestoneReachedColor else milestonePendingColor,
                    radius = nodeRadius,
                    center = Offset(cx, size.height / 2f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${displayCurrency.formatFromUsd(campaign.raisedUsd, rateFromUsd)} raised of ${displayCurrency.formatFromUsd(campaign.goalUsd, rateFromUsd)}",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${campaign.progressPercent}%",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (showMilestoneList) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                campaign.milestones.forEach { milestone ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        color = if (milestone.isReached) {
                            reliefColors.verifiedContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (milestone.isReached) reliefColors.verifiedAccent else reliefColors.cardBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = if (milestone.isReached) Icons.Filled.CheckCircle else Icons.Filled.Flag,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (milestone.isReached) reliefColors.verifiedAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${milestone.percent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (milestone.isReached) reliefColors.onVerifiedContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (campaign.progressPercent < 100) {
                Text(
                    text = "Next milestone (${campaign.nextMilestonePercent}%): ${displayCurrency.formatFromUsd(campaign.amountToNextMilestoneUsd, rateFromUsd)} remaining",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Live tangible impact grid translating a monetary donation into concrete aid outcomes:
 * primary campaign units, meals provided, medical kits delivered, widow ration parcels, and school fees.
 */
@Composable
fun TangibleImpactTranslationCard(
    translation: TangibleImpactTranslation,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = reliefColors.verifiedContainer,
        border = BorderStroke(1.dp, reliefColors.verifiedAccent)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Tangible Impact Translation",
                style = MaterialTheme.typography.labelLarge,
                color = reliefColors.onVerifiedContainer
            )
            Text(
                text = "Directly funds ${translation.primaryUnits} ${translation.primaryUnitLabel}${if (translation.primaryUnits == 1) "" else "s"}",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = reliefColors.onVerifiedContainer
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TangibleStatPill(
                    icon = Icons.Filled.Restaurant,
                    value = "${translation.mealsProvided}",
                    label = "Meals provided",
                    modifier = Modifier.weight(1f)
                )
                TangibleStatPill(
                    icon = Icons.Filled.LocalHospital,
                    value = "${translation.medicalKits}",
                    label = "Medical kits",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TangibleStatPill(
                    icon = Icons.Filled.VolunteerActivism,
                    value = "${translation.widowRations}",
                    label = "Widow rations",
                    modifier = Modifier.weight(1f)
                )
                TangibleStatPill(
                    icon = Icons.Filled.School,
                    value = "${translation.schoolFeeTerms}",
                    label = "School fee terms",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TangibleStatPill(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, reliefColors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
