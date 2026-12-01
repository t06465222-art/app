package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Campaign
import com.example.model.SupportedCurrency
import com.example.ui.MainUiState
import com.example.ui.components.CurrencyBadgeSelector
import com.example.ui.theme.DeepPinePrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalReliefColors
import com.example.ui.theme.PurePaperSurface
import com.example.util.AdminWalletQrCodec

@Composable
fun AdminQrScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onOpenCurrencyPicker: () -> Unit,
    onCopyField: (String) -> Unit,
    onOneClickTransferFromQr: (Campaign, Double) -> Unit,
    onOpenCustomTransfer: (Campaign, Double?) -> Unit,
    onOpenQrScanner: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val reliefColors = LocalReliefColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val currency = uiState.preferences.preferredCurrency
    val rate = uiState.fxRates.rateFor(currency)
    val prefs = uiState.preferences

    var selectedCampaignId by remember(uiState.campaigns) {
        mutableStateOf<String?>(uiState.campaigns.firstOrNull()?.id)
    }
    var amountInput by remember(currency) {
        mutableStateOf(currency.defaultPresetAmounts.getOrElse(1) { 50 }.toString())
    }
    var showRawPayload by remember { mutableStateOf(false) }

    val selectedCampaign = uiState.campaigns.firstOrNull { it.id == selectedCampaignId }
        ?: uiState.campaigns.firstOrNull()
    val parsedAmountLocal = amountInput.toDoubleOrNull()?.takeIf { it > 0.0 }
    val amountUsdEquivalent = if (parsedAmountLocal != null && rate > 0.0) {
        parsedAmountLocal / rate
    } else {
        null
    }

    val qrUri = remember(
        prefs.adminWalletId,
        prefs.adminAccountTitle,
        prefs.adminBankName,
        prefs.adminAccountNumber,
        currency,
        parsedAmountLocal,
        selectedCampaignId
    ) {
        AdminWalletQrCodec.buildPaymentUri(
            preferences = prefs,
            currency = currency,
            amountLocal = parsedAmountLocal,
            campaignId = selectedCampaignId
        )
    }

    val qrMatrix = remember(qrUri) {
        AdminWalletQrCodec.encodeQrMatrix(qrUri, preferredSize = 64)
    }

    val qrContentDesc = stringResource(R.string.cd_qr_code)
    val shareChooserTitle = stringResource(R.string.qr_share_chooser_title)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("qr_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.qr_screen_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Scan to transfer directly to Admin account",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    CurrencyBadgeSelector(
                        currency = currency,
                        fxRates = uiState.fxRates,
                        onClick = onOpenCurrencyPicker
                    )
                }
            }

            // Primary Opaque QR Code Showcase Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = reliefColors.verifiedContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = reliefColors.onVerifiedContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "DIRECT ORGANIZATION QR PAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = reliefColors.onVerifiedContainer
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = prefs.adminAccountTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = prefs.adminBankName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        // High-Contrast Opaque Light Card for Reliable Scanner Readability
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .widthIn(max = 264.dp)
                                .aspectRatio(1f)
                                .semantics { contentDescription = qrContentDesc }
                                .testTag("admin_wallet_qr_canvas"),
                            shape = RoundedCornerShape(18.dp),
                            color = PurePaperSurface,
                            border = BorderStroke(1.5.dp, DeepPinePrimary)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val bracketLen = size.minDimension * 0.11f
                                    val strokePx = 3.dp.toPx()
                                    val cornerColor = DeepPinePrimary

                                    // Corner registration marks (100% opaque)
                                    drawLine(cornerColor, Offset(0f, 0f), Offset(bracketLen, 0f), strokePx, StrokeCap.Round)
                                    drawLine(cornerColor, Offset(0f, 0f), Offset(0f, bracketLen), strokePx, StrokeCap.Round)

                                    drawLine(cornerColor, Offset(size.width, 0f), Offset(size.width - bracketLen, 0f), strokePx, StrokeCap.Round)
                                    drawLine(cornerColor, Offset(size.width, 0f), Offset(size.width, bracketLen), strokePx, StrokeCap.Round)

                                    drawLine(cornerColor, Offset(0f, size.height), Offset(bracketLen, size.height), strokePx, StrokeCap.Round)
                                    drawLine(cornerColor, Offset(0f, size.height), Offset(0f, size.height - bracketLen), strokePx, StrokeCap.Round)

                                    drawLine(cornerColor, Offset(size.width, size.height), Offset(size.width - bracketLen, size.height), strokePx, StrokeCap.Round)
                                    drawLine(cornerColor, Offset(size.width, size.height), Offset(size.width, size.height - bracketLen), strokePx, StrokeCap.Round)

                                    val inset = size.minDimension * 0.06f
                                    val qrArea = size.minDimension - inset * 2f
                                    val moduleSize = qrArea / qrMatrix.size.toFloat()
                                    val darkModuleColor = Color(0xFF111C18)

                                    for (y in 0 until qrMatrix.size) {
                                        for (x in 0 until qrMatrix.size) {
                                            if (qrMatrix.isDark(x, y)) {
                                                drawRect(
                                                    color = darkModuleColor,
                                                    topLeft = Offset(
                                                        x = inset + x * moduleSize,
                                                        y = inset + y * moduleSize
                                                    ),
                                                    size = Size(moduleSize + 0.4f, moduleSize + 0.4f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (parsedAmountLocal != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Encoded Amount: ${currency.formatNative(parsedAmountLocal)} ${currency.code} (${SupportedCurrency.USD.formatNative(amountUsdEquivalent ?: 0.0)} USD)",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "Open-amount QR — donor enters amount on scan",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(color = reliefColors.cardBorder)

                        // Admin Wallet Address Row with 1-tap Copy
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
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
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                            text = "ADMIN WALLET ADDRESS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = prefs.adminWalletId,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(prefs.adminWalletId))
                                        onCopyField("Admin Wallet Address")
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("qr_copy_wallet_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy Admin Wallet Address",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Organization Bank Account Row with 1-tap Copy
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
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
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AccountBalance,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "ORGANIZATION BANK ACCOUNT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = prefs.adminAccountNumber,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(prefs.adminAccountNumber))
                                        onCopyField("Organization Account Number")
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("qr_copy_account_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy Organization Account Number",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Share & Copy Link Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(qrUri))
                                    onCopyField("QR Transfer URI")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        contentDescription = "Copy Admin Wallet QR payment link"
                                    }
                                    .testTag("qr_copy_uri_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, reliefColors.cardBorder)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Link")
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareBody = buildString {
                                        appendLine("${prefs.adminAccountTitle} — Direct Relief Transfer")
                                        appendLine("Admin Wallet: ${prefs.adminWalletId}")
                                        appendLine("Bank Account: ${prefs.adminAccountNumber} (${prefs.adminBankName})")
                                        if (parsedAmountLocal != null) {
                                            appendLine("Amount: ${currency.formatNative(parsedAmountLocal)} ${currency.code}")
                                        }
                                        append("QR Transfer Link: $qrUri")
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "${prefs.adminAccountTitle} Relief Wallet QR")
                                        putExtra(Intent.EXTRA_TEXT, shareBody)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, shareChooserTitle))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        contentDescription = "Share Admin Wallet QR transfer details"
                                    }
                                    .testTag("qr_share_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, reliefColors.cardBorder)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share QR")
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenQrScanner,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .semantics {
                                    contentDescription = "Open in-app camera QR scanner to scan another Admin Wallet QR code"
                                }
                                .testTag("qr_open_scanner_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.scan_qr_cta))
                        }
                    }
                }
            }

            // Customize QR Parameters Card (Campaign + Amount)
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Configure Encoded QR Transfer",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = "Linked Relief Campaign",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                val isGeneral = selectedCampaignId == null
                                FilterChip(
                                    selected = isGeneral,
                                    onClick = { selectedCampaignId = null },
                                    label = { Text("General Pool") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            contentDescription = "Link QR transfer to General Relief Pool"
                                            stateDescription = if (isGeneral) "Selected" else "Not selected"
                                        }
                                        .testTag("qr_campaign_general"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isGeneral,
                                        borderColor = reliefColors.cardBorder,
                                        selectedBorderColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                            items(uiState.campaigns, key = { "qr_${it.id}" }) { cmp ->
                                val selected = cmp.id == selectedCampaignId
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedCampaignId = cmp.id },
                                    label = { Text(cmp.category.label) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            contentDescription = "Link QR transfer to ${cmp.title}"
                                            stateDescription = if (selected) "Selected" else "Not selected"
                                        }
                                        .testTag("qr_campaign_${cmp.id}"),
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
                            text = "Preset QR Amount (${currency.code})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { amountInput = "" },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        contentDescription = "Set QR code to open amount so donor enters amount on scan"
                                        stateDescription = if (amountInput.isBlank()) "Selected" else "Not selected"
                                    }
                                    .testTag("qr_amount_open"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (amountInput.isBlank()) 1.5.dp else 1.dp,
                                    color = if (amountInput.isBlank()) MaterialTheme.colorScheme.primary else reliefColors.cardBorder
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = "Open",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (amountInput.isBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            currency.defaultPresetAmounts.take(3).forEach { preset ->
                                val selected = amountInput == preset.toString()
                                val presetFormatted = currency.formatNative(preset.toDouble(), showDecimals = false)
                                OutlinedButton(
                                    onClick = { amountInput = preset.toString() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .semantics {
                                            contentDescription = "Encode preset QR amount $presetFormatted ${currency.code}"
                                            stateDescription = if (selected) "Selected" else "Not selected"
                                        }
                                        .testTag("qr_amount_preset_$preset"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else reliefColors.cardBorder
                                    ),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = presetFormatted,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        val qrCustomAmountA11yLabel = stringResource(
                            R.string.a11y_qr_custom_amount_input,
                            currency.displayName,
                            currency.code
                        )
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { raw -> amountInput = raw.filter { it.isDigit() || it == '.' } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics {
                                    contentDescription = qrCustomAmountA11yLabel
                                }
                                .testTag("qr_custom_amount_input"),
                            label = { Text("Custom Encoded Amount (${currency.code}, optional)") },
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
                }
            }

            // Instant Transfer Action Card (Transfer via In-App Wallet or Bank Account)
            if (selectedCampaign != null) {
                item {
                    val effectiveUsd = amountUsdEquivalent?.coerceAtLeast(1.0) ?: selectedCampaign.unitCostUsd
                    val formattedEffective = currency.formatFromUsd(effectiveUsd, rate, showDecimals = true)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Quick Transfer to Organization Account",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "In-App Wallet Balance: ${currency.formatFromUsd(uiState.walletBalances.userWalletUsd, rate, showDecimals = true)} · Target: ${selectedCampaign.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Button(
                                onClick = { onOneClickTransferFromQr(selectedCampaign, effectiveUsd) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .semantics {
                                        contentDescription = "One-click wallet transfer of $formattedEffective ${currency.code} to ${selectedCampaign.title} via Admin QR"
                                    }
                                    .testTag("qr_direct_transfer_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "1-Click Transfer $formattedEffective via QR",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenCustomTransfer(selectedCampaign, effectiveUsd) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        contentDescription = "Open direct bank reference transfer form for ${selectedCampaign.title}"
                                    }
                                    .testTag("qr_custom_bank_transfer_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Or Enter Direct Bank Reference")
                            }
                        }
                    }
                }
            }

            // Collapsible Raw QR Payload Inspector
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
                                    onClickLabel = "Toggle encoded Admin Wallet QR payload URI",
                                    onClick = { showRawPayload = !showRawPayload }
                                )
                                .semantics {
                                    stateDescription = if (showRawPayload) "Expanded" else "Collapsed"
                                }
                                .padding(vertical = 4.dp)
                                .testTag("qr_payload_inspector_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Code,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Encoded QR Payload URI",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = if (showRawPayload) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null
                            )
                        }

                        AnimatedVisibility(visible = showRawPayload) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = reliefColors.cardBorder)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = qrUri,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
