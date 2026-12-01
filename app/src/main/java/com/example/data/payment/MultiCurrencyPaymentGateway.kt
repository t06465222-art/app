package com.example.data.payment

import com.example.model.PaymentMethodType
import com.example.model.SupportedCurrency
import java.util.UUID

/**
 * Relief payment routing contract supporting:
 * 1. One-Click In-App Relief Wallet -> Admin Charity Wallet Pool (0% fee)
 * 2. Direct Admin Bank Account Transfer
 */
data class FeeTransparencyBreakdown(
    val currency: SupportedCurrency,
    val baseGiftLocal: Double,
    val transferFeeLocal: Double,
    val fxConversionFeeLocal: Double,
    val donorCoversFee: Boolean,
    val totalTransferredLocal: Double,
    val netToAdminLocal: Double,
    val fxRateFromUsd: Double,
    val netSettledUsd: Double
)

data class DirectTransferEnvelope(
    val idempotencyKey: String,
    val campaignId: String,
    val currencyCode: String,
    val localeCountry: String,
    val destinationType: PaymentMethodType,
    val destinationIdentifier: String,
    val feeBreakdown: FeeTransparencyBreakdown
)

object MultiCurrencyPaymentGateway {

    private const val WALLET_NETWORK_FEE_PERCENT = 0.0
    private const val BANK_TRANSFER_FEE_PERCENT = 0.005 // 0.5% standard bank wire/clearing estimate

    fun computeFeeBreakdown(
        currency: SupportedCurrency,
        baseAmountLocal: Double,
        rateFromUsd: Double,
        paymentMethod: PaymentMethodType,
        donorCoversFee: Boolean
    ): FeeTransparencyBreakdown {
        val safeAmount = baseAmountLocal.coerceAtLeast(0.0)
        val safeRate = rateFromUsd.coerceAtLeast(0.0001)

        val estimatedTransferFee = when (paymentMethod) {
            PaymentMethodType.IN_APP_WALLET -> safeAmount * WALLET_NETWORK_FEE_PERCENT
            PaymentMethodType.ADMIN_BANK_ACCOUNT -> safeAmount * BANK_TRANSFER_FEE_PERCENT
        }

        val totalTransferred = if (donorCoversFee) safeAmount + estimatedTransferFee else safeAmount
        val netToAdminLocal = if (donorCoversFee) safeAmount else (safeAmount - estimatedTransferFee).coerceAtLeast(0.0)
        val netSettledUsd = netToAdminLocal / safeRate

        return FeeTransparencyBreakdown(
            currency = currency,
            baseGiftLocal = safeAmount,
            transferFeeLocal = estimatedTransferFee,
            fxConversionFeeLocal = 0.0,
            donorCoversFee = donorCoversFee,
            totalTransferredLocal = totalTransferred,
            netToAdminLocal = netToAdminLocal,
            fxRateFromUsd = safeRate,
            netSettledUsd = netSettledUsd
        )
    }

    fun createDirectTransferEnvelope(
        campaignId: String,
        localeCountry: String,
        paymentMethod: PaymentMethodType,
        destinationIdentifier: String,
        breakdown: FeeTransparencyBreakdown
    ): DirectTransferEnvelope {
        return DirectTransferEnvelope(
            idempotencyKey = "tx_${UUID.randomUUID()}",
            campaignId = campaignId,
            currencyCode = breakdown.currency.code,
            localeCountry = localeCountry,
            destinationType = paymentMethod,
            destinationIdentifier = destinationIdentifier,
            feeBreakdown = breakdown
        )
    }
}
