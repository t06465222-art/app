package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.SupportedCurrency

@Database(
    entities = [
        CampaignEntity::class,
        DonationEntity::class,
        ImpactEventEntity::class,
        FxRateEntity::class,
        WalletAccountEntity::class,
        AdminPayoutEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class ReliefDatabase : RoomDatabase() {
    abstract fun reliefDao(): ReliefDao

    companion object {
        @Volatile
        private var INSTANCE: ReliefDatabase? = null

        fun getInstance(context: Context): ReliefDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReliefDatabase::class.java,
                    "quiet_relief_db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object ReliefSeedData {

    fun initialCampaigns(): List<CampaignEntity> = listOf(
        CampaignEntity(
            id = "cmp_widow_ration",
            title = "Widow Ration & Household Sustenance",
            region = "Lahore & Southern Punjab",
            country = "Pakistan",
            partnerName = "Dignity Hearth Pakistan Trust",
            categoryName = "WIDOW_RATION",
            summary = "Monthly staple wheat flour, lentils, cooking oil, and nutrition parcels delivered discreetly to widowed households across Punjab.",
            fullBrief = "Widowed mothers raising families alone across Lahore, Multan, and rural Punjab face acute food insecurity without steady household income. Each verified monthly ration parcel covers 30 days of essential staples (chakki flour, basmati rice, lentils, cooking oil, tea, and infant nutrition) delivered directly to the doorstep with zero public exposure.",
            imageKey = "pk_widow_ration",
            goalUsd = 120000.0,
            raisedUsd = 86400.0,
            unitCostUsd = 32.0,
            unitLabel = "widow ration parcel",
            unitsDelivered = 2700,
            totalUnitsTarget = 3750,
            urgencyName = "CRITICAL",
            verifiedAuditCode = "QR-PAK-2026-WR01",
            activeDonorsCount = 1420
        ),
        CampaignEntity(
            id = "cmp_girls_support",
            title = "Unmarried Girls Financial & Dignity Support",
            region = "Karachi & Interior Sindh",
            country = "Pakistan",
            partnerName = "Sisters Future Endowment PK",
            categoryName = "GIRLS_SUPPORT",
            summary = "Direct financial stipends, vocational sewing toolkits, and dignified household grants for unmarried young women in Sindh.",
            fullBrief = "Low-income families across Karachi, Hyderabad, and interior Sindh often struggle with essential household expenses, vocational independence, and marriage-readiness costs for unmarried daughters. This international fund issues audited direct cash grants and self-reliance sewing/digital kits directly to verified recipient families.",
            imageKey = "pk_girls_support",
            goalUsd = 150000.0,
            raisedUsd = 94500.0,
            unitCostUsd = 75.0,
            unitLabel = "dignity & livelihood grant",
            unitsDelivered = 1260,
            totalUnitsTarget = 2000,
            urgencyName = "CRITICAL",
            verifiedAuditCode = "QR-PAK-2026-GS03",
            activeDonorsCount = 984
        ),
        CampaignEntity(
            id = "cmp_children_school",
            title = "Children School Fees & Learning Continuity",
            region = "Swat Valley & KP",
            country = "Pakistan",
            partnerName = "Swat & Hazara Literacy Trust",
            categoryName = "SCHOOL_FEES",
            summary = "Tuition sponsorship, winter uniforms, textbooks, and solar study lamps keeping vulnerable children in school across KP.",
            fullBrief = "Economic hardship forces thousands of orphaned and low-income children in Swat, Dir, and Hazara out of primary and secondary classrooms every term. Every unit pays one full term of school fees directly to verified partner schools along with books, uniforms, and solar lamps.",
            imageKey = "pk_school_fees",
            goalUsd = 96000.0,
            raisedUsd = 68800.0,
            unitCostUsd = 40.0,
            unitLabel = "child school fee term",
            unitsDelivered = 1720,
            totalUnitsTarget = 2400,
            urgencyName = "ACTIVE",
            verifiedAuditCode = "QR-PAK-2026-SC05",
            activeDonorsCount = 1135
        ),
        CampaignEntity(
            id = "cmp_needy_medical",
            title = "Needy Families Medical Kits & Hot Meals",
            region = "Rawalpindi & Muzaffarabad",
            country = "Pakistan",
            partnerName = "Al-Shifa Field Kitchen & Triage",
            categoryName = "MEDICAL",
            summary = "Essential pediatric and chronic medical kits alongside daily hot meal dispatches for needy families in northern Pakistan.",
            fullBrief = "For elderly, chronically ill, and low-income families across Rawalpindi, Islamabad peripheries, and Azad Kashmir foothills, medical bills and daily meals compete for survival. Mobile teams pair primary medical kits and prescription vouchers with freshly cooked hot meal distributions.",
            imageKey = "pk_medical_aid",
            goalUsd = 110000.0,
            raisedUsd = 79250.0,
            unitCostUsd = 25.0,
            unitLabel = "medical kit + 10 meals",
            unitsDelivered = 3170,
            totalUnitsTarget = 4400,
            urgencyName = "CRITICAL",
            verifiedAuditCode = "QR-PAK-2026-MD08",
            activeDonorsCount = 1510
        ),
        CampaignEntity(
            id = "cmp_turkana_water",
            title = "Clean Water & Desert Relief Wells",
            region = "Tharparkar & Balochistan",
            country = "Pakistan",
            partnerName = "Indus Solar Hydrological Trust",
            categoryName = "WATER",
            summary = "Solar-powered clean water filtration wells and emergency food relief for drought-affected families in Tharparkar and Balochistan.",
            fullBrief = "Extreme heat and arid seasons in Tharparkar and rural Balochistan leave village wells saline and unsafe. Modular solar filtration stations deliver clean drinking water alongside targeted relief packs for elderly and disabled residents.",
            imageKey = "pk_water_relief",
            goalUsd = 140000.0,
            raisedUsd = 105600.0,
            unitCostUsd = 18.0,
            unitLabel = "family water & meal pack",
            unitsDelivered = 5866,
            totalUnitsTarget = 7777,
            urgencyName = "SUSTAINED",
            verifiedAuditCode = "QR-PAK-2026-WR04",
            activeDonorsCount = 1640
        )
    )

    fun initialImpactEvents(nowMillis: Long): List<ImpactEventEntity> = listOf(
        ImpactEventEntity(
            id = "imp_seed_01",
            campaignId = "cmp_widow_ration",
            campaignTitle = "Widow Ration & Household Sustenance",
            region = "Lahore & Multan, Pakistan",
            categoryName = "WIDOW_RATION",
            milestoneTitle = "64 Discreet Widow Ration Parcels Delivered",
            details = "Monthly 35kg staple flour, lentils, cooking oil, and tea parcels funded by UK & US diaspora transfers.",
            unitsDelta = 64,
            unitLabel = "widow ration parcels",
            usdEquivalent = 2048.0,
            verificationSource = "Punjab Ledger #WR-412",
            timestampMillis = nowMillis - 1000L * 60 * 14
        ),
        ImpactEventEntity(
            id = "imp_seed_02",
            campaignId = "cmp_girls_support",
            campaignTitle = "Unmarried Girls Financial & Dignity Support",
            region = "Karachi & Hyderabad, Pakistan",
            categoryName = "GIRLS_SUPPORT",
            milestoneTitle = "18 Direct Financial Stipends Disbursed",
            details = "International AED & GBP pool cleared verified household & sewing livelihood grants for 18 young women.",
            unitsDelta = 18,
            unitLabel = "dignity & livelihood grants",
            usdEquivalent = 1350.0,
            verificationSource = "Sindh Endowment #SF-109",
            timestampMillis = nowMillis - 1000L * 60 * 52
        ),
        ImpactEventEntity(
            id = "imp_seed_03",
            campaignId = "cmp_children_school",
            campaignTitle = "Children School Fees & Learning Continuity",
            region = "Swat & Abbottabad, Pakistan",
            categoryName = "SCHOOL_FEES",
            milestoneTitle = "45 Term School Fee Invoices Settled",
            details = "Direct tuition transfer settled with 4 partner schools; uniforms, textbooks, and solar lamps issued.",
            unitsDelta = 45,
            unitLabel = "child school fee terms",
            usdEquivalent = 1800.0,
            verificationSource = "Swat Bursar #DL-204",
            timestampMillis = nowMillis - 1000L * 60 * 140
        ),
        ImpactEventEntity(
            id = "imp_seed_04",
            campaignId = "cmp_needy_medical",
            campaignTitle = "Needy Families Medical Kits & Hot Meals",
            region = "Rawalpindi & Muzaffarabad, Pakistan",
            categoryName = "MEDICAL",
            milestoneTitle = "480 Hot Meals & 48 Medical Kits Issued",
            details = "Mobile clinic completed chronic care refills and community kitchen served 480 warm meals.",
            unitsDelta = 48,
            unitLabel = "medical kits + meals",
            usdEquivalent = 1200.0,
            verificationSource = "Triage Manifest #FT-882",
            timestampMillis = nowMillis - 1000L * 60 * 310
        )
    )

    fun initialFxRates(nowMillis: Long): List<FxRateEntity> {
        return SupportedCurrency.entries.map { currency ->
            FxRateEntity(
                currencyCode = currency.code,
                rateFromUsd = currency.fallbackRateFromUsd,
                dateLabel = "ECB & Reference FX",
                updatedAtMillis = nowMillis
            )
        }
    }

    fun initialWalletAccounts(nowMillis: Long): List<WalletAccountEntity> = listOf(
        WalletAccountEntity(
            id = ReliefDao.WALLET_USER_ID,
            balanceUsd = 250.0,
            updatedAtMillis = nowMillis
        ),
        WalletAccountEntity(
            id = ReliefDao.WALLET_ADMIN_POOL_ID,
            balanceUsd = 0.0,
            updatedAtMillis = nowMillis
        )
    )
}
