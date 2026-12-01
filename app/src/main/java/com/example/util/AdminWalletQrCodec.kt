package com.example.util

import com.example.model.DonorPreferences
import com.example.model.SupportedCurrency
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

data class QrMatrix(
    val size: Int,
    val modules: BooleanArray
) {
    fun isDark(x: Int, y: Int): Boolean {
        if (x !in 0 until size || y !in 0 until size) return false
        return modules[y * size + x]
    }
}

data class ParsedAdminQrPayload(
    val walletAddress: String,
    val accountTitle: String,
    val bankName: String,
    val accountNumber: String,
    val currencyCode: String,
    val amount: Double?,
    val campaignId: String?
)

object AdminWalletQrCodec {

    private const val SCHEME = "quietrelief"
    private const val HOST = "transfer"

    fun buildPaymentUri(
        preferences: DonorPreferences,
        currency: SupportedCurrency,
        amountLocal: Double?,
        campaignId: String?
    ): String {
        val params = linkedMapOf(
            "wallet" to preferences.adminWalletId.trim(),
            "org" to preferences.adminAccountTitle.trim(),
            "bank" to preferences.adminBankName.trim(),
            "account" to preferences.adminAccountNumber.trim(),
            "currency" to currency.code
        )
        if (amountLocal != null && amountLocal > 0.0) {
            val formatted = if (currency.fractionDigits == 0) {
                String.format(Locale.US, "%.0f", amountLocal)
            } else {
                String.format(Locale.US, "%.2f", amountLocal)
            }
            params["amount"] = formatted
        }
        if (!campaignId.isNullOrBlank()) {
            params["campaign"] = campaignId.trim()
        }
        val queryString = params.entries.joinToString("&") { (key, value) ->
            "${encode(key)}=${encode(value)}"
        }
        return "$SCHEME://$HOST?$queryString"
    }

    fun parsePaymentUri(rawUri: String): ParsedAdminQrPayload? {
        val trimmed = rawUri.trim()
        val prefix = "$SCHEME://$HOST?"
        if (!trimmed.startsWith(prefix)) return null

        val query = trimmed.removePrefix(prefix)
        if (query.isBlank()) return null

        val map = mutableMapOf<String, String>()
        query.split("&").forEach { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val key = decode(pair.substring(0, idx))
                val value = decode(pair.substring(idx + 1))
                map[key] = value
            }
        }

        val wallet = map["wallet"]?.takeIf { it.isNotBlank() } ?: return null
        val account = map["account"]?.takeIf { it.isNotBlank() } ?: return null
        return ParsedAdminQrPayload(
            walletAddress = wallet,
            accountTitle = map["org"].orEmpty().ifBlank { "Quiet Relief Admin Trust" },
            bankName = map["bank"].orEmpty().ifBlank { "International Relief Clearing Bank" },
            accountNumber = account,
            currencyCode = map["currency"].orEmpty().ifBlank { SupportedCurrency.USD.code },
            amount = map["amount"]?.toDoubleOrNull()?.takeIf { it > 0.0 },
            campaignId = map["campaign"]?.takeIf { it.isNotBlank() }
        )
    }

    fun encodeQrMatrix(content: String, preferredSize: Int = 256): QrMatrix {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(
            content,
            BarcodeFormat.QR_CODE,
            preferredSize,
            preferredSize,
            hints
        )
        val width = matrix.width
        val height = matrix.height
        val size = minOf(width, height)
        val modules = BooleanArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                modules[y * size + x] = matrix.get(x, y)
            }
        }
        return QrMatrix(size = size, modules = modules)
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
    private fun decode(value: String): String = URLDecoder.decode(value, "UTF-8")
}
