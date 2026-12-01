package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Campaign
import com.example.model.CampaignCategory
import com.example.model.CampaignCauseFilter
import com.example.model.DonorPreferences
import com.example.model.FxRatesState
import com.example.model.SupportedCurrency
import com.example.model.UrgencyLevel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReliefColors

@DrawableRes
fun campaignImageRes(imageKey: String): Int {
    return when (imageKey) {
        "pk_widow_ration", "shelter" -> R.drawable.img_pk_widow_ration
        "pk_girls_support" -> R.drawable.img_pk_girls_support
        "pk_school_fees", "education" -> R.drawable.img_pk_school_fees
        "pk_medical_aid", "medical" -> R.drawable.img_pk_medical_aid
        "pk_water_relief", "water" -> R.drawable.img_pk_water_relief
        else -> R.drawable.img_pk_widow_ration
    }
}

fun categoryIcon(category: CampaignCategory): ImageVector {
    return when (category) {
        CampaignCategory.ALL -> Icons.Filled.Favorite
        CampaignCategory.WIDOW_RATION -> Icons.Filled.VolunteerActivism
        CampaignCategory.GIRLS_SUPPORT -> Icons.Filled.Diversity3
        CampaignCategory.SCHOOL_FEES -> Icons.Filled.School
        CampaignCategory.MEDICAL -> Icons.Filled.LocalHospital
        CampaignCategory.WATER -> Icons.Filled.WaterDrop
    }
}

fun causeFilterIcon(filter: CampaignCauseFilter): ImageVector {
    return when (filter) {
        CampaignCauseFilter.ALL -> Icons.Filled.Favorite
        CampaignCauseFilter.EDUCATION -> Icons.Filled.School
        CampaignCauseFilter.MEDICAL -> Icons.Filled.LocalHospital
        CampaignCauseFilter.RELIEF -> Icons.Filled.VolunteerActivism
        CampaignCauseFilter.WIDOW_RATION -> Icons.Filled.VolunteerActivism
        CampaignCauseFilter.GIRLS_SUPPORT -> Icons.Filled.Diversity3
        CampaignCauseFilter.SCHOOL_FEES -> Icons.Filled.School
        CampaignCauseFilter.WATER -> Icons.Filled.WaterDrop
    }
}

@Composable
fun CurrencyBadgeSelector(
    currency: SupportedCurrency,
    fxRates: FxRatesState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    Surface(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics {
                role = Role.Button
                contentDescription = "Change display currency, currently ${currency.displayName} (${currency.code})"
            }
            .testTag("currency_selector_button"),
        shape = RoundedCornerShape(100.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, reliefColors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (fxRates.isLiveFromNetwork) reliefColors.verifiedAccent
                        else reliefColors.urgentAccent
                    )
            )
            Text(
                text = "${currency.code} ${currency.symbol.trim()}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CampaignCard(
    campaign: Campaign,
    displayCurrency: SupportedCurrency,
    rateFromUsd: Double,
    onOpenDetail: () -> Unit,
    onDonateClick: () -> Unit,
    onOneClickTransfer: (() -> Unit)? = null,
    onCelebrateGoal: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(
                onClickLabel = "Open campaign dossier for ${campaign.title}",
                onClick = onOpenDetail
            )
            .testTag("campaign_card_${campaign.id}"),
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
                    .height(176.dp),
                contentScale = ContentScale.Crop
            )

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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (campaign.urgencyLevel == UrgencyLevel.CRITICAL) {
                                reliefColors.urgentContainer
                            } else {
                                reliefColors.verifiedContainer
                            }
                        ) {
                            Text(
                                text = campaign.urgencyLevel.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (campaign.urgencyLevel == UrgencyLevel.CRITICAL) {
                                    reliefColors.onUrgentContainer
                                } else {
                                    reliefColors.onVerifiedContainer
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIcon(campaign.category),
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = campaign.category.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = stringResource(R.string.cd_verified_badge),
                        tint = reliefColors.verifiedAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = campaign.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = campaign.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${displayCurrency.formatFromUsd(campaign.unitCostUsd, rateFromUsd, showDecimals = true)} = 1 ${campaign.unitLabel}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${campaign.unitsDelivered} delivered",
                            style = MaterialTheme.typography.labelSmall,
                            color = reliefColors.verifiedAccent
                        )
                    }
                }

                MilestoneProgressTracker(
                    campaign = campaign,
                    displayCurrency = displayCurrency,
                    rateFromUsd = rateFromUsd,
                    showMilestoneList = false
                )

                if (campaign.isGoalReached && onCelebrateGoal != null) {
                    GoalReachedCelebrationBanner(
                        onCelebrateClick = onCelebrateGoal,
                        modifier = Modifier.testTag("campaign_goal_banner_${campaign.id}")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onOpenDetail,
                        modifier = Modifier
                            .weight(0.85f)
                            .heightIn(min = 48.dp)
                            .semantics {
                                contentDescription = "View field dossier for ${campaign.title}"
                            }
                            .testTag("view_dossier_${campaign.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, reliefColors.cardBorder)
                    ) {
                        Text(
                            text = "Dossier",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (onOneClickTransfer != null) {
                        val oneClickAmountText = displayCurrency.formatFromUsd(campaign.unitCostUsd, rateFromUsd, showDecimals = false)
                        Button(
                            onClick = onOneClickTransfer,
                            modifier = Modifier
                                .weight(1.45f)
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "One-click wallet donation of $oneClickAmountText ${displayCurrency.code} for 1 ${campaign.unitLabel} in ${campaign.title}"
                                }
                                .testTag("one_click_transfer_${campaign.id}"),
                            shape = RoundedCornerShape(12.dp),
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
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "1-Click $oneClickAmountText",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedIconButton(
                            onClick = onDonateClick,
                            modifier = Modifier
                                .size(48.dp)
                                .semantics {
                                    contentDescription = "Open custom donation options for ${campaign.title}"
                                }
                                .testTag("donate_campaign_${campaign.id}"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, reliefColors.cardBorder)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        Button(
                            onClick = onDonateClick,
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Donate to ${campaign.title}"
                                }
                                .testTag("donate_campaign_${campaign.id}"),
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
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPickerBottomSheet(
    preferences: DonorPreferences,
    fxRates: FxRatesState,
    onSelectCurrency: (SupportedCurrency) -> Unit,
    onResetToLocale: () -> Unit,
    onRefreshFx: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val reliefColors = LocalReliefColors.current
    val selectedCurrency = preferences.preferredCurrency

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Local & Settlement Currency",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${fxRates.dateLabel} · Base 1.00 USD",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefreshFx,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .semantics {
                            contentDescription = "Refresh live multi-currency exchange rates"
                        }
                        .testTag("refresh_fx_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Sync live exchange rates",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, reliefColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (preferences.isAutoDetectedCurrency) {
                                "Auto-detected from ${preferences.detectedLocaleCountry}"
                            } else {
                                "Locale detected: ${preferences.detectedLocaleCountry}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (!preferences.isAutoDetectedCurrency) {
                        TextButton(
                            onClick = onResetToLocale,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Auto-detect local currency from ${preferences.detectedLocaleCountry}"
                                }
                                .testTag("auto_detect_currency_button")
                        ) {
                            Text("Auto-Detect")
                        }
                    }
                }
            }

            HorizontalDivider(color = reliefColors.cardBorder)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SupportedCurrency.entries) { currency ->
                    val isSelected = currency == selectedCurrency
                    val rate = fxRates.rateFor(currency)
                    Surface(
                        onClick = { onSelectCurrency(currency) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                role = Role.Button
                                contentDescription = "Select ${currency.displayName} (${currency.code}), 1 USD equals ${"%.4f".format(rate)} ${currency.code}"
                                stateDescription = if (isSelected) "Selected" else "Not selected"
                            }
                            .testTag("currency_option_${currency.code}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else reliefColors.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CurrencyExchange,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "${currency.code} · ${currency.displayName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "1 USD = ${"%.4f".format(rate)} ${currency.code}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected currency",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
