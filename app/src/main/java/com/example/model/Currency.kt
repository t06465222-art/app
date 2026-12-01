package com.example.model

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.roundToLong

enum class SupportedCurrency(
    val code: String,
    val symbol: String,
    val displayName: String,
    val regionTag: String,
    val fractionDigits: Int,
    val defaultPresetAmounts: List<Int>,
    val fallbackRateFromUsd: Double
) {
    USD("USD", "$", "US Dollar", "US", 2, listOf(25, 50, 120, 250), 1.0),
    EUR("EUR", "€", "Euro", "EU", 2, listOf(20, 50, 100, 250), 0.945),
    GBP("GBP", "£", "British Pound", "GB", 2, listOf(20, 45, 90, 200), 0.792),
    PKR("PKR", "Rs ", "Pakistani Rupee", "PK", 0, listOf(5000, 10000, 25000, 50000), 278.5),
    INR("INR", "₹", "Indian Rupee", "IN", 0, listOf(1500, 3500, 7500, 15000), 84.4),
    AED("AED", "AED ", "UAE Dirham", "AE", 2, listOf(100, 200, 450, 900), 3.6725),
    SAR("SAR", "SAR ", "Saudi Riyal", "SA", 2, listOf(100, 200, 450, 900), 3.75),
    CAD("CAD", "CA$", "Canadian Dollar", "CA", 2, listOf(30, 65, 150, 300), 1.398),
    AUD("AUD", "A$", "Australian Dollar", "AU", 2, listOf(35, 75, 160, 350), 1.535),
    SGD("SGD", "S$", "Singapore Dollar", "SG", 2, listOf(30, 70, 150, 320), 1.342),
    CHF("CHF", "CHF ", "Swiss Franc", "CH", 2, listOf(25, 50, 100, 250), 0.884),
    JPY("JPY", "¥", "Japanese Yen", "JP", 0, listOf(3000, 7500, 15000, 35000), 153.8);

    fun formatNative(amount: Double, showDecimals: Boolean = true): String {
        val decimals = if (showDecimals) fractionDigits else 0
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        val rounded = if (decimals == 0) amount.roundToLong().toDouble() else amount
        return "$symbol${formatter.format(rounded)}"
    }

    fun formatFromUsd(amountUsd: Double, rateFromUsd: Double, showDecimals: Boolean = false): String {
        val converted = amountUsd * rateFromUsd
        return formatNative(converted, showDecimals = showDecimals)
    }

    companion object {
        fun fromCode(code: String): SupportedCurrency {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: USD
        }

        fun detectFromDeviceLocale(locale: Locale = Locale.getDefault()): SupportedCurrency {
            val detectedCode = try {
                Currency.getInstance(locale).currencyCode
            } catch (_: Exception) {
                "USD"
            }
            return entries.firstOrNull { it.code.equals(detectedCode, ignoreCase = true) }
                ?: when (locale.country.uppercase(Locale.US)) {
                    "PK" -> PKR
                    "IN" -> INR
                    "AE" -> AED
                    "SA" -> SAR
                    "GB", "UK" -> GBP
                    "CA" -> CAD
                    "AU" -> AUD
                    "SG" -> SGD
                    "CH" -> CHF
                    "JP" -> JPY
                    "DE", "FR", "IT", "ES", "NL", "BE", "AT", "IE", "PT", "FI" -> EUR
                    else -> USD
                }
        }
    }
}
