package com.example.model

import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

enum class CampaignCategory(val label: String) {
    ALL("All"),
    WIDOW_RATION("Widow Ration"),
    GIRLS_SUPPORT("Girls Support"),
    SCHOOL_FEES("School Fees"),
    MEDICAL("Medical & Meals"),
    WATER("Water & Aid")
}

enum class CampaignCauseFilter(val label: String) {
    ALL("All Causes"),
    EDUCATION("Education"),
    MEDICAL("Medical"),
    RELIEF("Relief"),
    WIDOW_RATION("Widow Ration"),
    GIRLS_SUPPORT("Girls Support"),
    SCHOOL_FEES("School Fees"),
    WATER("Water & Aid")
}

enum class CampaignSortOption(val label: String) {
    PRIORITY("Priority"),
    MOST_FUNDED("Most Funded"),
    NEAREST_GOAL("Nearest Goal"),
    LOWEST_UNIT_COST("Lowest Unit Cost")
}

enum class UrgencyLevel(val label: String) {
    CRITICAL("Urgent Appeal"),
    ACTIVE("Active Relief"),
    SUSTAINED("Sustained Program")
}

enum class DonationFrequency(val label: String) {
    ONE_TIME("One-Time Gift"),
    MONTHLY("Monthly Sustainer")
}

enum class PaymentMethodType(val label: String, val subtitle: String) {
    IN_APP_WALLET("In-App Wallet", "One-click instant transfer to Admin Relief Wallet"),
    ADMIN_BANK_ACCOUNT("Admin Account", "Direct bank transfer to Relief Admin Account")
}

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class SyncStatus(val label: String) {
    SYNCED("Cloud Synced"),
    PENDING_SYNC("Pending Sync")
}

enum class PayoutRailType(val label: String) {
    MOBILE_WALLET("Pakistani Mobile Wallet"),
    PAKISTAN_BANK("Pakistani Bank (Raast / 1Link)"),
    INTERNATIONAL_BANK("International Bank")
}

enum class PakistaniPayoutChannel(
    val shortLabel: String,
    val institutionName: String,
    val railType: PayoutRailType,
    val sampleAccountNumber: String,
    val settlementRailName: String
) {
    JAZZCASH(
        shortLabel = "JazzCash",
        institutionName = "JazzCash Mobile Wallet",
        railType = PayoutRailType.MOBILE_WALLET,
        sampleAccountNumber = "03001234567",
        settlementRailName = "JazzCash Raast Instant"
    ),
    EASYPAISA(
        shortLabel = "EasyPaisa",
        institutionName = "EasyPaisa Mobile Wallet",
        railType = PayoutRailType.MOBILE_WALLET,
        sampleAccountNumber = "03451234567",
        settlementRailName = "EasyPaisa Raast Instant"
    ),
    SADAPAY(
        shortLabel = "SadaPay",
        institutionName = "SadaPay Wallet",
        railType = PayoutRailType.MOBILE_WALLET,
        sampleAccountNumber = "03121234567",
        settlementRailName = "SBP EMI Raast Instant"
    ),
    NAYAPAY(
        shortLabel = "NayaPay",
        institutionName = "NayaPay Wallet",
        railType = PayoutRailType.MOBILE_WALLET,
        sampleAccountNumber = "03331234567",
        settlementRailName = "SBP EMI Raast Instant"
    ),
    MEEZAN_BANK(
        shortLabel = "Meezan",
        institutionName = "Meezan Bank Ltd",
        railType = PayoutRailType.PAKISTAN_BANK,
        sampleAccountNumber = "PK36MEZN0002810104829112",
        settlementRailName = "SBP Raast / 1Link IBFT"
    ),
    HBL(
        shortLabel = "HBL",
        institutionName = "Habib Bank Limited (HBL)",
        railType = PayoutRailType.PAKISTAN_BANK,
        sampleAccountNumber = "PK42HABB0007900148291003",
        settlementRailName = "SBP Raast / 1Link IBFT"
    ),
    UBL(
        shortLabel = "UBL",
        institutionName = "United Bank Limited (UBL)",
        railType = PayoutRailType.PAKISTAN_BANK,
        sampleAccountNumber = "PK18UNIL0109000284719201",
        settlementRailName = "SBP Raast / 1Link IBFT"
    ),
    MCB(
        shortLabel = "MCB",
        institutionName = "MCB Bank Limited",
        railType = PayoutRailType.PAKISTAN_BANK,
        sampleAccountNumber = "PK64MUCB0018293019284712",
        settlementRailName = "SBP Raast / 1Link IBFT"
    ),
    BANK_ALFALAH(
        shortLabel = "Alfalah",
        institutionName = "Bank Alfalah Limited",
        railType = PayoutRailType.PAKISTAN_BANK,
        sampleAccountNumber = "PK55ALFH0028100492817263",
        settlementRailName = "SBP Raast / 1Link IBFT"
    ),
    ALLIED_BANK(
        shortLabel = "ABL",
        institutionName = "Allied Bank Limited (ABL)",
        railType = PayoutRailType.PAKISTAN_BANK,
        sampleAccountNumber = "PK71ABPA0010048291028471",
        settlementRailName = "SBP Raast / 1Link IBFT"
    ),
    FAYSAL_BANK(
        shortLabel = "Faysal",
        institutionName = "Faysal Bank Limited",
        railType = PayoutRailType.PAKISTAN_BANK,
        sampleAccountNumber = "PK29FAYS0001829301928401",
        settlementRailName = "SBP Raast / 1Link IBFT"
    ),
    INTL_BANK(
        shortLabel = "Intl Bank",
        institutionName = "International Relief Clearing Bank",
        railType = PayoutRailType.INTERNATIONAL_BANK,
        sampleAccountNumber = "INTL-ACCT-4820-9914",
        settlementRailName = "SWIFT / Wire Clearing"
    )
}

data class CampaignMilestone(
    val percent: Int,
    val title: String,
    val isReached: Boolean
)

data class TangibleImpactTranslation(
    val primaryUnits: Int,
    val primaryUnitLabel: String,
    val mealsProvided: Int,
    val medicalKits: Int,
    val widowRations: Int,
    val schoolFeeTerms: Int
)

object ImpactTranslator {
    private const val MEAL_COST_USD = 1.50
    private const val MEDICAL_KIT_COST_USD = 25.0
    private const val WIDOW_RATION_COST_USD = 32.0
    private const val SCHOOL_FEE_TERM_USD = 40.0

    fun translate(usdAmount: Double, campaign: Campaign): TangibleImpactTranslation {
        val safeUsd = usdAmount.coerceAtLeast(0.0)
        val primaryUnits = if (safeUsd < 1.0) 0 else max(1, (safeUsd / campaign.unitCostUsd).roundToInt())
        return TangibleImpactTranslation(
            primaryUnits = primaryUnits,
            primaryUnitLabel = campaign.unitLabel,
            mealsProvided = (safeUsd / MEAL_COST_USD).toInt(),
            medicalKits = (safeUsd / MEDICAL_KIT_COST_USD).toInt(),
            widowRations = (safeUsd / WIDOW_RATION_COST_USD).toInt(),
            schoolFeeTerms = (safeUsd / SCHOOL_FEE_TERM_USD).toInt()
        )
    }
}

data class Campaign(
    val id: String,
    val title: String,
    val region: String,
    val country: String,
    val partnerName: String,
    val category: CampaignCategory,
    val summary: String,
    val fullBrief: String,
    val imageKey: String,
    val goalUsd: Double,
    val raisedUsd: Double,
    val unitCostUsd: Double,
    val unitLabel: String,
    val unitsDelivered: Int,
    val totalUnitsTarget: Int,
    val urgencyLevel: UrgencyLevel,
    val verifiedAuditCode: String,
    val activeDonorsCount: Int
) {
    val progressFraction: Float
        get() = if (goalUsd <= 0.0) 0f else (raisedUsd / goalUsd).toFloat().coerceIn(0f, 1f)

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)

    val isGoalReached: Boolean
        get() = goalUsd > 0.0 && raisedUsd >= goalUsd

    val milestones: List<CampaignMilestone>
        get() = listOf(
            CampaignMilestone(25, "Initial Dispatch", progressPercent >= 25),
            CampaignMilestone(50, "Halfway Sustained", progressPercent >= 50),
            CampaignMilestone(75, "Scale Deployment", progressPercent >= 75),
            CampaignMilestone(100, "Full Goal Reached", progressPercent >= 100)
        )

    val nextMilestonePercent: Int
        get() = milestones.firstOrNull { !it.isReached }?.percent ?: 100

    val amountToNextMilestoneUsd: Double
        get() {
            val targetUsd = goalUsd * (nextMilestonePercent / 100.0)
            return (targetUsd - raisedUsd).coerceAtLeast(0.0)
        }
}

data class DonationRecord(
    val id: String,
    val campaignId: String,
    val campaignTitle: String,
    val originalCurrency: SupportedCurrency,
    val originalAmount: Double,
    val operationalTipOriginal: Double,
    val fxRateToUsd: Double,
    val settledUsd: Double,
    val unitsFunded: Int,
    val unitLabel: String,
    val frequency: DonationFrequency,
    val paymentMethodLabel: String,
    val maskedLastFour: String,
    val isQuietAnonymous: Boolean,
    val dedicationNote: String,
    val verificationHash: String,
    val status: String,
    val timestampMillis: Long,
    val isPaused: Boolean,
    val syncStatus: SyncStatus = SyncStatus.SYNCED
) {
    val totalChargedOriginal: Double
        get() = originalAmount + operationalTipOriginal
}

data class ImpactEvent(
    val id: String,
    val campaignId: String,
    val campaignTitle: String,
    val region: String,
    val category: CampaignCategory,
    val milestoneTitle: String,
    val details: String,
    val unitsDelta: Int,
    val unitLabel: String,
    val usdEquivalent: Double,
    val verificationSource: String,
    val timestampMillis: Long
)

data class FxRatesState(
    val ratesFromUsd: Map<String, Double> = SupportedCurrency.entries.associate {
        it.code to it.fallbackRateFromUsd
    },
    val dateLabel: String = "ECB & Reference FX",
    val isLiveFromNetwork: Boolean = false,
    val isRefreshing: Boolean = false
) {
    fun rateFor(currency: SupportedCurrency): Double {
        return ratesFromUsd[currency.code] ?: currency.fallbackRateFromUsd
    }
}

data class MonthlyContributionSummary(
    val monthKey: String,
    val displayLabel: String,
    val totalUsd: Double,
    val totalUnits: Int,
    val giftCount: Int
)

data class PersonalImpactStats(
    val totalSettledUsd: Double = 0.0,
    val totalUnitsFunded: Int = 0,
    val totalGiftsCount: Int = 0,
    val mealsEquivalent: Int = 0,
    val monthlyHistory: List<MonthlyContributionSummary> = emptyList()
)

enum class DonationHistoryFilter(val label: String) {
    ALL("All Gifts"),
    ONE_TIME("One-Time"),
    MONTHLY("Monthly")
}

data class WalletBalances(
    val userWalletUsd: Double = 0.0,
    val adminPoolUsd: Double = 0.0
)

data class AdminPayoutRecord(
    val id: String,
    val amountUsd: Double,
    val displayCurrency: SupportedCurrency,
    val amountDisplayCurrency: Double,
    val amountPkr: Double = amountUsd * SupportedCurrency.PKR.fallbackRateFromUsd,
    val payoutChannel: PakistaniPayoutChannel = PakistaniPayoutChannel.JAZZCASH,
    val settlementRail: String = "SBP Raast Instant",
    val raastTraceId: String = "RAAST-SYNC-0001",
    val destinationAccountTitle: String,
    val destinationBankName: String,
    val destinationAccountNumber: String,
    val verificationHash: String,
    val timestampMillis: Long,
    val syncStatus: SyncStatus = SyncStatus.SYNCED
)

enum class ReminderCadence(val label: String, val intervalMillis: Long) {
    DAILY("Daily", 24L * 60L * 60L * 1000L),
    WEEKLY("Weekly", 7L * 24L * 60L * 60L * 1000L),
    MONTHLY("Monthly", 30L * 24L * 60L * 60L * 1000L)
}

data class DonorPreferences(
    val preferredCurrency: SupportedCurrency = SupportedCurrency.detectFromDeviceLocale(),
    val detectedLocaleCountry: String = Locale.getDefault().displayCountry.ifBlank { "Global" },
    val isAutoDetectedCurrency: Boolean = true,
    val quietAnonymousDefault: Boolean = true,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val adminWalletId: String = "QR-ADMIN-WALLET-01",
    val adminPayoutChannel: PakistaniPayoutChannel = PakistaniPayoutChannel.JAZZCASH,
    val adminAccountTitle: String = "Quiet Relief Admin Trust",
    val adminBankName: String = "JazzCash Mobile Wallet",
    val adminAccountNumber: String = "03001234567",
    val notificationsEnabled: Boolean = true,
    val recurringRemindersEnabled: Boolean = true,
    val supportedCampaignUpdatesEnabled: Boolean = true,
    val worldReliefUpdatesEnabled: Boolean = true,
    val reminderCadence: ReminderCadence = ReminderCadence.WEEKLY,
    val monthlyGivingGoalUsd: Double = 100.0,
    val hasCompletedOnboarding: Boolean = false
)

object CampaignSearchEngine {

    fun matchesCause(campaign: Campaign, filter: CampaignCauseFilter): Boolean {
        return when (filter) {
            CampaignCauseFilter.ALL -> true
            CampaignCauseFilter.EDUCATION ->
                campaign.category == CampaignCategory.SCHOOL_FEES ||
                    campaign.category == CampaignCategory.GIRLS_SUPPORT
            CampaignCauseFilter.MEDICAL ->
                campaign.category == CampaignCategory.MEDICAL
            CampaignCauseFilter.RELIEF ->
                campaign.category == CampaignCategory.WIDOW_RATION ||
                    campaign.category == CampaignCategory.GIRLS_SUPPORT ||
                    campaign.category == CampaignCategory.WATER
            CampaignCauseFilter.WIDOW_RATION -> campaign.category == CampaignCategory.WIDOW_RATION
            CampaignCauseFilter.GIRLS_SUPPORT -> campaign.category == CampaignCategory.GIRLS_SUPPORT
            CampaignCauseFilter.SCHOOL_FEES -> campaign.category == CampaignCategory.SCHOOL_FEES
            CampaignCauseFilter.WATER -> campaign.category == CampaignCategory.WATER
        }
    }

    fun matchesUrgency(campaign: Campaign, urgencyFilter: UrgencyLevel?): Boolean {
        return urgencyFilter == null || campaign.urgencyLevel == urgencyFilter
    }

    fun matchesQuery(campaign: Campaign, rawQuery: String): Boolean {
        val tokens = rawQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true

        val causeAliases = buildString {
            if (matchesCause(campaign, CampaignCauseFilter.EDUCATION)) append(" education tuition learning literacy school")
            if (matchesCause(campaign, CampaignCauseFilter.MEDICAL)) append(" medical health clinic meals kitchen triage")
            if (matchesCause(campaign, CampaignCauseFilter.RELIEF)) append(" relief aid emergency food ration water shelter")
        }

        val haystack = buildString {
            append(campaign.title).append(' ')
            append(campaign.region).append(' ')
            append(campaign.country).append(' ')
            append(campaign.partnerName).append(' ')
            append(campaign.summary).append(' ')
            append(campaign.fullBrief).append(' ')
            append(campaign.unitLabel).append(' ')
            append(campaign.category.label).append(' ')
            append(campaign.urgencyLevel.label).append(' ')
            append(causeAliases)
        }.lowercase()

        return tokens.all { token -> haystack.contains(token) }
    }

    fun filterAndSort(
        campaigns: List<Campaign>,
        causeFilter: CampaignCauseFilter,
        urgencyFilter: UrgencyLevel?,
        sortOption: CampaignSortOption,
        searchQuery: String
    ): List<Campaign> {
        val filtered = campaigns.filter { campaign ->
            matchesCause(campaign, causeFilter) &&
                matchesUrgency(campaign, urgencyFilter) &&
                matchesQuery(campaign, searchQuery)
        }
        return when (sortOption) {
            CampaignSortOption.PRIORITY -> filtered.sortedWith(
                compareBy<Campaign> {
                    when (it.urgencyLevel) {
                        UrgencyLevel.CRITICAL -> 0
                        UrgencyLevel.ACTIVE -> 1
                        UrgencyLevel.SUSTAINED -> 2
                    }
                }.thenByDescending { it.raisedUsd }
            )
            CampaignSortOption.MOST_FUNDED -> filtered.sortedByDescending { it.raisedUsd }
            CampaignSortOption.NEAREST_GOAL -> filtered.sortedByDescending { it.progressFraction }
            CampaignSortOption.LOWEST_UNIT_COST -> filtered.sortedBy { it.unitCostUsd }
        }
    }

    fun countByCause(campaigns: List<Campaign>): Map<CampaignCauseFilter, Int> {
        return CampaignCauseFilter.entries.associateWith { filter ->
            campaigns.count { matchesCause(it, filter) }
        }
    }
}

data class WorldwideCorridor(
    val id: String,
    val regionName: String,
    val currencyCodes: String,
    val sharePercent: Int,
    val amountUsd: Double,
    val donorsCount: Int
)

data class WorldwideCollectionSummary(
    val totalRaisedUsd: Double,
    val totalInternationalDonors: Int,
    val activeCountriesCount: Int,
    val corridors: List<WorldwideCorridor>
) {
    companion object {
        private data class CorridorSpec(
            val id: String,
            val regionName: String,
            val currencyCodes: String,
            val sharePercent: Int
        )

        private val corridorSpecs = listOf(
            CorridorSpec("cor_na", "USA & Canada", "USD · CAD", 28),
            CorridorSpec("cor_uk", "United Kingdom", "GBP", 24),
            CorridorSpec("cor_gulf", "UAE & Saudi Arabia", "AED · SAR", 22),
            CorridorSpec("cor_eu", "Europe & Swiss", "EUR · CHF", 14),
            CorridorSpec("cor_pk", "Pakistan & Asia", "PKR · SGD", 12)
        )

        fun build(campaigns: List<Campaign>): WorldwideCollectionSummary {
            val totalUsd = campaigns.sumOf { it.raisedUsd }.coerceAtLeast(0.0)
            val totalDonors = campaigns.sumOf { it.activeDonorsCount }.coerceAtLeast(0)

            var allocatedUsd = 0.0
            var allocatedDonors = 0
            val corridors = corridorSpecs.mapIndexed { index, spec ->
                val isLast = index == corridorSpecs.lastIndex
                val amountUsd = if (isLast) {
                    (totalUsd - allocatedUsd).coerceAtLeast(0.0)
                } else {
                    val slice = totalUsd * (spec.sharePercent / 100.0)
                    allocatedUsd += slice
                    slice
                }
                val donorsCount = if (isLast) {
                    (totalDonors - allocatedDonors).coerceAtLeast(0)
                } else {
                    val sliceDonors = (totalDonors * spec.sharePercent) / 100
                    allocatedDonors += sliceDonors
                    sliceDonors
                }
                WorldwideCorridor(
                    id = spec.id,
                    regionName = spec.regionName,
                    currencyCodes = spec.currencyCodes,
                    sharePercent = spec.sharePercent,
                    amountUsd = amountUsd,
                    donorsCount = donorsCount
                )
            }
            return WorldwideCollectionSummary(
                totalRaisedUsd = totalUsd,
                totalInternationalDonors = totalDonors,
                activeCountriesCount = 38,
                corridors = corridors
            )
        }
    }
}

object GoalCelebrationDetector {
    fun findNewlyReachedGoalCampaign(
        previousGoalStates: Map<String, Boolean>,
        currentCampaigns: List<Campaign>
    ): Campaign? {
        return currentCampaigns.firstOrNull { campaign ->
            val wasReached = previousGoalStates[campaign.id] ?: false
            !wasReached && campaign.isGoalReached
        }
    }
}

data class AnnualCategoryBreakdown(
    val categoryLabel: String,
    val giftCount: Int,
    val totalUsd: Double,
    val totalUnits: Int
)

data class AnnualGivingSummary(
    val year: Int,
    val donations: List<DonationRecord>,
    val totalGifts: Int,
    val totalUsd: Double,
    val totalDisplayCurrency: Double,
    val displayCurrency: SupportedCurrency,
    val totalUnitsFunded: Int,
    val totalMealsEquivalent: Int,
    val totalMedicalKitsEquivalent: Int,
    val totalWidowRationsEquivalent: Int,
    val totalSchoolTermsEquivalent: Int,
    val categoryBreakdowns: List<AnnualCategoryBreakdown>
)

object AnnualGivingAggregator {

    fun availableYears(donations: List<DonationRecord>, defaultYear: Int = Calendar.getInstance().get(Calendar.YEAR)): List<Int> {
        val cal = Calendar.getInstance()
        val years = donations.map { record ->
            cal.timeInMillis = record.timestampMillis
            cal.get(Calendar.YEAR)
        }.toMutableSet()
        years.add(defaultYear)
        return years.sortedDescending()
    }

    fun buildForYear(
        year: Int,
        donations: List<DonationRecord>,
        campaigns: List<Campaign>,
        displayCurrency: SupportedCurrency,
        rateFromUsd: Double
    ): AnnualGivingSummary {
        val cal = Calendar.getInstance()
        val yearDonations = donations
            .filter { record ->
                cal.timeInMillis = record.timestampMillis
                cal.get(Calendar.YEAR) == year
            }
            .sortedByDescending { it.timestampMillis }

        val campaignById = campaigns.associateBy { it.id }
        val totalUsd = yearDonations.sumOf { it.settledUsd }
        val totalUnits = yearDonations.sumOf { it.unitsFunded }
        val safeRate = rateFromUsd.coerceAtLeast(0.0001)

        val categoryGroups = yearDonations.groupBy { record ->
            campaignById[record.campaignId]?.category?.label ?: "Humanitarian Relief"
        }.entries.map { (label, items) ->
            AnnualCategoryBreakdown(
                categoryLabel = label,
                giftCount = items.size,
                totalUsd = items.sumOf { it.settledUsd },
                totalUnits = items.sumOf { it.unitsFunded }
            )
        }.sortedByDescending { it.totalUsd }

        return AnnualGivingSummary(
            year = year,
            donations = yearDonations,
            totalGifts = yearDonations.size,
            totalUsd = totalUsd,
            totalDisplayCurrency = totalUsd * safeRate,
            displayCurrency = displayCurrency,
            totalUnitsFunded = totalUnits,
            totalMealsEquivalent = (totalUsd / 1.50).toInt(),
            totalMedicalKitsEquivalent = (totalUsd / 25.0).toInt(),
            totalWidowRationsEquivalent = (totalUsd / 32.0).toInt(),
            totalSchoolTermsEquivalent = (totalUsd / 40.0).toInt(),
            categoryBreakdowns = categoryGroups
        )
    }
}

