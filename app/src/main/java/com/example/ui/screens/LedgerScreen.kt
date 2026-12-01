package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AdminPayoutRecord
import com.example.model.AnnualGivingAggregator
import com.example.model.DonationFrequency
import com.example.model.DonationHistoryFilter
import com.example.model.DonationRecord
import com.example.model.MonthlyContributionSummary
import com.example.model.PakistaniPayoutChannel
import com.example.model.PayoutRailType
import com.example.model.ReminderCadence
import com.example.model.SupportedCurrency
import com.example.model.SyncStatus
import com.example.model.ThemePreference
import com.example.ui.MainUiState
import com.example.ui.components.CurrencyBadgeSelector
import com.example.ui.components.GentleReminderBanner
import com.example.ui.components.NotificationSettingsCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReliefColors
import com.example.util.NotificationTopic
import com.example.util.PaymentSecurity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LedgerScreen(
    uiState: MainUiState,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onToggleMasterNotifications: (Boolean) -> Unit,
    onToggleRecurringReminders: (Boolean) -> Unit,
    onToggleSupportedUpdates: (Boolean) -> Unit,
    onToggleWorldDispatches: (Boolean) -> Unit,
    onSelectReminderCadence: (ReminderCadence) -> Unit,
    onSelectMonthlyGoalUsd: (Double) -> Unit,
    onSendPreviewNotification: (NotificationTopic) -> Unit,
    onOpenReminderRoute: (String) -> Unit,
    onDismissInAppReminder: () -> Unit,
    onOpenCurrencyPicker: () -> Unit,
    onRefreshFx: () -> Unit,
    onSelectDonationFilter: (DonationHistoryFilter) -> Unit,
    onToggleQuietDefault: (Boolean) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onUpdateAdminDestinations: (String, String, String, String, PakistaniPayoutChannel) -> Unit,
    onTopUpWallet: (Double) -> Unit,
    onTransferAdminPoolToOwnAccount: (Double?) -> Unit,
    onOpenAdminQr: () -> Unit,
    onOpenReceipt: (DonationRecord) -> Unit,
    onDownloadReceiptPdf: (DonationRecord) -> Unit,
    onExportAnnualSummaryPdf: (Int) -> Unit,
    onToggleRecurringPause: (DonationRecord) -> Unit,
    onCancelRecurring: (DonationRecord) -> Unit,
    onStartDonation: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    val currency = uiState.preferences.preferredCurrency
    val rate = uiState.fxRates.rateFor(currency)
    val pkrRate = uiState.fxRates.rateFor(SupportedCurrency.PKR)
    val personalStats = uiState.personalImpactStats
    val recurringPledges = uiState.donations.filter { it.frequency == DonationFrequency.MONTHLY }
    var showArchitectureNotes by remember { mutableStateOf(false) }
    var showAdminConfig by remember { mutableStateOf(false) }

    var selectedPayoutChannel by remember(uiState.preferences.adminPayoutChannel) {
        mutableStateOf(uiState.preferences.adminPayoutChannel)
    }
    var walletInput by remember(uiState.preferences.adminWalletId) {
        mutableStateOf(uiState.preferences.adminWalletId)
    }
    var accountTitleInput by remember(uiState.preferences.adminAccountTitle) {
        mutableStateOf(uiState.preferences.adminAccountTitle)
    }
    var bankNameInput by remember(uiState.preferences.adminBankName) {
        mutableStateOf(uiState.preferences.adminBankName)
    }
    var accountNumberInput by remember(uiState.preferences.adminAccountNumber) {
        mutableStateOf(uiState.preferences.adminAccountNumber)
    }
    var customWithdrawAmountInput by remember { mutableStateOf("") }
    val availableYears = remember(uiState.donations) {
        AnnualGivingAggregator.availableYears(uiState.donations)
    }
    var selectedAnnualYear by remember(availableYears) {
        mutableIntStateOf(availableYears.first())
    }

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
                            text = "Donor Ledger",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Direct admin transfers, history & impact",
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

            val inAppReminder = uiState.latestInAppReminder
            if (inAppReminder != null) {
                item {
                    GentleReminderBanner(
                        payload = inAppReminder,
                        onOpenDestination = onOpenReminderRoute,
                        onDismiss = onDismissInAppReminder
                    )
                }
            }

            // Google Account & Cloud Sync Queue Status Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ledger_cloud_account_card"),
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (!uiState.isOnline) Icons.Filled.CloudOff else Icons.Filled.CloudDone,
                                    contentDescription = null,
                                    tint = if (!uiState.isOnline) reliefColors.urgentAccent else reliefColors.verifiedAccent
                                )
                                Column {
                                    Text(
                                        text = uiState.currentUserDisplayName.ifBlank { "Google Account Connected" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = uiState.currentUserEmail.ifBlank {
                                            if (uiState.isOnline) "Cloud ledger active" else "Offline cache active"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (!uiState.isOnline || uiState.pendingSyncCount > 0) {
                                    reliefColors.urgentContainer
                                } else {
                                    reliefColors.verifiedContainer
                                }
                            ) {
                                Text(
                                    text = when {
                                        !uiState.isOnline -> "Offline · ${uiState.pendingSyncCount} queued"
                                        uiState.pendingSyncCount > 0 -> "${uiState.pendingSyncCount} pending"
                                        else -> "Cloud Synced"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!uiState.isOnline || uiState.pendingSyncCount > 0) {
                                        reliefColors.onUrgentContainer
                                    } else {
                                        reliefColors.onVerifiedContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSyncNow,
                                enabled = uiState.isOnline && !uiState.isSyncingNow,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        contentDescription = "Synchronize queued transfers and impact metrics with cloud"
                                    }
                                    .testTag("ledger_sync_now_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, reliefColors.cardBorder)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudSync,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (uiState.isSyncingNow) "Syncing..." else "Sync Now")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        contentDescription = "Sign out of Google account"
                                    }
                                    .testTag("ledger_sign_out_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, reliefColors.cardBorder)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sign Out", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Personal Contributions & Impact Over Time Summary Card (Room-backed)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = reliefColors.heroSurface
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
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
                                    imageVector = Icons.Filled.Storage,
                                    contentDescription = null,
                                    tint = reliefColors.heroSubtext,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "PERSONAL ROOM LEDGER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = reliefColors.heroSubtext
                                )
                            }
                            Text(
                                text = "${personalStats.totalGiftsCount} saved ${if (personalStats.totalGiftsCount == 1) "transfer" else "transfers"}",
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
                                    text = currency.formatFromUsd(personalStats.totalSettledUsd, rate, showDecimals = true),
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = reliefColors.onHeroSurface
                                )
                                Text(
                                    text = "Net to Admin: ${SupportedCurrency.USD.formatNative(personalStats.totalSettledUsd)} USD",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = reliefColors.heroSubtext
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "${personalStats.totalUnitsFunded} units",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "~${personalStats.mealsEquivalent} meals eq.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // In-App Relief Wallet Card (User Balance + Quick Top-Ups)
            item {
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
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Your In-App Relief Wallet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Used for 1-click transfers into Admin Charity Wallet",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = currency.formatFromUsd(uiState.walletBalances.userWalletUsd, rate, showDecimals = true),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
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
                                            contentDescription = "Add $topUpFormatted ${currency.code} to your In-App Relief Wallet"
                                        }
                                        .testTag("ledger_topup_${addUsd.toInt()}"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, reliefColors.cardBorder),
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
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

            // Admin Charity Wallet Pool & Pakistani Mobile Wallet / Bank Real-Time Official Withdrawal
            item {
                val adminPoolUsd = uiState.walletBalances.adminPoolUsd
                val canSweepToOwnAccount = adminPoolUsd > 0.005
                val activeChannel = uiState.preferences.adminPayoutChannel
                val customAmountLocal = customWithdrawAmountInput.toDoubleOrNull()?.takeIf { it > 0.0 }
                val customAmountUsd = if (customAmountLocal != null && rate > 0.0) {
                    (customAmountLocal / rate)
                } else {
                    null
                }
                val effectiveWithdrawUsd = customAmountUsd ?: adminPoolUsd
                val effectiveWithdrawPkr = effectiveWithdrawUsd * pkrRate
                val isWithdrawAmountValid = customAmountUsd == null || (customAmountUsd > 0.0 && customAmountUsd <= adminPoolUsd + 0.005)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalance,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Column {
                                    Text(
                                        text = "PAKISTAN OFFICIAL REAL-TIME ADMIN POOL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = activeChannel.settlementRailName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Text(
                                    text = if (canSweepToOwnAccount) activeChannel.shortLabel else "Settled",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (canSweepToOwnAccount) MaterialTheme.colorScheme.primary else reliefColors.verifiedAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = currency.formatFromUsd(adminPoolUsd, rate, showDecimals = true),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${SupportedCurrency.PKR.formatFromUsd(adminPoolUsd, pkrRate, showDecimals = false)} PKR (${SupportedCurrency.USD.formatNative(adminPoolUsd)} USD) · Wallet ${uiState.preferences.adminWalletId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "OFFICIAL PAYOUT RAIL: ${activeChannel.railType.label.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${uiState.preferences.adminAccountTitle} · ${uiState.preferences.adminBankName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = uiState.preferences.adminAccountNumber,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (canSweepToOwnAccount) {
                            val pkWithdrawA11y = stringResource(
                                R.string.a11y_pk_withdraw_amount_input,
                                currency.displayName,
                                currency.code
                            )
                            OutlinedTextField(
                                value = customWithdrawAmountInput,
                                onValueChange = { raw ->
                                    customWithdrawAmountInput = raw.filter { it.isDigit() || it == '.' }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics {
                                        contentDescription = pkWithdrawA11y
                                        if (!isWithdrawAmountValid) {
                                            error("Amount exceeds available Admin Pool balance")
                                        }
                                    }
                                    .testTag("pk_withdraw_amount_input"),
                                label = { Text("Withdraw Amount (${currency.code}, blank = full pool)") },
                                placeholder = { Text(currency.formatFromUsd(adminPoolUsd, rate, showDecimals = false)) },
                                isError = !isWithdrawAmountValid,
                                supportingText = {
                                    Text(
                                        text = if (!isWithdrawAmountValid) {
                                            "Exceeds available Admin Pool balance."
                                        } else {
                                            "Real-time Raast / IBFT settlement: ${SupportedCurrency.PKR.formatNative(effectiveWithdrawPkr, showDecimals = false)} PKR"
                                        }
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        val formattedWithdraw = currency.formatFromUsd(effectiveWithdrawUsd, rate, showDecimals = true)
                        Button(
                            onClick = {
                                onTransferAdminPoolToOwnAccount(customAmountUsd)
                                customWithdrawAmountInput = ""
                            },
                            enabled = canSweepToOwnAccount && isWithdrawAmountValid,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .semantics {
                                    contentDescription = if (canSweepToOwnAccount) {
                                        "Official real-time Raast or IBFT withdrawal of $formattedWithdraw ${currency.code} to ${uiState.preferences.adminBankName}"
                                    } else {
                                        "All admin charity wallet funds are already settled"
                                    }
                                }
                                .testTag("admin_transfer_to_own_account_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (canSweepToOwnAccount) {
                                    "Official ${activeChannel.shortLabel} Withdraw ($formattedWithdraw)"
                                } else {
                                    "All Admin Pool Funds Settled"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenAdminQr,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Show scannable Admin Wallet QR code for direct donations"
                                }
                                .testTag("ledger_open_admin_qr_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Show Admin Wallet QR Code",
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (uiState.adminPayouts.isNotEmpty()) {
                item {
                    Text(
                        text = "Admin Own Account Payouts (${uiState.adminPayouts.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(uiState.adminPayouts, key = { "pay_${it.id}" }) { payout ->
                    AdminPayoutRow(payout = payout)
                }
            }

            // Contributions Over Time Chart (Room SQL grouped by month)
            item {
                ContributionsOverTimeCard(
                    monthlyHistory = personalStats.monthlyHistory,
                    currency = currency,
                    rateFromUsd = rate
                )
            }

            // Full Annual Tax & Giving Summary PDF Export Card
            item {
                val annualSummary = remember(selectedAnnualYear, uiState.donations, uiState.campaigns, currency, rate) {
                    AnnualGivingAggregator.buildForYear(
                        year = selectedAnnualYear,
                        donations = uiState.donations,
                        campaigns = uiState.campaigns,
                        displayCurrency = currency,
                        rateFromUsd = rate
                    )
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("annual_pdf_export_card"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Annual Tax & Giving Summary (PDF)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Full A4 itemized statement with category breakdowns & SHA-256 digests",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(availableYears) { yr ->
                                val selected = yr == selectedAnnualYear
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedAnnualYear = yr },
                                    label = { Text(yr.toString()) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            contentDescription = "Select tax year $yr"
                                            stateDescription = if (selected) "Selected" else "Not selected"
                                        }
                                        .testTag("annual_year_chip_$yr"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        Text(
                            text = "${annualSummary.year}: ${annualSummary.totalGifts} gifts · ${currency.formatNative(annualSummary.totalDisplayCurrency, showDecimals = true)} ${currency.code} · ${annualSummary.totalUnitsFunded} units funded",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )

                        Button(
                            onClick = { onExportAnnualSummaryPdf(selectedAnnualYear) },
                            enabled = !uiState.isGeneratingAnnualPdf,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Export $selectedAnnualYear annual tax and giving summary PDF"
                                }
                                .testTag("export_annual_summary_pdf_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (uiState.isGeneratingAnnualPdf) "Generating Annual Statement..."
                                else stringResource(R.string.export_annual_pdf_cta)
                            )
                        }
                    }
                }
            }

            // Active Monthly Sustainers
            if (recurringPledges.isNotEmpty()) {
                item {
                    Text(
                        text = "Monthly Direct Transfers (${recurringPledges.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(recurringPledges, key = { "rec_${it.id}" }) { pledge ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pledge.campaignTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${pledge.originalCurrency.formatNative(pledge.originalAmount)} ${pledge.originalCurrency.code} / month",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (pledge.isPaused) reliefColors.urgentContainer else reliefColors.verifiedContainer
                                ) {
                                    Text(
                                        text = if (pledge.isPaused) "Paused" else "Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pledge.isPaused) reliefColors.onUrgentContainer else reliefColors.onVerifiedContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onToggleRecurringPause(pledge) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            contentDescription = "${if (pledge.isPaused) "Resume" else "Pause"} monthly recurring donation for ${pledge.campaignTitle}"
                                        }
                                        .testTag("toggle_pause_${pledge.id}"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                                ) {
                                    Icon(
                                        imageVector = if (pledge.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (pledge.isPaused) "Resume" else "Pause")
                                }
                                OutlinedButton(
                                    onClick = { onCancelRecurring(pledge) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            contentDescription = "End monthly recurring donation pledge for ${pledge.campaignTitle}"
                                        }
                                        .testTag("cancel_recurring_${pledge.id}"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Cancel,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("End Pledge", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            // Donation History & Multi-Currency Receipts
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Personal Transfer History (${uiState.filteredDonations.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        val latestDonation = uiState.donations.firstOrNull()
                        if (latestDonation != null) {
                            OutlinedButton(
                                onClick = { onDownloadReceiptPdf(latestDonation) },
                                enabled = !uiState.isGeneratingReceiptPdf,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        contentDescription = "Download PDF receipt for your most recent donation to ${latestDonation.campaignTitle}"
                                    }
                                    .testTag("ledger_download_recent_receipt_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.download_recent_receipt_cta),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DonationHistoryFilter.entries) { filter ->
                            val selected = filter == uiState.selectedDonationFilter
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectDonationFilter(filter) },
                                label = { Text(filter.label) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        contentDescription = "Filter transfer history by ${filter.label}"
                                        stateDescription = if (selected) "Selected" else "Not selected"
                                    }
                                    .testTag("donation_filter_${filter.name.lowercase()}"),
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

            if (uiState.filteredDonations.isEmpty()) {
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
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(34.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (uiState.donations.isEmpty()) {
                                    "No direct transfers recorded yet"
                                } else {
                                    "No ${uiState.selectedDonationFilter.label.lowercase()} recorded"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Direct transfers to the Admin Wallet or Admin Bank Account are saved locally in Room so you can track cumulative contributions and impact over time.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onStartDonation,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        contentDescription = "Open direct donation transfer sheet"
                                    }
                                    .testTag("ledger_first_gift_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Make a Direct Transfer")
                            }
                        }
                    }
                }
            } else {
                items(uiState.filteredDonations, key = { it.id }) { record ->
                    DonationReceiptRow(
                        record = record,
                        onClick = { onOpenReceipt(record) },
                        onDownloadPdf = { onDownloadReceiptPdf(record) }
                    )
                }
            }

            // Admin Wallet & Account Destinations Configuration
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    onClickLabel = "Toggle Admin Wallet and Account destinations editor",
                                    onClick = { showAdminConfig = !showAdminConfig }
                                )
                                .semantics {
                                    stateDescription = if (showAdminConfig) "Expanded" else "Collapsed"
                                }
                                .padding(vertical = 4.dp)
                                .testTag("admin_destinations_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Admin Wallet & Account Destinations",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Wallet: ${uiState.preferences.adminWalletId} · Acct: ${uiState.preferences.adminAccountNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showAdminConfig) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null
                            )
                        }

                        AnimatedVisibility(visible = showAdminConfig) {
                            val isMobileWallet = selectedPayoutChannel.railType == PayoutRailType.MOBILE_WALLET
                            val isPkBank = selectedPayoutChannel.railType == PayoutRailType.PAKISTAN_BANK
                            val isDestinationValid = PaymentSecurity.isValidPakistaniPayoutDestination(
                                isMobileWallet = isMobileWallet,
                                isPakistanBank = isPkBank,
                                input = accountNumberInput
                            )
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HorizontalDivider(color = reliefColors.cardBorder)
                                Text(
                                    text = "Pakistani Mobile Wallet & Bank Raast Channel",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(PakistaniPayoutChannel.entries) { channel ->
                                        val selected = channel == selectedPayoutChannel
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                selectedPayoutChannel = channel
                                                bankNameInput = channel.institutionName
                                                accountNumberInput = channel.sampleAccountNumber
                                            },
                                            label = { Text(channel.shortLabel) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .semantics {
                                                    contentDescription = "Select ${channel.institutionName} (${channel.settlementRailName})"
                                                    stateDescription = if (selected) "Selected" else "Not selected"
                                                }
                                                .testTag("pk_channel_chip_${channel.name.lowercase()}"),
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        )
                                    }
                                }

                                val adminWalletA11y = stringResource(R.string.a11y_admin_wallet_input)
                                OutlinedTextField(
                                    value = walletInput,
                                    onValueChange = { walletInput = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics { contentDescription = adminWalletA11y }
                                        .testTag("admin_wallet_id_input"),
                                    label = { Text("Admin Wallet ID") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                val adminTitleA11y = stringResource(R.string.a11y_admin_account_title_input)
                                OutlinedTextField(
                                    value = accountTitleInput,
                                    onValueChange = { accountTitleInput = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics { contentDescription = adminTitleA11y }
                                        .testTag("admin_account_title_input"),
                                    label = { Text("Admin Account Title") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                val adminBankA11y = stringResource(R.string.a11y_admin_bank_name_input)
                                OutlinedTextField(
                                    value = bankNameInput,
                                    onValueChange = { bankNameInput = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics { contentDescription = adminBankA11y }
                                        .testTag("admin_bank_name_input"),
                                    label = { Text("Admin Bank / Mobile Wallet Name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                val adminAcctNumberA11y = stringResource(R.string.a11y_admin_account_number_input)
                                OutlinedTextField(
                                    value = accountNumberInput,
                                    onValueChange = { accountNumberInput = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics {
                                            contentDescription = adminAcctNumberA11y
                                            if (!isDestinationValid) {
                                                error("Enter valid 03XX mobile number or 24-character PK IBAN")
                                            }
                                        }
                                        .testTag("admin_account_number_input"),
                                    label = {
                                        Text(
                                            if (isMobileWallet) "Mobile Number (03XX-XXXXXXX) or PK IBAN"
                                            else "PK IBAN (24 chars) or Account Number"
                                        )
                                    },
                                    isError = !isDestinationValid,
                                    supportingText = {
                                        if (!isDestinationValid) {
                                            Text(
                                                if (isMobileWallet) "Format: 03001234567 or PK36..."
                                                else "Format: 24-char PK IBAN or 6-34 char account number"
                                            )
                                        } else {
                                            Text("Rail: ${selectedPayoutChannel.settlementRailName}")
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Button(
                                    onClick = {
                                        onUpdateAdminDestinations(
                                            walletInput,
                                            accountTitleInput,
                                            bankNameInput,
                                            accountNumberInput,
                                            selectedPayoutChannel
                                        )
                                    },
                                    enabled = isDestinationValid && walletInput.isNotBlank() && accountTitleInput.isNotBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            contentDescription = "Save updated Pakistani mobile wallet or bank Raast destinations"
                                        }
                                        .testTag("save_admin_destinations_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Save ${selectedPayoutChannel.shortLabel} Admin Destination")
                                }
                            }
                        }
                    }
                }
            }

            // World & Local Gentle Reminder Settings
            item {
                NotificationSettingsCard(
                    preferences = uiState.preferences,
                    currency = currency,
                    rateFromUsd = rate,
                    hasSystemPermission = hasNotificationPermission,
                    onRequestPermission = onRequestNotificationPermission,
                    onToggleMaster = onToggleMasterNotifications,
                    onToggleRecurring = onToggleRecurringReminders,
                    onToggleSupportedUpdates = onToggleSupportedUpdates,
                    onToggleWorldDispatches = onToggleWorldDispatches,
                    onSelectCadence = onSelectReminderCadence,
                    onSelectMonthlyGoalUsd = onSelectMonthlyGoalUsd,
                    onSendPreviewNotification = onSendPreviewNotification
                )
            }

            // Donor & Quiet Mode Settings
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Donor Privacy & Preferences",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VisibilityOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Quiet Mode (Anonymous Default)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Omit public donor names on field dispatch logs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.preferences.quietAnonymousDefault,
                                onCheckedChange = onToggleQuietDefault,
                                modifier = Modifier
                                    .semantics {
                                        contentDescription = "Quiet Mode anonymous donation default"
                                        stateDescription = if (uiState.preferences.quietAnonymousDefault) "Enabled" else "Disabled"
                                    }
                                    .testTag("quiet_mode_default_switch")
                            )
                        }

                        HorizontalDivider(color = reliefColors.cardBorder)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Appearance",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemePreference.entries.forEach { mode ->
                                    val selected = mode == uiState.preferences.themePreference
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectTheme(mode) },
                                        label = { Text(mode.label) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .semantics {
                                                contentDescription = "Set appearance theme to ${mode.label}"
                                                stateDescription = if (selected) "Selected" else "Not selected"
                                            }
                                            .testTag("theme_chip_${mode.name.lowercase()}"),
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
                        }

                        HorizontalDivider(color = reliefColors.cardBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Multi-Currency Settlement Rates",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${uiState.fxRates.dateLabel} · Region: ${uiState.preferences.detectedLocaleCountry}",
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
                                    .testTag("ledger_refresh_fx_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Sync exchange rates",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SupportedCurrency.entries.filter { it != SupportedCurrency.USD }.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { curr ->
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = curr.code,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "%.3f".format(uiState.fxRates.rateFor(curr)),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Expandable Direct Transfer Architecture Blueprint Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, reliefColors.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    onClickLabel = "Toggle Direct Admin Transfer Architecture details",
                                    onClick = { showArchitectureNotes = !showArchitectureNotes }
                                )
                                .semantics {
                                    stateDescription = if (showArchitectureNotes) "Expanded" else "Collapsed"
                                }
                                .padding(vertical = 4.dp)
                                .testTag("payment_architecture_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Architecture,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Direct Admin Transfer Architecture",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Admin Wallet & Account direct settlement with Room tracking",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showArchitectureNotes) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null
                            )
                        }

                        AnimatedVisibility(visible = showArchitectureNotes) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = reliefColors.cardBorder)
                                ArchitectureBullet(
                                    title = "1. Direct-to-Admin Channels Only",
                                    body = "Transfers route exclusively to the configured Admin Wallet ID or Admin Bank Account without third-party card processors."
                                )
                                ArchitectureBullet(
                                    title = "2. Automatic Locale & FX Transparency",
                                    body = "Detects device currency automatically, fetches live ECB rates, and locks the exact FX conversion rate with 0% FX markup."
                                )
                                ArchitectureBullet(
                                    title = "3. Local Room History & Audit Digest",
                                    body = "Each confirmed transfer records the masked reference, FX rate, units delivered, and SHA-256 verification digest in Room."
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ContributionsOverTimeCard(
    monthlyHistory: List<MonthlyContributionSummary>,
    currency: SupportedCurrency,
    rateFromUsd: Double
) {
    val reliefColors = LocalReliefColors.current
    val barColor = MaterialTheme.colorScheme.primary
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timeline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Contributions & Impact Over Time",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (monthlyHistory.isEmpty()) {
                Text(
                    text = "Your monthly giving timeline and units delivered will plot here automatically as you record direct transfers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxMonthlyUsd = monthlyHistory.maxOfOrNull { it.totalUsd }?.coerceAtLeast(1.0) ?: 1.0
                monthlyHistory.forEach { month ->
                    val fraction = (month.totalUsd / maxMonthlyUsd).toFloat().coerceIn(0.08f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${month.displayLabel} · ${month.giftCount} ${if (month.giftCount == 1) "transfer" else "transfers"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${currency.formatFromUsd(month.totalUsd, rateFromUsd)} (${month.totalUnits} units)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                        ) {
                            val corner = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset.Zero,
                                size = Size(size.width, size.height),
                                cornerRadius = corner
                            )
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset.Zero,
                                size = Size(size.width * fraction, size.height),
                                cornerRadius = corner
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchitectureBullet(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DonationReceiptRow(
    record: DonationRecord,
    onClick: () -> Unit,
    onDownloadPdf: () -> Unit
) {
    val reliefColors = LocalReliefColors.current
    val dateFormat = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.US)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                onClickLabel = "Open verified receipt details for ${record.campaignTitle}",
                onClick = onClick
            )
            .testTag("receipt_row_${record.id}"),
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
                Text(
                    text = record.campaignTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${record.originalCurrency.formatNative(record.totalChargedOriginal)} ${record.originalCurrency.code}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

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
                        imageVector = Icons.Filled.Lock,
                        contentDescription = stringResource(R.string.cd_receipt_shield),
                        modifier = Modifier.size(13.dp),
                        tint = reliefColors.verifiedAccent
                    )
                    Text(
                        text = "${record.paymentMethodLabel} Ref •••• ${record.maskedLastFour}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (record.isQuietAnonymous) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "Quiet",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "+${record.unitsFunded} ${record.unitLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = reliefColors.verifiedAccent
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dateFormat.format(Date(record.timestampMillis)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Net ${SupportedCurrency.USD.formatNative(record.settledUsd)} USD · ${record.syncStatus.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (record.syncStatus == SyncStatus.PENDING_SYNC) reliefColors.urgentAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val formattedReceiptTotal = "${record.originalCurrency.formatNative(record.totalChargedOriginal)} ${record.originalCurrency.code}"
                IconButton(
                    onClick = onDownloadPdf,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .semantics {
                            contentDescription = "Download PDF receipt for ${record.campaignTitle}, $formattedReceiptTotal"
                        }
                        .testTag("download_receipt_row_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminPayoutRow(payout: AdminPayoutRecord) {
    val reliefColors = LocalReliefColors.current
    val dateFormat = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.US)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_payout_row_${payout.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, reliefColors.verifiedAccent)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = reliefColors.verifiedAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${payout.payoutChannel.shortLabel}: ${payout.destinationAccountTitle} (${payout.destinationAccountNumber})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${SupportedCurrency.PKR.formatNative(payout.amountPkr, showDecimals = false)} PKR",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = reliefColors.verifiedAccent
                    )
                    Text(
                        text = "${payout.displayCurrency.formatNative(payout.amountDisplayCurrency)} ${payout.displayCurrency.code}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${payout.raastTraceId} · ${payout.settlementRail}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = payout.syncStatus.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (payout.syncStatus == SyncStatus.PENDING_SYNC) reliefColors.urgentAccent else reliefColors.verifiedAccent
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${payout.id} · ${dateFormat.format(Date(payout.timestampMillis))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "SHA ${payout.verificationHash.take(10)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
