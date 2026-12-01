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
import com.example.model.AnnualGivingSummary
import com.example.model.SupportedCurrency
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedAnnualPdf(
    val year: Int,
    val fileName: String,
    val contentUri: Uri,
    val shareableUri: Uri,
    val savedToDownloads: Boolean,
    val sizeBytes: Int
)

object AnnualSummaryPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun suggestedFileName(year: Int): String = "QuietRelief_Annual_Summary_$year.pdf"

    fun renderPdfBytes(
        summary: AnnualGivingSummary,
        donorName: String,
        organizationName: String
    ): ByteArray {
        val document = PdfDocument()
        val deepPine = Color.rgb(27, 67, 50)
        val warmPaper = Color.rgb(248, 246, 241)
        val cardSurface = Color.rgb(255, 255, 255)
        val mutedPanel = Color.rgb(239, 243, 240)
        val borderColor = Color.rgb(212, 222, 216)
        val textPrimary = Color.rgb(20, 32, 27)
        val textSecondary = Color.rgb(79, 98, 89)
        val accentEmerald = Color.rgb(21, 128, 84)

        val bgPaint = Paint().apply { color = warmPaper }
        val headerPaint = Paint().apply { color = deepPine }
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardSurface }
        val mutedFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedPanel }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 21f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(214, 232, 222)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentEmerald
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 10.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        val contentWidth = PAGE_WIDTH - MARGIN * 2f
        val generatedDate = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
        val rowDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        // Banner on page 1
        val headerHeight = 104f
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerHeight, headerPaint)
        canvas.drawText("Quiet Relief · ${summary.year} Annual Giving Statement", MARGIN, 38f, titlePaint)
        canvas.drawText("Official Tax & Humanitarian Impact Summary · $organizationName", MARGIN, 58f, subtitlePaint)
        canvas.drawText("Donor: ${donorName.ifBlank { "Verified Donor" }}  ·  Generated: $generatedDate", MARGIN, 80f, subtitlePaint)

        var cursorY = headerHeight + 20f

        // 1. Annual Totals Summary Card
        val totalsHeight = 122f
        val totalsRect = RectF(MARGIN, cursorY, MARGIN + contentWidth, cursorY + totalsHeight)
        canvas.drawRoundRect(totalsRect, 12f, 12f, cardFillPaint)
        canvas.drawRoundRect(totalsRect, 12f, 12f, cardBorderPaint)

        var innerY = cursorY + 22f
        canvas.drawText("ANNUAL CONTRIBUTION SUMMARY (${summary.year})", MARGIN + 14f, innerY, sectionLabelPaint)
        innerY += 22f
        val displayTotal = "${summary.displayCurrency.formatNative(summary.totalDisplayCurrency, showDecimals = true)} ${summary.displayCurrency.code}"
        val usdTotal = "${SupportedCurrency.USD.formatNative(summary.totalUsd, showDecimals = true)} USD"
        canvas.drawText("Total Settled: $displayTotal ($usdTotal)", MARGIN + 14f, innerY, headingPaint)
        innerY += 20f
        canvas.drawText("Verified Transfers: ${summary.totalGifts}  ·  Direct Field Units Funded: ${summary.totalUnitsFunded}", MARGIN + 14f, innerY, bodyPaint)
        innerY += 18f
        canvas.drawText(
            "Impact Eq.: ${summary.totalMealsEquivalent} meals · ${summary.totalWidowRationsEquivalent} widow rations · ${summary.totalMedicalKitsEquivalent} medical kits · ${summary.totalSchoolTermsEquivalent} school terms",
            MARGIN + 14f,
            innerY,
            labelPaint
        )
        cursorY += totalsHeight + 14f

        // 2. Category Breakdown Card
        val breakdownRows = summary.categoryBreakdowns
        val catHeight = if (breakdownRows.isEmpty()) 64f else 52f + breakdownRows.size * 22f
        val catRect = RectF(MARGIN, cursorY, MARGIN + contentWidth, cursorY + catHeight)
        canvas.drawRoundRect(catRect, 12f, 12f, mutedFillPaint)
        canvas.drawRoundRect(catRect, 12f, 12f, cardBorderPaint)

        innerY = cursorY + 22f
        canvas.drawText("CAUSE CATEGORY BREAKDOWN", MARGIN + 14f, innerY, sectionLabelPaint)
        innerY += 20f
        if (breakdownRows.isEmpty()) {
            canvas.drawText("No completed transfers recorded for ${summary.year}.", MARGIN + 14f, innerY, bodyPaint)
        } else {
            breakdownRows.forEach { cat ->
                canvas.drawText("${cat.categoryLabel} (${cat.giftCount} gifts · ${cat.totalUnits} units)", MARGIN + 14f, innerY, bodyPaint)
                val amtStr = "${SupportedCurrency.USD.formatNative(cat.totalUsd, showDecimals = true)} USD"
                val w = monoPaint.measureText(amtStr)
                canvas.drawText(amtStr, MARGIN + contentWidth - 14f - w, innerY, monoPaint)
                innerY += 22f
            }
        }
        cursorY += catHeight + 16f

        // 3. Itemized Verified Ledger Entries (multi-page capable)
        canvas.drawText("ITEMIZED VERIFIED TRANSFERS (${summary.donations.size})", MARGIN, cursorY + 12f, sectionLabelPaint)
        cursorY += 24f

        if (summary.donations.isEmpty()) {
            canvas.drawText("Record a direct transfer in ${summary.year} to include itemized tax receipts.", MARGIN, cursorY + 12f, labelPaint)
        } else {
            summary.donations.forEach { record ->
                if (cursorY > PAGE_HEIGHT - 84f) {
                    canvas.drawText("Page $pageNumber · Quiet Relief Annual Giving Statement (${summary.year})", MARGIN, PAGE_HEIGHT - 22f, labelPaint)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)
                    cursorY = MARGIN + 12f
                    canvas.drawText("ITEMIZED VERIFIED TRANSFERS (CONTINUED · ${summary.year})", MARGIN, cursorY, sectionLabelPaint)
                    cursorY += 18f
                }

                val rowHeight = 46f
                val rowRect = RectF(MARGIN, cursorY, MARGIN + contentWidth, cursorY + rowHeight)
                canvas.drawRoundRect(rowRect, 8f, 8f, cardFillPaint)
                canvas.drawRoundRect(rowRect, 8f, 8f, cardBorderPaint)

                val dateStr = rowDateFormat.format(Date(record.timestampMillis))
                val title = truncateToWidth("${record.campaignTitle} ($dateStr)", bodyPaint, contentWidth * 0.65f)
                canvas.drawText(title, MARGIN + 12f, cursorY + 18f, bodyPaint)

                val amountText = "${record.originalCurrency.formatNative(record.originalAmount)} ${record.originalCurrency.code} (${SupportedCurrency.USD.formatNative(record.settledUsd)} USD)"
                val amtWidth = monoPaint.measureText(amountText)
                canvas.drawText(amountText, MARGIN + contentWidth - 12f - amtWidth, cursorY + 18f, monoPaint)

                val metaText = "${record.id} · ${record.paymentMethodLabel} · +${record.unitsFunded} ${record.unitLabel} · SHA ${record.verificationHash.take(10)}"
                canvas.drawText(truncateToWidth(metaText, labelPaint, contentWidth - 24f), MARGIN + 12f, cursorY + 35f, labelPaint)

                cursorY += rowHeight + 8f
            }
        }

        canvas.drawText(
            "Page $pageNumber · Quiet Relief Direct Humanitarian Settlement Ledger · Verified Audit Record",
            MARGIN,
            PAGE_HEIGHT - 22f,
            labelPaint
        )
        document.finishPage(page)

        val out = ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return out.toByteArray()
    }

    fun saveAnnualPdf(
        context: Context,
        summary: AnnualGivingSummary,
        donorName: String,
        organizationName: String
    ): Result<SavedAnnualPdf> = runCatching {
        val fileName = suggestedFileName(summary.year)
        val pdfBytes = renderPdfBytes(summary, donorName, organizationName)

        val cacheDir = File(context.cacheDir, "annual_statements").apply {
            if (!exists()) mkdirs()
        }
        val cacheFile = File(cacheDir, fileName)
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
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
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
                    resolver.update(
                        inserted,
                        ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
                        null,
                        null
                    )
                    savedDownloadsUri = inserted
                    savedToDownloads = true
                } catch (e: Exception) {
                    resolver.delete(inserted, null, null)
                    throw e
                }
            }
        }

        SavedAnnualPdf(
            year = summary.year,
            fileName = fileName,
            contentUri = savedDownloadsUri ?: shareableUri,
            shareableUri = shareableUri,
            savedToDownloads = savedToDownloads,
            sizeBytes = pdfBytes.size
        )
    }

    fun writePdfToUri(
        context: Context,
        targetUri: Uri,
        summary: AnnualGivingSummary,
        donorName: String,
        organizationName: String
    ): Result<Int> = runCatching {
        val pdfBytes = renderPdfBytes(summary, donorName, organizationName)
        context.contentResolver.openOutputStream(targetUri)?.use { stream ->
            stream.write(pdfBytes)
            stream.flush()
        } ?: error("Unable to open output stream for selected file")
        pdfBytes.size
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
