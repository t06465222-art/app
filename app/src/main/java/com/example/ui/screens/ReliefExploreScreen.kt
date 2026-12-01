package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Campaign
import com.example.model.CampaignCauseFilter
import com.example.model.CampaignSortOption
import com.example.model.UrgencyLevel
import com.example.model.WorldwideCollectionSummary
import com.example.ui.MainUiState
import com.example.ui.components.CampaignCard
import com.example.ui.components.CurrencyBadgeSelector
import com.example.ui.components.TopDonorsSpotlightCard
import com.example.ui.components.causeFilterIcon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReliefColors

@Composable
fun ReliefExploreScreen(
    uiState: MainUiState,
    onSelectCauseFilter: (CampaignCauseFilter) -> Unit,
    onSelectUrgencyFilter: (UrgencyLevel?) -> Unit,
    onSelectSortOption: (CampaignSortOption) -> Unit,
    onResetFilters: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenCurrencyPicker: () -> Unit,
    onOpenCampaignDetail: (String) -> Unit,
    onDonateToCampaign: (Campaign) -> Unit,
    onOneClickTransfer: (Campaign, Double) -> Unit,
    onTopUpWallet: (Double) -> Unit,
    onOpenAdminQr: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenTopDonorsBoard: () -> Unit,
    onCelebrateGoal: (Campaign) -> Unit,
    onQuickDonate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    val currency = uiState.preferences.preferredCurrency
    val rate = uiState.fxRates.rateFor(currency)
    val totalRaisedUsd = uiState.campaigns.sumOf { it.raisedUsd }
    val totalUnitsDelivered = uiState.campaigns.sumOf { it.unitsDelivered }
    val worldwideSummary = remember(uiState.campaigns) {
        WorldwideCollectionSummary.build(uiState.campaigns)
    }
    val topUrgentCampaign = remember(uiState.campaigns) {
        uiState.campaigns.firstOrNull { it.urgencyLevel == UrgencyLevel.CRITICAL }
            ?: uiState.campaigns.firstOrNull()
    }
    var showAdvancedFilters by remember { mutableStateOf(false) }
    val hasActiveFilters = uiState.searchQuery.isNotBlank() ||
        uiState.selectedCauseFilter != CampaignCauseFilter.ALL ||
        uiState.selectedUrgencyFilter != null ||
        uiState.selectedSortOption != CampaignSortOption.PRIORITY
    val hasSecondaryFilterActive = uiState.selectedUrgencyFilter != null ||
        uiState.selectedSortOption != CampaignSortOption.PRIORITY

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWideLayout = maxWidth >= 680.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Editorial Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quiet Relief",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Worldwide direct Pakistan aid, tracked to the unit.",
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

            // Solid Opaque Worldwide Collection Hero Banner Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = reliefColors.heroSurface
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = reliefColors.heroSubtext,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "WORLDWIDE POOL · ${worldwideSummary.activeCountriesCount} COUNTRIES · ${uiState.fxRates.dateLabel.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = reliefColors.heroSubtext
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currency.formatFromUsd(totalRaisedUsd, rate),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = reliefColors.onHeroSurface
                                )
                                Text(
                                    text = "${worldwideSummary.totalInternationalDonors} global donors · $totalUnitsDelivered Pakistan relief units dispatched",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = reliefColors.heroSubtext
                                )
                            }
                        }

                        if (topUrgentCampaign != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "1-Click Direct Wallet Fund · ${topUrgentCampaign.region} (${currency.code})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = reliefColors.heroSubtext
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(10.0, 25.0, 50.0).forEach { quickUsd ->
                                        val quickFormatted = currency.formatFromUsd(quickUsd, rate, showDecimals = false)
                                        Button(
                                            onClick = { onOneClickTransfer(topUrgentCampaign, quickUsd) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .semantics {
                                                    contentDescription = "One-click direct wallet donation of $quickFormatted ${currency.code} to ${topUrgentCampaign.title}"
                                                }
                                                .testTag("hero_one_click_fund_${quickUsd.toInt()}"),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Bolt,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = quickFormatted,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = JetBrainsMonoFontFamily
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = onQuickDonate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Open custom direct donation transfer form in ${currency.displayName}"
                                }
                                .testTag("hero_quick_donate_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = reliefColors.urgentAccent
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Custom Direct Transfer in ${currency.code}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Opaque In-App Relief Wallet Quick Bar
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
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
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "IN-APP RELIEF WALLET",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = currency.formatFromUsd(uiState.walletBalances.userWalletUsd, rate, showDecimals = true),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = onOpenQrScanner,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = "Scan an Admin Wallet QR code using camera or photo"
                                        }
                                        .testTag("explore_scan_qr_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.QrCodeScanner,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Scan QR",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                                Surface(
                                    onClick = onOpenAdminQr,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = "Open Admin Wallet QR code screen for direct scan and transfer"
                                        }
                                        .testTag("explore_open_admin_qr_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.QrCode2,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.qr_open_cta),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Admin Pool awaiting sweep: ${currency.formatFromUsd(uiState.walletBalances.adminPoolUsd, rate, showDecimals = true)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = reliefColors.verifiedAccent,
                                modifier = Modifier.weight(1f)
                            )
                            if (!uiState.isOnline || uiState.pendingSyncCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = reliefColors.urgentContainer
                                ) {
                                    Text(
                                        text = if (!uiState.isOnline) {
                                            "Offline · ${uiState.pendingSyncCount} queued"
                                        } else {
                                            "Syncing ${uiState.pendingSyncCount}..."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = reliefColors.onUrgentContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(25.0, 50.0, 100.0).forEach { addUsd ->
                                val topUpFormatted = currency.formatFromUsd(addUsd, rate, showDecimals = false)
                                OutlinedButton(
                                    onClick = { onTopUpWallet(addUsd) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            contentDescription = "Top up In-App Relief Wallet by $topUpFormatted ${currency.code}"
                                        }
                                        .testTag("explore_topup_${addUsd.toInt()}"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, reliefColors.cardBorder),
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = topUpFormatted,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Worldwide International Donor Corridors Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Worldwide Fund Collection",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Auto ${currency.code} · ${uiState.preferences.detectedLocaleCountry}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(worldwideSummary.corridors, key = { it.id }) { corridor ->
                            Surface(
                                modifier = Modifier
                                    .width(176.dp)
                                    .testTag("corridor_card_${corridor.id}"),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, reliefColors.cardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = corridor.currencyCodes,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${corridor.sharePercent}%",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = corridor.regionName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = currency.formatFromUsd(corridor.amountUsd, rate),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${corridor.donorsCount} global donors",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = reliefColors.verifiedAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search Bar + Filter Panel Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val searchInputA11yLabel = stringResource(R.string.a11y_search_campaigns_input)
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .weight(1f)
                            .semantics {
                                contentDescription = searchInputA11yLabel
                            }
                            .testTag("campaign_search_input"),
                        placeholder = {
                            Text("Search education, medical, relief, region...")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .semantics {
                                            contentDescription = "Clear campaign search query"
                                        }
                                        .testTag("clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = stringResource(R.string.cd_clear_search)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = reliefColors.cardBorder
                        )
                    )

                    Surface(
                        onClick = { showAdvancedFilters = !showAdvancedFilters },
                        modifier = Modifier
                            .size(56.dp)
                            .semantics {
                                role = Role.Button
                                contentDescription = "Toggle urgency and sort filters"
                                stateDescription = if (showAdvancedFilters) "Expanded" else "Collapsed"
                            }
                            .testTag("toggle_advanced_filters_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (showAdvancedFilters || hasSecondaryFilterActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (showAdvancedFilters || hasSecondaryFilterActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                reliefColors.cardBorder
                            }
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = if (showAdvancedFilters || hasSecondaryFilterActive) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }

            // Cause Category Filter Chips (All Causes, Education, Medical, Relief, + specific sectors)
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CampaignCauseFilter.entries) { filter ->
                        val selected = filter == uiState.selectedCauseFilter
                        val count = uiState.causeCounts[filter] ?: 0
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCauseFilter(filter) },
                            label = {
                                Text(
                                    text = if (count > 0) "${filter.label} ($count)" else filter.label
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = causeFilterIcon(filter),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Filter by ${filter.label}, $count campaigns"
                                    stateDescription = if (selected) "Selected" else "Not selected"
                                }
                                .testTag("category_chip_${filter.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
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

            // Expandable Urgency & Sort Filter Panel (100% Opaque)
            item {
                AnimatedVisibility(visible = showAdvancedFilters) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, reliefColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Filter by Urgency",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    val allUrgencySelected = uiState.selectedUrgencyFilter == null
                                    FilterChip(
                                        selected = allUrgencySelected,
                                        onClick = { onSelectUrgencyFilter(null) },
                                        label = { Text("All Urgency") },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .semantics {
                                                contentDescription = "Filter by all urgency levels"
                                                stateDescription = if (allUrgencySelected) "Selected" else "Not selected"
                                            }
                                            .testTag("urgency_chip_all"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = allUrgencySelected,
                                            borderColor = reliefColors.cardBorder,
                                            selectedBorderColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                                items(UrgencyLevel.entries) { level ->
                                    val selected = level == uiState.selectedUrgencyFilter
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectUrgencyFilter(level) },
                                        label = { Text(level.label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .semantics {
                                                contentDescription = "Filter by ${level.label} urgency"
                                                stateDescription = if (selected) "Selected" else "Not selected"
                                            }
                                            .testTag("urgency_chip_${level.name.lowercase()}"),
                                        shape = RoundedCornerShape(10.dp),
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

                            HorizontalDivider(color = reliefColors.cardBorder)

                            Text(
                                text = "Sort Active Campaigns",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CampaignSortOption.entries) { option ->
                                    val selected = option == uiState.selectedSortOption
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectSortOption(option) },
                                        label = { Text(option.label) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .semantics {
                                                contentDescription = "Sort campaigns by ${option.label}"
                                                stateDescription = if (selected) "Selected" else "Not selected"
                                            }
                                            .testTag("sort_chip_${option.name.lowercase()}"),
                                        shape = RoundedCornerShape(10.dp),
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
                }
            }

            // Results Summary & Quick Reset Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasActiveFilters) {
                            "Showing ${uiState.filteredCampaigns.size} of ${uiState.campaigns.size} active campaigns"
                        } else {
                            "Active Fundraising Campaigns (${uiState.filteredCampaigns.size})"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (hasActiveFilters) {
                        TextButton(
                            onClick = onResetFilters,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Reset campaign search and category filters"
                                }
                                .testTag("reset_campaign_filters_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset")
                        }
                    }
                }
            }

            if (uiState.filteredCampaigns.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, reliefColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                modifier = Modifier.size(32.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "No matching fundraising campaigns",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try searching education, medical, or relief, or reset your active filters.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onResetFilters,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        contentDescription = "Reset all campaign search and category filters"
                                    }
                                    .testTag("empty_reset_filters_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset All Filters")
                            }
                        }
                    }
                }
            } else if (isWideLayout) {
                val rows = uiState.filteredCampaigns.chunked(2)
                items(rows, key = { row -> row.joinToString { it.id } }) { rowCampaigns ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        rowCampaigns.forEach { campaign ->
                            Box(modifier = Modifier.weight(1f)) {
                                CampaignCard(
                                    campaign = campaign,
                                    displayCurrency = currency,
                                    rateFromUsd = rate,
                                    onOpenDetail = { onOpenCampaignDetail(campaign.id) },
                                    onDonateClick = { onDonateToCampaign(campaign) },
                                    onOneClickTransfer = { onOneClickTransfer(campaign, campaign.unitCostUsd) },
                                    onCelebrateGoal = { onCelebrateGoal(campaign) }
                                )
                            }
                        }
                        if (rowCampaigns.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(uiState.filteredCampaigns, key = { it.id }) { campaign ->
                    CampaignCard(
                        campaign = campaign,
                        displayCurrency = currency,
                        rateFromUsd = rate,
                        onOpenDetail = { onOpenCampaignDetail(campaign.id) },
                        onDonateClick = { onDonateToCampaign(campaign) },
                        onOneClickTransfer = { onOneClickTransfer(campaign, campaign.unitCostUsd) },
                        onCelebrateGoal = { onCelebrateGoal(campaign) }
                    )
                }
            }

            item {
                TopDonorsSpotlightCard(
                    personalStats = uiState.personalImpactStats,
                    preferences = uiState.preferences,
                    displayCurrency = currency,
                    rateFromUsd = rate,
                    onOpenFullLeaderboard = onOpenTopDonorsBoard,
                    onParticipateClick = onQuickDonate
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
