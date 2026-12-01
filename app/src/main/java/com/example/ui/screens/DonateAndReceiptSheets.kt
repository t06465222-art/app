package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.payment.MultiCurrencyPaymentGateway
import com.example.model.Campaign
import com.example.model.DonationFrequency
import com.example.model.DonationRecord
import com.example.model.DonorPreferences
import com.example.model.FxRatesState
import com.example.model.ImpactTranslator
import com.example.model.PaymentMethodType
import com.example.model.SupportedCurrency
import com.example.model.WalletBalances
import com.example.ui.CheckoutUiState
import com.example.ui.components.TangibleImpactTranslationCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReliefColors
import com.example.util.ReceiptPdfContentBuilder
import com.example.util.SavedReceiptPdf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonateBottomSheet(
    checkoutState: CheckoutUiState,
    campaigns: List<Campaign>,
    fxRates: FxRatesState,
    preferences: DonorPreferences,
    walletBalances: WalletBalances,
    onTopUpWallet: (Double) -> Unit,
    onOpenAdminQr: () -> Unit,
    onSelectCampaign: (Campaign) -> Unit,
    onSelectCurrency: (SupportedCurrency) -> Unit,
    onUpdateAmount: (String) -> Unit,
    onSelectFrequency: (DonationFrequency) -> Unit,
    onToggleDonorCoversFee: (Boolean) -> Unit,
    onSelectPaymentMethod: (PaymentMethodType) -> Unit,
    onUpdateSenderWalletOrAccount: (String) -> Unit,
    onUpdateTransferReference: (String) -> Unit,
    onToggleAnonymous: (Boolean) -> Unit,
    onUpdateNote: (String) -> Unit,
    onCopyDestination: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val reliefColors = LocalReliefColors.current
    val clipboard = LocalClipboardManager.current
    val selectedCampaign = checkoutState.selectedCampaign ?: return
    val currency = checkoutState.currency
    val rateFromUsd = fxRates.rateFor(currency)
    val baseAmount = checkoutState.amountInput.toDoubleOrNull() ?: 0.0

    val feeBreakdown = MultiCurrencyPaymentGateway.computeFeeBreakdown(
        currency = currency,
        baseAmountLocal = baseAmount,
        rateFromUsd = rateFromUsd,
        paymentMethod = checkoutState.paymentMethod,
        donorCoversFee = checkoutState.donorCoversFee
    )
    val impactTranslation = ImpactTranslator.translate(feeBreakdown.netSettledUsd, selectedCampaign)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (checkoutState.paymentMethod == PaymentMethodType.IN_APP_WALLET) {
                            "1-Click Wallet Transfer"
                        } else {
                            "Direct Admin Account"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = reliefColors.verifiedAccent
                        )
                        Text(
                            text = "${preferences.detectedLocaleCountry} · ${fxRates.dateLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    onClick = onOpenAdminQr,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Open Admin Wallet QR code screen for direct scan and pay"
                        }
                        .testTag("sheet_open_admin_qr_button"),
                    shape = RoundedCornerShape(10.dp),
                    color = reliefColors.verifiedContainer,
                    border = BorderStroke(1.dp, reliefColors.verifiedAccent)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = reliefColors.onVerifiedContainer
                        )
                        Text(
                            text = "QR Pay",
                            style = MaterialTheme.typography.labelMedium,
                            color = reliefColors.onVerifiedContainer
                        )
                    }
                }
            }

            // Campaign Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Relief Program",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(campaigns, key = { it.id }) { cmp ->
                        val selected = cmp.id == selectedCampaign.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCampaign(cmp) },
                            label = { Text(cmp.category.label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Relief campaign ${cmp.title} in ${cmp.region}"
                                    stateDescription = if (selected) "Selected" else "Not selected"
                                }
                                .testTag("checkout_campaign_${cmp.id}"),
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
                Text(
                    text = selectedCampaign.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Frequency Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DonationFrequency.entries.forEach { freq ->
                    val selected = freq == checkoutState.frequency
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFrequency(freq) },
                        label = { Text(freq.label) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics {
                                contentDescription = "Donation frequency: ${freq.label}"
                                stateDescription = if (selected) "Selected" else "Not selected"
                            }
                            .testTag("frequency_${freq.name.lowercase()}"),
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

            // Currency Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Transfer Currency",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SupportedCurrency.entries) { curr ->
                        val selected = curr == currency
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCurrency(curr) },
                            label = { Text("${curr.code} (${curr.symbol.trim()})") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Transfer currency ${curr.displayName} (${curr.code})"
                                    stateDescription = if (selected) "Selected" else "Not selected"
                                }
                                .testTag("checkout_currency_${curr.code}"),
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

            // Preset Amounts + Custom Input
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    currency.defaultPresetAmounts.forEach { preset ->
                        val isPresetSelected = checkoutState.amountInput == preset.toString()
                        val presetFormatted = currency.formatNative(preset.toDouble(), showDecimals = false)
                        OutlinedButton(
                            onClick = { onUpdateAmount(preset.toString()) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Select preset donation amount $presetFormatted ${currency.code}"
                                    stateDescription = if (isPresetSelected) "Selected" else "Not selected"
                                }
                                .testTag("preset_amount_$preset"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (isPresetSelected) 1.5.dp else 1.dp,
                                color = if (isPresetSelected) MaterialTheme.colorScheme.primary else reliefColors.cardBorder
                            ),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text(
                                text = presetFormatted,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = if (isPresetSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isPresetSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                val amountFieldA11yLabel = stringResource(
                    R.string.a11y_donation_amount_input,
                    currency.displayName,
                    currency.code
                )
                OutlinedTextField(
                    value = checkoutState.amountInput,
                    onValueChange = onUpdateAmount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = amountFieldA11yLabel
                            stateDescription = "${impactTranslation.primaryUnits} ${selectedCampaign.unitLabel}"
                            checkoutState.validationError?.let { error(it) }
                        }
                        .testTag("checkout_amount_input"),
                    label = { Text("Transfer Amount (${currency.code})") },
                    prefix = {
                        Text(
                            text = currency.symbol,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }

            // Real-Time Tangible Impact Translation
            TangibleImpactTranslationCard(translation = impactTranslation)

            // Conversion & Direct Transfer Transparency Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, reliefColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Direct Transfer & FX Transparency",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TransparencyRow(
                        label = "Mid-Market FX Rate",
                        value = "1 USD = ${"%.4f".format(rateFromUsd)} ${currency.code}"
                    )
                    TransparencyRow(
                        label = "FX Conversion Markup",
                        value = "0.00% (${currency.formatNative(0.0)})"
                    )
                    TransparencyRow(
                        label = "Base Relief Gift",
                        value = "${currency.formatNative(feeBreakdown.baseGiftLocal)} ${currency.code}"
                    )
                    TransparencyRow(
                        label = if (checkoutState.paymentMethod == PaymentMethodType.IN_APP_WALLET) {
                            "In-App Wallet Transfer Fee"
                        } else {
                            "Est. Bank Clearing Fee (0.5%)"
                        },
                        value = "${currency.formatNative(feeBreakdown.transferFeeLocal)} ${currency.code}"
                    )

                    if (checkoutState.paymentMethod == PaymentMethodType.ADMIN_BANK_ACCOUNT) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cover clearing fee so 100% reaches admin account",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = checkoutState.donorCoversFee,
                                onCheckedChange = onToggleDonorCoversFee,
                                modifier = Modifier
                                    .semantics {
                                        contentDescription = "Cover bank clearing fee so 100 percent of your gift reaches the admin account"
                                        stateDescription = if (checkoutState.donorCoversFee) "On" else "Off"
                                    }
                                    .testTag("cover_fee_switch")
                            )
                        }
                    }

                    HorizontalDivider(color = reliefColors.cardBorder)

                    TransparencyRow(
                        label = "Total Direct Transfer",
                        value = "${currency.formatNative(feeBreakdown.totalTransferredLocal)} ${currency.code}",
                        bold = true
                    )
                    TransparencyRow(
                        label = "Net Credited to Admin",
                        value = "${currency.formatNative(feeBreakdown.netToAdminLocal)} (${SupportedCurrency.USD.formatNative(feeBreakdown.netSettledUsd)} USD)",
                        bold = true,
                        highlightPrimary = true
                    )
                }
            }

            // Payment Method: 1-Click In-App Wallet or Direct Admin Bank Account
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Transfer Channel",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentMethodType.entries.forEach { method ->
                        val selected = method == checkoutState.paymentMethod
                        val icon = when (method) {
                            PaymentMethodType.IN_APP_WALLET -> Icons.Filled.AccountBalanceWallet
                            PaymentMethodType.ADMIN_BANK_ACCOUNT -> Icons.Filled.AccountBalance
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPaymentMethod(method) },
                            label = { Text(method.label) },
                            leadingIcon = {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Transfer channel: ${method.label}. ${method.subtitle}"
                                    stateDescription = if (selected) "Selected" else "Not selected"
                                }
                                .testTag("payment_method_${method.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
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

                when (checkoutState.paymentMethod) {
                    PaymentMethodType.IN_APP_WALLET -> {
                        val hasSufficientWallet = walletBalances.userWalletUsd + 0.0001 >= feeBreakdown.netSettledUsd
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "YOUR IN-APP RELIEF WALLET",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "${currency.formatFromUsd(walletBalances.userWalletUsd, rateFromUsd, showDecimals = true)} ${currency.code}",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (hasSufficientWallet) reliefColors.verifiedContainer else MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Text(
                                            text = if (hasSufficientWallet) "Ready 1-Click" else "Top Up Needed",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hasSufficientWallet) reliefColors.onVerifiedContainer else MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Instant 1-click transfer into Admin Charity Wallet (${preferences.adminWalletId}). Admin can sweep collected funds to own account anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(25.0, 50.0, 100.0).forEach { addUsd ->
                                        val topUpDisplay = currency.formatFromUsd(addUsd, rateFromUsd, showDecimals = false)
                                        OutlinedButton(
                                            onClick = { onTopUpWallet(addUsd) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .semantics {
                                                    contentDescription = "Add $topUpDisplay ${currency.code} to your In-App Relief Wallet"
                                                }
                                                .testTag("sheet_topup_${addUsd.toInt()}"),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                            contentPadding = PaddingValues(horizontal = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = topUpDisplay,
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

                    PaymentMethodType.ADMIN_BANK_ACCOUNT -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "OFFICIAL ADMIN BANK ACCOUNT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = preferences.adminAccountTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = preferences.adminBankName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = preferences.adminAccountNumber,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(preferences.adminAccountNumber))
                                        onCopyDestination("Admin Account Number")
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .semantics {
                                            contentDescription = "Copy official admin bank account number ${preferences.adminAccountNumber}"
                                        }
                                        .testTag("copy_admin_account_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        val senderAccountA11yLabel = stringResource(R.string.a11y_sender_account_input)
                        OutlinedTextField(
                            value = checkoutState.senderWalletOrAccountInput,
                            onValueChange = onUpdateSenderWalletOrAccount,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics {
                                    contentDescription = senderAccountA11yLabel
                                }
                                .testTag("sender_wallet_or_account_input"),
                            label = { Text("Your Sender IBAN / Bank Account") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        val transferRefA11yLabel = stringResource(R.string.a11y_transfer_reference_input)
                        OutlinedTextField(
                            value = checkoutState.transferReferenceInput,
                            onValueChange = onUpdateTransferReference,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics {
                                    contentDescription = transferRefA11yLabel
                                }
                                .testTag("transfer_reference_input"),
                            label = { Text("Bank Wire / UTR Reference Number") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // Quiet Anonymous Mode & Dedication Note
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Give Quietly (Anonymous)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Hide identity from public dispatch logs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = checkoutState.isQuietAnonymous,
                    onCheckedChange = onToggleAnonymous,
                    modifier = Modifier
                        .semantics {
                            contentDescription = "Give quietly and anonymously, hiding identity from public dispatch logs"
                            stateDescription = if (checkoutState.isQuietAnonymous) "Anonymous enabled" else "Attributed"
                        }
                        .testTag("checkout_quiet_switch")
                )
            }

            val dedicationNoteA11yLabel = stringResource(
                R.string.a11y_dedication_note_input,
                checkoutState.dedicationNote.length
            )
            OutlinedTextField(
                value = checkoutState.dedicationNote,
                onValueChange = onUpdateNote,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = dedicationNoteA11yLabel
                    }
                    .testTag("checkout_note_input"),
                label = { Text("Optional Dedication or Field Note") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            if (checkoutState.validationError != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = checkoutState.validationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            val submitLabel = if (checkoutState.paymentMethod == PaymentMethodType.IN_APP_WALLET) {
                "One-Click Transfer (${currency.formatNative(feeBreakdown.totalTransferredLocal)} ${currency.code})"
            } else {
                "Confirm Direct Transfer (${currency.formatNative(feeBreakdown.totalTransferredLocal)} ${currency.code})"
            }
            val submitA11yDesc = if (checkoutState.isProcessing) {
                "Processing direct relief transfer"
            } else {
                "$submitLabel to ${selectedCampaign.title}"
            }
            Button(
                onClick = onSubmit,
                enabled = !checkoutState.isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .semantics {
                        contentDescription = submitA11yDesc
                    }
                    .testTag("confirm_donation_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                if (checkoutState.isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = if (checkoutState.paymentMethod == PaymentMethodType.IN_APP_WALLET) {
                            Icons.Filled.Bolt
                        } else {
                            Icons.Filled.Shield
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = submitLabel,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun TransparencyRow(
    label: String,
    value: String,
    bold: Boolean = false,
    highlightPrimary: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium).copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (highlightPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun VerifiedReceiptDialog(
    receipt: DonationRecord,
    campaigns: List<Campaign>,
    isGeneratingPdf: Boolean,
    lastSavedPdf: SavedReceiptPdf?,
    onDownloadPdf: (DonationRecord) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val reliefColors = LocalReliefColors.current
    val context = LocalContext.current
    val dateFormat = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.US)
    val matchedCampaign = campaigns.firstOrNull { it.id == receipt.campaignId }
    val receiptSummary = ReceiptPdfContentBuilder.build(receipt, matchedCampaign)
    val savedPdfForReceipt = lastSavedPdf?.takeIf { it.donationId == receipt.id }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, reliefColors.verifiedAccent)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = reliefColors.verifiedAccent,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text(
                            text = "Direct Transfer Recorded",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Receipt ${receipt.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = reliefColors.verifiedAccent
                        )
                    }
                }

                HorizontalDivider(color = reliefColors.cardBorder)

                TransparencyRow(label = "Cause", value = receipt.campaignTitle)
                TransparencyRow(
                    label = "Total Transferred",
                    value = "${receipt.originalCurrency.formatNative(receipt.totalChargedOriginal)} ${receipt.originalCurrency.code}",
                    bold = true
                )
                TransparencyRow(
                    label = "Locked FX Rate",
                    value = "1 USD = ${"%.4f".format(receipt.fxRateToUsd)} ${receipt.originalCurrency.code}"
                )
                TransparencyRow(
                    label = "Net Credited to Admin",
                    value = "${SupportedCurrency.USD.formatNative(receipt.settledUsd)} USD",
                    bold = true,
                    highlightPrimary = true
                )
                TransparencyRow(
                    label = "Tangible Allocation",
                    value = "${receipt.unitsFunded} ${receipt.unitLabel}"
                )
                TransparencyRow(
                    label = "Direct Channel",
                    value = "${receipt.paymentMethodLabel} Ref •••• ${receipt.maskedLastFour}"
                )
                TransparencyRow(
                    label = "Privacy Mode",
                    value = if (receipt.isQuietAnonymous) "Quiet (Anonymous)" else "Attributed"
                )
                TransparencyRow(
                    label = "Date & Time",
                    value = dateFormat.format(Date(receipt.timestampMillis))
                )

                // Impact Metrics Preview Included in PDF
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "IMPACT METRICS SUMMARY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        receiptSummary.impactMetrics.take(3).forEach { metric ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = metric.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = metric.value,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "SHA-256 AUDIT DIGEST",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = receipt.verificationHash,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Download PDF Receipt CTA
                Button(
                    onClick = { onDownloadPdf(receipt) },
                    enabled = !isGeneratingPdf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .semantics {
                            contentDescription = if (isGeneratingPdf) {
                                "Generating PDF donation receipt"
                            } else {
                                "Download PDF donation receipt for ${receipt.campaignTitle}"
                            }
                        }
                        .testTag("download_receipt_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    if (isGeneratingPdf) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onSecondary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generating PDF...")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.download_receipt_cta))
                    }
                }

                if (savedPdfForReceipt != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = reliefColors.verifiedContainer,
                        border = BorderStroke(1.dp, reliefColors.verifiedAccent)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Saved PDF: ${savedPdfForReceipt.fileName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = reliefColors.onVerifiedContainer
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(savedPdfForReceipt.shareableUri, "application/pdf")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        val launched = runCatching {
                                            context.startActivity(viewIntent)
                                        }.isSuccess
                                        if (!launched) {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/pdf"
                                                putExtra(Intent.EXTRA_STREAM, savedPdfForReceipt.shareableUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Open or Share PDF Receipt"))
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            contentDescription = "Open saved PDF receipt ${savedPdfForReceipt.fileName}"
                                        }
                                        .testTag("open_receipt_pdf_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, reliefColors.verifiedAccent)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = reliefColors.onVerifiedContainer
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.open_receipt_pdf),
                                        color = reliefColors.onVerifiedContainer
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(Intent.EXTRA_SUBJECT, "Quiet Relief Donation Receipt (${receipt.id})")
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Quiet Relief Verified Receipt ${receipt.id} · ${receiptSummary.causeTitle} · ${receiptSummary.amountPaidDisplay}"
                                            )
                                            putExtra(Intent.EXTRA_STREAM, savedPdfForReceipt.shareableUri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Receipt PDF"))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            contentDescription = "Share PDF receipt ${savedPdfForReceipt.fileName}"
                                        }
                                        .testTag("share_receipt_pdf_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, reliefColors.verifiedAccent)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = reliefColors.onVerifiedContainer
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.share_receipt_pdf),
                                        color = reliefColors.onVerifiedContainer
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onDelete(receipt.id) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics {
                                contentDescription = "Remove donation record ${receipt.id} from local ledger"
                            }
                            .testTag("receipt_delete_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, reliefColors.cardBorder)
                    ) {
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .semantics {
                                contentDescription = "Close donation receipt dialog"
                            }
                            .testTag("receipt_done_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}
