package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.Campaign
import com.example.model.DonationRecord
import com.example.model.ImpactTranslator
import com.example.model.SupportedCurrency
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReceiptImpactMetric(
    val label: String,
    val value: String
)

data class ReceiptSummaryDocument(
    val receiptId: String,
    val suggestedFileName: String,
    val formattedDate: String,
    val organizationName: String,
    val causeTitle: String,
    val causeCategoryLabel: String,
    val regionLabel: String,
    val partnerName: String,
    val auditCode: String,
    val amountPaidDisplay: String,
    val baseGiftDisplay: String,
    val operationalFeeDisplay: String,
    val netSettledUsdDisplay: String,
    val lockedFxDisplay: String,
    val paymentChannelDisplay: String,
    val frequencyDisplay: String,
    val privacyModeDisplay: String,
    val dedicationNote: String,
    val unitsFundedDisplay: String,
    val impactMetrics: List<ReceiptImpactMetric>,
    val verificationHash: String
)

data class SavedReceiptPdf(
    val donationId: String,
    val fileName: String,
    val contentUri: Uri,
    val shareableUri: Uri,
    val savedToDownloads: Boolean,
    val sizeBytes: Int
)

object ReceiptPdfContentBuilder {

    fun build(
        record: DonationRecord,
        campaign: Campaign?,
        organizationName: String = "Quiet Relief Admin Trust"
    ): ReceiptSummaryDocument {
        val dateFormat = SimpleDateFormat("MMM d, yyyy · HH:mm z", Locale.US)
        val fileDateFormat = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
        val safeId = record.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val fileDate = fileDateFormat.format(Date(record.timestampMillis))

        val effectiveCampaign = campaign ?: fallbackCampaignFor(record)
        val translation = ImpactTranslator.translate(record.settledUsd, effectiveCampaign)

        val impactMetrics = buildList {
            add(
                ReceiptImpactMetric(
                    label = "Direct Units Funded",
                    value = "${record.unitsFunded} ${record.unitLabel}"
                )
            )
            add(
                ReceiptImpactMetric(
                    label = "Hot Meals Equivalent",
                    value = "${translation.mealsProvided} meals"
                )
            )
            add(
                ReceiptImpactMetric(
                    label = "Medical Kits Equivalent",
                    value = "${translation.medicalKits} kits"
                )
            )
            add(
                ReceiptImpactMetric(
                    label = "Widow Ration Parcels Eq.",
                    value = "${translation.widowRations} parcels"
                )
            )
            add(
                ReceiptImpactMetric(
                    label = "Child School Terms Eq.",
                    value = "${translation.schoolFeeTerms} terms"
                )
            )
        }

        val regionLabel = if (campaign != null) {
            "${campaign.region}, ${campaign.country}"
        } else {
            "Pakistan Humanitarian Program"
        }

        return ReceiptSummaryDocument(
            receiptId = record.id,
            suggestedFileName = "QuietRelief_Receipt_${safeId}_$fileDate.pdf",
            formattedDate = dateFormat.format(Date(record.timestampMillis)),
            organizationName = organizationName,
            causeTitle = record.campaignTitle,
            causeCategoryLabel = campaign?.category?.label ?: "Direct Relief",
            regionLabel = regionLabel,
            partnerName = campaign?.partnerName ?: "Quiet Relief Verified Field Partner",
            auditCode = campaign?.verifiedAuditCode ?: "QR-PAK-AUDIT",
            amountPaidDisplay = "${record.originalCurrency.formatNative(record.totalChargedOriginal)} ${record.originalCurrency.code}",
            baseGiftDisplay = "${record.originalCurrency.formatNative(record.originalAmount)} ${record.originalCurrency.code}",
            operationalFeeDisplay = "${record.originalCurrency.formatNative(record.operationalTipOriginal)} ${record.originalCurrency.code}",
            netSettledUsdDisplay = "${SupportedCurrency.USD.formatNative(record.settledUsd)} USD",
            lockedFxDisplay = "1 USD = ${"%.4f".format(Locale.US, record.fxRateToUsd)} ${record.originalCurrency.code}",
            paymentChannelDisplay = "${record.paymentMethodLabel} (Ref •••• ${record.maskedLastFour})",
            frequencyDisplay = record.frequency.label,
            privacyModeDisplay = if (record.isQuietAnonymous) "Quiet (Anonymous)" else "Attributed",
            dedicationNote = record.dedicationNote.trim(),
            unitsFundedDisplay = "${record.unitsFunded} ${record.unitLabel}",
            impactMetrics = impactMetrics,
            verificationHash = record.verificationHash
        )
    }

    private fun fallbackCampaignFor(record: DonationRecord): Campaign {
        return Campaign(
            id = record.campaignId,
            title = record.campaignTitle,
            region = "Pakistan",
            country = "Pakistan",
            partnerName = "Quiet Relief Field Partner",
            category = com.example.model.CampaignCategory.WIDOW_RATION,
            summary = "",
            fullBrief = "",
            imageKey = "pk_widow_ration",
            goalUsd = 100000.0,
            raisedUsd = 50000.0,
            unitCostUsd = (record.settledUsd / record.unitsFunded.coerceAtLeast(1)).coerceAtLeast(1.0),
            unitLabel = record.unitLabel,
            unitsDelivered = record.unitsFunded,
            totalUnitsTarget = 1000,
            urgencyLevel = com.example.model.UrgencyLevel.CRITICAL,
            verifiedAuditCode = "QR-PAK-AUDIT",
            activeDonorsCount = 1
        )
    }
}

object ReceiptPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun renderPdfBytes(summary: ReceiptSummaryDocument): ByteArray {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val deepPine = Color.rgb(27, 67, 50)
        val warmPaper = Color.rgb(248, 246, 241)
        val cardSurface = Color.rgb(255, 255, 255)
        val mutedPanel = Color.rgb(239, 243, 240)
        val borderColor = Color.rgb(212, 222, 216)
        val textPrimary = Color.rgb(20, 32, 27)
        val textSecondary = Color.rgb(79, 98, 89)
        val accentEmerald = Color.rgb(21, 128, 84)

        val bgPaint = Paint().apply { color = warmPaper }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        // Top Brand Header Banner (opaque)
        val headerHeight = 108f
        val headerPaint = Paint().apply { color = deepPine }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerHeight, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(214, 232, 222)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val monoWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        canvas.drawText("Quiet Relief", MARGIN, 40f, titlePaint)
        canvas.drawText("Official Verified Donation & Impact Receipt", MARGIN, 59f, subtitlePaint)
        canvas.drawText("Receipt ID: ${summary.receiptId}", MARGIN, 82f, monoWhitePaint)

        val dateWidth = subtitlePaint.measureText(summary.formattedDate)
        canvas.drawText(
            summary.formattedDate,
            (PAGE_WIDTH - MARGIN - dateWidth).coerceAtLeast(MARGIN + 220f),
            82f,
            subtitlePaint
        )

        var cursorY = headerHeight + 22f
        val contentWidth = PAGE_WIDTH - MARGIN * 2f

        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardSurface }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val sectionLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentEmerald
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val monoValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val highlightValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepPine
            textSize = 16f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        // 1. Cause & Recipient Card
        val causeTitleLines = wrapText(summary.causeTitle, headingPaint, contentWidth - 28f)
        val causeCardHeight = 82f + (causeTitleLines.size - 1) * 18f
        val causeRect = RectF(MARGIN, cursorY, MARGIN + contentWidth, cursorY + causeCardHeight)
        canvas.drawRoundRect(causeRect, 12f, 12f, cardFillPaint)
        canvas.drawRoundRect(causeRect, 12f, 12f, cardBorderPaint)

        var innerY = cursorY + 22f
        canvas.drawText("CAUSE & HUMANITARIAN PROGRAM", MARGIN + 14f, innerY, sectionLabelPaint)
        innerY += 18f
        causeTitleLines.forEach { line ->
            canvas.drawText(line, MARGIN + 14f, innerY, headingPaint)
            innerY += 18f
        }
        canvas.drawText(
            "${summary.causeCategoryLabel}  ·  ${summary.regionLabel}",
            MARGIN + 14f,
            innerY,
            bodyPaint
        )
        innerY += 15f
        canvas.drawText(
            "Partner: ${summary.partnerName}  ·  Audit: ${summary.auditCode}",
            MARGIN + 14f,
            innerY,
            labelPaint
        )
        cursorY += causeCardHeight + 16f

        // 2. Donation & Multi-Currency Amount Summary Card
        val donationRows = mutableListOf(
            "Date & Time" to summary.formattedDate,
            "Total Amount Paid" to summary.amountPaidDisplay,
            "Base Relief Gift" to summary.baseGiftDisplay,
            "Clearing / Admin Fee" to summary.operationalFeeDisplay,
            "Net Settled to Admin" to summary.netSettledUsdDisplay,
            "Locked FX Rate" to summary.lockedFxDisplay,
            "Payment Channel" to summary.paymentChannelDisplay,
            "Frequency" to summary.frequencyDisplay,
            "Privacy Mode" to summary.privacyModeDisplay,
            "Admin Beneficiary" to summary.organizationName
        )
        if (summary.dedicationNote.isNotEmpty()) {
            donationRows.add("Dedication Note" to summary.dedicationNote)
        }

        val amountCardHeight = 64f + donationRows.size * 22f
        val amountRect = RectF(MARGIN, cursorY, MARGIN + contentWidth, cursorY + amountCardHeight)
        canvas.drawRoundRect(amountRect, 12f, 12f, cardFillPaint)
        canvas.drawRoundRect(amountRect, 12f, 12f, cardBorderPaint)

        innerY = cursorY + 22f
        canvas.drawText("DONATION & SETTLEMENT SUMMARY", MARGIN + 14f, innerY, sectionLabelPaint)
        innerY += 20f
        canvas.drawText("Settled: ${summary.netSettledUsdDisplay} (${summary.amountPaidDisplay})", MARGIN + 14f, innerY, highlightValuePaint)
        innerY += 14f

        val dividerPaint = Paint().apply {
            color = borderColor
            strokeWidth = 1f
        }
        canvas.drawLine(MARGIN + 14f, innerY, MARGIN + contentWidth - 14f, innerY, dividerPaint)
        innerY += 18f

        donationRows.forEach { (rowLabel, rowValue) ->
            canvas.drawText(rowLabel, MARGIN + 14f, innerY, labelPaint)
            val truncatedValue = truncateToWidth(rowValue, monoValuePaint, contentWidth * 0.58f)
            val valWidth = monoValuePaint.measureText(truncatedValue)
            canvas.drawText(truncatedValue, MARGIN + contentWidth - 14f - valWidth, innerY, monoValuePaint)
            innerY += 22f
        }
        cursorY += amountCardHeight + 16f

        // 3. Tangible Impact Metrics Card
        val impactCardHeight = 46f + summary.impactMetrics.size * 24f + 12f
        val impactRect = RectF(MARGIN, cursorY, MARGIN + contentWidth, cursorY + impactCardHeight)
        val impactFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedPanel }
        canvas.drawRoundRect(impactRect, 12f, 12f, impactFillPaint)
        canvas.drawRoundRect(impactRect, 12f, 12f, cardBorderPaint)

        innerY = cursorY + 22f
        canvas.drawText("VERIFIED TANGIBLE IMPACT METRICS", MARGIN + 14f, innerY, sectionLabelPaint)
        innerY += 20f
        summary.impactMetrics.forEach { metric ->
            canvas.drawText(metric.label, MARGIN + 14f, innerY, bodyPaint)
            val valWidth = monoValuePaint.measureText(metric.value)
            canvas.drawText(metric.value, MARGIN + contentWidth - 14f - valWidth, innerY, monoValuePaint)
            innerY += 24f
        }
        cursorY += impactCardHeight + 16f

        // 4. SHA-256 Cryptographic Verification Box
        val hashLines = wrapText(summary.verificationHash, monoValuePaint, contentWidth - 28f)
        val hashCardHeight = 50f + hashLines.size * 15f
        val hashRect = RectF(MARGIN, cursorY, MARGIN + contentWidth, cursorY + hashCardHeight)
        canvas.drawRoundRect(hashRect, 10f, 10f, cardFillPaint)
        canvas.drawRoundRect(hashRect, 10f, 10f, cardBorderPaint)

        innerY = cursorY + 20f
        canvas.drawText("SHA-256 AUDIT VERIFICATION DIGEST", MARGIN + 14f, innerY, sectionLabelPaint)
        innerY += 16f
        hashLines.forEach { line ->
            canvas.drawText(line, MARGIN + 14f, innerY, monoValuePaint)
            innerY += 15f
        }

        // Footer Note
        val footerText = "Generated by Quiet Relief · Direct International Humanitarian Settlement Ledger"
        canvas.drawText(footerText, MARGIN, PAGE_HEIGHT - 24f, labelPaint)

        document.finishPage(page)

        val output = ByteArrayOutputStream()
        document.writeTo(output)
        document.close()
        return output.toByteArray()
    }

    fun saveReceiptPdf(
        context: Context,
        record: DonationRecord,
        campaign: Campaign?,
        organizationName: String
    ): Result<SavedReceiptPdf> = runCatching {
        val summary = ReceiptPdfContentBuilder.build(
            record = record,
            campaign = campaign,
            organizationName = organizationName
        )
        val pdfBytes = renderPdfBytes(summary)

        val cacheDir = File(context.cacheDir, "receipts").apply {
            if (!exists()) mkdirs()
        }
        val cacheFile = File(cacheDir, summary.suggestedFileName)
        cacheFile.writeBytes(pdfBytes)
        val shareableUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )

        var savedDownloadsUri: Uri? = null
        var savedToDownloads = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, summary.suggestedFileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/QuietRelief")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val inserted = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (inserted != null) {
                try {
                    resolver.openOutputStream(inserted)?.use { stream ->
                        stream.write(pdfBytes)
                        stream.flush()
                    }
                    val readyValues = ContentValues().apply {
                        put(MediaStore.Downloads.IS_PENDING, 0)
                    }
                    resolver.update(inserted, readyValues, null, null)
                    savedDownloadsUri = inserted
                    savedToDownloads = true
                } catch (e: Exception) {
                    resolver.delete(inserted, null, null)
                    throw e
                }
            }
        }

        SavedReceiptPdf(
            donationId = record.id,
            fileName = summary.suggestedFileName,
            contentUri = savedDownloadsUri ?: shareableUri,
            shareableUri = shareableUri,
            savedToDownloads = savedToDownloads,
            sizeBytes = pdfBytes.size
        )
    }

    fun writePdfToUri(
        context: Context,
        targetUri: Uri,
        record: DonationRecord,
        campaign: Campaign?,
        organizationName: String
    ): Result<Int> = runCatching {
        val summary = ReceiptPdfContentBuilder.build(
            record = record,
            campaign = campaign,
            organizationName = organizationName
        )
        val pdfBytes = renderPdfBytes(summary)
        context.contentResolver.openOutputStream(targetUri)?.use { stream ->
            stream.write(pdfBytes)
            stream.flush()
        } ?: error("Unable to open output stream for selected file")
        pdfBytes.size
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()

        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                    current = StringBuilder()
                }
                if (paint.measureText(word) <= maxWidth) {
                    current.append(word)
                } else {
                    // Break long continuous hashes/tokens by character width
                    var chunk = StringBuilder()
                    word.forEach { ch ->
                        val next = "$chunk$ch"
                        if (paint.measureText(next) <= maxWidth) {
                            chunk.append(ch)
                        } else {
                            if (chunk.isNotEmpty()) lines.add(chunk.toString())
                            chunk = StringBuilder(ch.toString())
                        }
                    }
                    if (chunk.isNotEmpty()) current = chunk
                }
            }
        }
        if (current.isNotEmpty()) {
            lines.add(current.toString())
        }
        return lines.ifEmpty { listOf(text) }
    }

    private fun truncateToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 3 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end.coerceAtLeast(1)) + "…"
    }
}
