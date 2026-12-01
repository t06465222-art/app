package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AdminPayoutRecord
import com.example.model.Campaign
import com.example.model.CampaignCategory
import com.example.model.DonationFrequency
import com.example.model.DonationRecord
import com.example.model.ImpactEvent
import com.example.model.PakistaniPayoutChannel
import com.example.model.SupportedCurrency
import com.example.model.SyncStatus
import com.example.model.UrgencyLevel

@Entity(tableName = "campaigns")
data class CampaignEntity(
    @PrimaryKey val id: String,
    val title: String,
    val region: String,
    val country: String,
    val partnerName: String,
    val categoryName: String,
    val summary: String,
    val fullBrief: String,
    val imageKey: String,
    val goalUsd: Double,
    val raisedUsd: Double,
    val unitCostUsd: Double,
    val unitLabel: String,
    val unitsDelivered: Int,
    val totalUnitsTarget: Int,
    val urgencyName: String,
    val verifiedAuditCode: String,
    val activeDonorsCount: Int
) {
    fun toDomain(): Campaign {
        val cat = CampaignCategory.entries.firstOrNull { it.name == categoryName } ?: CampaignCategory.WIDOW_RATION
        val urg = UrgencyLevel.entries.firstOrNull { it.name == urgencyName } ?: UrgencyLevel.ACTIVE
        return Campaign(
            id = id,
            title = title,
            region = region,
            country = country,
            partnerName = partnerName,
            category = cat,
            summary = summary,
            fullBrief = fullBrief,
            imageKey = imageKey,
            goalUsd = goalUsd,
            raisedUsd = raisedUsd,
            unitCostUsd = unitCostUsd,
            unitLabel = unitLabel,
            unitsDelivered = unitsDelivered,
            totalUnitsTarget = totalUnitsTarget,
            urgencyLevel = urg,
            verifiedAuditCode = verifiedAuditCode,
            activeDonorsCount = activeDonorsCount
        )
    }
}

@Entity(tableName = "donations")
data class DonationEntity(
    @PrimaryKey val id: String,
    val campaignId: String,
    val campaignTitle: String,
    val originalCurrencyCode: String,
    val originalAmount: Double,
    val operationalTipOriginal: Double,
    val fxRateToUsd: Double,
    val settledUsd: Double,
    val unitsFunded: Int,
    val unitLabel: String,
    val frequencyName: String,
    val paymentMethodLabel: String,
    val maskedLastFour: String,
    val isQuietAnonymous: Boolean,
    val dedicationNote: String,
    val verificationHash: String,
    val status: String,
    val timestampMillis: Long,
    val isPaused: Boolean,
    val syncStatusName: String = SyncStatus.SYNCED.name
) {
    fun toDomain(): DonationRecord {
        val freq = DonationFrequency.entries.firstOrNull { it.name == frequencyName }
            ?: DonationFrequency.ONE_TIME
        val sync = SyncStatus.entries.firstOrNull { it.name == syncStatusName } ?: SyncStatus.SYNCED
        return DonationRecord(
            id = id,
            campaignId = campaignId,
            campaignTitle = campaignTitle,
            originalCurrency = SupportedCurrency.fromCode(originalCurrencyCode),
            originalAmount = originalAmount,
            operationalTipOriginal = operationalTipOriginal,
            fxRateToUsd = fxRateToUsd,
            settledUsd = settledUsd,
            unitsFunded = unitsFunded,
            unitLabel = unitLabel,
            frequency = freq,
            paymentMethodLabel = paymentMethodLabel,
            maskedLastFour = maskedLastFour,
            isQuietAnonymous = isQuietAnonymous,
            dedicationNote = dedicationNote,
            verificationHash = verificationHash,
            status = status,
            timestampMillis = timestampMillis,
            isPaused = isPaused,
            syncStatus = sync
        )
    }
}

@Entity(tableName = "impact_events")
data class ImpactEventEntity(
    @PrimaryKey val id: String,
    val campaignId: String,
    val campaignTitle: String,
    val region: String,
    val categoryName: String,
    val milestoneTitle: String,
    val details: String,
    val unitsDelta: Int,
    val unitLabel: String,
    val usdEquivalent: Double,
    val verificationSource: String,
    val timestampMillis: Long
) {
    fun toDomain(): ImpactEvent {
        val cat = CampaignCategory.entries.firstOrNull { it.name == categoryName } ?: CampaignCategory.WATER
        return ImpactEvent(
            id = id,
            campaignId = campaignId,
            campaignTitle = campaignTitle,
            region = region,
            category = cat,
            milestoneTitle = milestoneTitle,
            details = details,
            unitsDelta = unitsDelta,
            unitLabel = unitLabel,
            usdEquivalent = usdEquivalent,
            verificationSource = verificationSource,
            timestampMillis = timestampMillis
        )
    }
}

@Entity(tableName = "fx_rates")
data class FxRateEntity(
    @PrimaryKey val currencyCode: String,
    val rateFromUsd: Double,
    val dateLabel: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "wallet_accounts")
data class WalletAccountEntity(
    @PrimaryKey val id: String,
    val balanceUsd: Double,
    val updatedAtMillis: Long
)

@Entity(tableName = "admin_payouts")
data class AdminPayoutEntity(
    @PrimaryKey val id: String,
    val amountUsd: Double,
    val displayCurrencyCode: String,
    val amountDisplayCurrency: Double,
    val amountPkr: Double = amountUsd * SupportedCurrency.PKR.fallbackRateFromUsd,
    val payoutChannelName: String = PakistaniPayoutChannel.JAZZCASH.name,
    val settlementRail: String = PakistaniPayoutChannel.JAZZCASH.settlementRailName,
    val raastTraceId: String = "RAAST-SYNC-0001",
    val destinationAccountTitle: String,
    val destinationBankName: String,
    val destinationAccountNumber: String,
    val verificationHash: String,
    val timestampMillis: Long,
    val syncStatusName: String = SyncStatus.SYNCED.name
) {
    fun toDomain(): AdminPayoutRecord {
        val channel = PakistaniPayoutChannel.entries.firstOrNull { it.name == payoutChannelName }
            ?: PakistaniPayoutChannel.JAZZCASH
        val sync = SyncStatus.entries.firstOrNull { it.name == syncStatusName } ?: SyncStatus.SYNCED
        return AdminPayoutRecord(
            id = id,
            amountUsd = amountUsd,
            displayCurrency = SupportedCurrency.fromCode(displayCurrencyCode),
            amountDisplayCurrency = amountDisplayCurrency,
            amountPkr = amountPkr,
            payoutChannel = channel,
            settlementRail = settlementRail,
            raastTraceId = raastTraceId,
            destinationAccountTitle = destinationAccountTitle,
            destinationBankName = destinationBankName,
            destinationAccountNumber = destinationAccountNumber,
            verificationHash = verificationHash,
            timestampMillis = timestampMillis,
            syncStatus = sync
        )
    }
}
