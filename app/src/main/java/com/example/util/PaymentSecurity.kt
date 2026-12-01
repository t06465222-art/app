package com.example.util

import java.security.MessageDigest
import java.util.Calendar

object PaymentSecurity {

    enum class CardBrand(val label: String) {
        VISA("Visa"),
        MASTERCARD("Mastercard"),
        AMEX("American Express"),
        DISCOVER("Discover"),
        CARD("Card")
    }

    fun sanitizeDigits(input: String): String = input.filter { it.isDigit() }

    fun detectCardBrand(digitsOnly: String): CardBrand {
        return when {
            digitsOnly.startsWith("4") -> CardBrand.VISA
            digitsOnly.startsWith("5") || digitsOnly.startsWith("2") -> CardBrand.MASTERCARD
            digitsOnly.startsWith("34") || digitsOnly.startsWith("37") -> CardBrand.AMEX
            digitsOnly.startsWith("6") -> CardBrand.DISCOVER
            else -> CardBrand.CARD
        }
    }

    fun isValidLuhn(rawNumber: String): Boolean {
        val digits = sanitizeDigits(rawNumber)
        if (digits.length !in 13..19) return false
        var sum = 0
        var alternate = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i].digitToInt()
            if (alternate) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            alternate = !alternate
        }
        return sum % 10 == 0
    }

    fun isValidExpiry(rawMmYy: String): Boolean {
        val digits = sanitizeDigits(rawMmYy)
        if (digits.length != 4) return false
        val month = digits.substring(0, 2).toIntOrNull() ?: return false
        val yearTwoDigits = digits.substring(2, 4).toIntOrNull() ?: return false
        if (month !in 1..12) return false

        val cal = Calendar.getInstance()
        val currentYear = cal.get(Calendar.YEAR) % 100
        val currentMonth = cal.get(Calendar.MONTH) + 1
        return yearTwoDigits > currentYear || (yearTwoDigits == currentYear && month >= currentMonth)
    }

    fun isValidCvc(rawCvc: String, brand: CardBrand): Boolean {
        val digits = sanitizeDigits(rawCvc)
        return if (brand == CardBrand.AMEX) digits.length == 4 else digits.length in 3..4
    }

    fun isValidBankAccountOrIban(input: String): Boolean {
        val cleaned = input.replace(" ", "").replace("-", "").trim().uppercase()
        if (cleaned.length !in 6..34) return false
        return cleaned.all { it.isLetterOrDigit() }
    }

    fun isValidPakistaniMobileNumber(input: String): Boolean {
        val cleaned = input.replace(" ", "").replace("-", "").trim()
        val normalized = when {
            cleaned.startsWith("+92") && cleaned.length == 13 -> "0" + cleaned.drop(3)
            cleaned.startsWith("92") && cleaned.length == 12 -> "0" + cleaned.drop(2)
            else -> cleaned
        }
        return normalized.length == 11 && normalized.startsWith("03") && normalized.all { it.isDigit() }
    }

    fun isValidPakistaniIban(input: String): Boolean {
        val cleaned = input.replace(" ", "").replace("-", "").trim().uppercase()
        return cleaned.length == 24 &&
            cleaned.startsWith("PK") &&
            cleaned.substring(2, 4).all { it.isDigit() } &&
            cleaned.substring(4, 8).all { it.isLetter() } &&
            cleaned.substring(8).all { it.isLetterOrDigit() }
    }

    fun isValidPakistaniPayoutDestination(isMobileWallet: Boolean, isPakistanBank: Boolean, input: String): Boolean {
        val trimmed = input.trim()
        return when {
            isMobileWallet -> isValidPakistaniMobileNumber(trimmed) || isValidPakistaniIban(trimmed)
            isPakistanBank -> isValidPakistaniIban(trimmed) || isValidBankAccountOrIban(trimmed)
            else -> isValidBankAccountOrIban(trimmed)
        }
    }

    fun generateRaastTraceId(payoutId: String, timestampMillis: Long): String {
        val suffix = (timestampMillis % 1_000_000L).toString().padStart(6, '0')
        val cleanId = payoutId.replace("PAY-", "").take(4).uppercase()
        return "RAAST-$cleanId-$suffix"
    }

    fun isValidTransferReference(input: String): Boolean {
        val cleaned = input.trim()
        return cleaned.length in 4..48 && cleaned.all { it.isLetterOrDigit() || it == '-' || it == '_' || it == '.' }
    }

    fun formatCardNumberInput(digits: String): String {
        return sanitizeDigits(digits).take(16).chunked(4).joinToString(" ")
    }

    fun formatExpiryInput(digits: String): String {
        val clean = sanitizeDigits(digits).take(4)
        return if (clean.length > 2) "${clean.substring(0, 2)}/${clean.substring(2)}" else clean
    }

    fun generateReceiptHash(
        donationId: String,
        campaignId: String,
        currencyCode: String,
        settledUsd: Double,
        timestampMillis: Long
    ): String {
        val payload = "$donationId|$campaignId|$currencyCode|%.2f|$timestampMillis".format(settledUsd)
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24).uppercase()
    }
}
