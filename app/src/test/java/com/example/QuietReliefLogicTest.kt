package com.example

import com.example.data.local.ReliefSeedData
import com.example.data.payment.MultiCurrencyPaymentGateway
import com.example.model.CampaignCauseFilter
import com.example.model.CampaignSearchEngine
import com.example.model.CampaignSortOption
import com.example.model.DonationFrequency
import com.example.model.DonationRecord
import com.example.model.DonorPreferences
import com.example.model.GoalCelebrationDetector
import com.example.model.ImpactTranslator
import com.example.model.LeaderboardScope
import com.example.model.MonthlyContributionSummary
import com.example.model.PaymentMethodType
import com.example.model.PersonalImpactStats
import com.example.model.SupportedCurrency
import com.example.model.TopDonorsLeaderboardEngine
import com.example.model.UrgencyLevel
import com.example.model.WorldwideCollectionSummary
import com.example.util.AdminWalletQrCodec
import com.example.util.NotificationTopic
import com.example.util.PaymentSecurity
import com.example.util.ReceiptPdfContentBuilder
import com.example.util.ReliefNotificationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class QuietReliefLogicTest {

    @Test
    fun `locale currency detection resolves regional currencies`() {
        assertEquals(SupportedCurrency.GBP, SupportedCurrency.detectFromDeviceLocale(Locale.UK))
        assertEquals(SupportedCurrency.JPY, SupportedCurrency.detectFromDeviceLocale(Locale.JAPAN))
        assertEquals(SupportedCurrency.PKR, SupportedCurrency.detectFromDeviceLocale(Locale.Builder().setLanguage("en").setRegion("PK").build()))
        assertEquals(SupportedCurrency.INR, SupportedCurrency.detectFromDeviceLocale(Locale.Builder().setLanguage("en").setRegion("IN").build()))
    }

    @Test
    fun `in app wallet transfer has zero fee and full settlement`() {
        val breakdown = MultiCurrencyPaymentGateway.computeFeeBreakdown(
            currency = SupportedCurrency.USD,
            baseAmountLocal = 100.0,
            rateFromUsd = 1.0,
            paymentMethod = PaymentMethodType.IN_APP_WALLET,
            donorCoversFee = true
        )
        assertEquals(0.0, breakdown.fxConversionFeeLocal, 0.001)
        assertEquals(0.0, breakdown.transferFeeLocal, 0.001)
        assertEquals(100.0, breakdown.totalTransferredLocal, 0.01)
        assertEquals(100.0, breakdown.netToAdminLocal, 0.01)
        assertEquals(100.0, breakdown.netSettledUsd, 0.01)
    }

    @Test
    fun `direct admin bank account transfer preserves net when donor covers fee`() {
        val breakdown = MultiCurrencyPaymentGateway.computeFeeBreakdown(
            currency = SupportedCurrency.USD,
            baseAmountLocal = 200.0,
            rateFromUsd = 1.0,
            paymentMethod = PaymentMethodType.ADMIN_BANK_ACCOUNT,
            donorCoversFee = true
        )
        assertEquals(1.0, breakdown.transferFeeLocal, 0.01)
        assertEquals(201.0, breakdown.totalTransferredLocal, 0.01)
        assertEquals(200.0, breakdown.netToAdminLocal, 0.01)
    }

    @Test
    fun `tangible impact translator maps usd amounts into meals and units`() {
        val widowCampaign = ReliefSeedData.initialCampaigns().first().toDomain()
        val translation = ImpactTranslator.translate(96.0, widowCampaign)
        assertEquals(3, translation.primaryUnits)
        assertEquals(64, translation.mealsProvided)
        assertEquals(3, translation.widowRations)
        assertEquals(2, translation.schoolFeeTerms)
    }

    @Test
    fun `transfer reference validation accepts alphanumeric ids and rejects blanks`() {
        assertTrue(PaymentSecurity.isValidTransferReference("TXN-2026-9941"))
        assertFalse(PaymentSecurity.isValidTransferReference("ab"))
        assertTrue(PaymentSecurity.isValidBankAccountOrIban("GB29 NWBK 6016 1331 9268 19"))
    }

    @Test
    fun `initial wallet accounts seed user wallet and empty admin pool`() {
        val accounts = ReliefSeedData.initialWalletAccounts(1_700_000_000_000L)
        assertEquals(2, accounts.size)
        assertEquals(250.0, accounts.first { it.id == "user_wallet" }.balanceUsd, 0.001)
        assertEquals(0.0, accounts.first { it.id == "admin_pool" }.balanceUsd, 0.001)
    }

    @Test
    fun `admin wallet qr codec encodes and parses organization transfer uri and matrix`() {
        val prefs = DonorPreferences(
            adminWalletId = "QR-ADMIN-WALLET-01",
            adminAccountTitle = "Quiet Relief Admin Trust",
            adminBankName = "International Relief Clearing Bank",
            adminAccountNumber = "INTL-ACCT-4820-9914"
        )
        val uri = AdminWalletQrCodec.buildPaymentUri(
            preferences = prefs,
            currency = SupportedCurrency.EUR,
            amountLocal = 75.0,
            campaignId = "cmp_widow_ration"
        )
        val parsed = AdminWalletQrCodec.parsePaymentUri(uri)
        assertNotNull(parsed)
        assertEquals("QR-ADMIN-WALLET-01", parsed!!.walletAddress)
        assertEquals("INTL-ACCT-4820-9914", parsed.accountNumber)
        assertEquals("EUR", parsed.currencyCode)
        assertEquals(75.0, parsed.amount!!, 0.01)
        assertEquals("cmp_widow_ration", parsed.campaignId)

        val matrix = AdminWalletQrCodec.encodeQrMatrix(uri, preferredSize = 64)
        assertTrue(matrix.size >= 21)
        assertTrue(matrix.modules.any { it })
    }

    @Test
    fun `campaign search and filter matches education medical and relief causes and sorts accurately`() {
        val campaigns = ReliefSeedData.initialCampaigns().map { it.toDomain() }

        val education = CampaignSearchEngine.filterAndSort(
            campaigns = campaigns,
            causeFilter = CampaignCauseFilter.EDUCATION,
            urgencyFilter = null,
            sortOption = CampaignSortOption.PRIORITY,
            searchQuery = ""
        )
        assertEquals(2, education.size)
        assertTrue(education.any { it.id == "cmp_children_school" })
        assertTrue(education.any { it.id == "cmp_girls_support" })

        val medical = CampaignSearchEngine.filterAndSort(
            campaigns = campaigns,
            causeFilter = CampaignCauseFilter.MEDICAL,
            urgencyFilter = null,
            sortOption = CampaignSortOption.PRIORITY,
            searchQuery = ""
        )
        assertEquals(1, medical.size)
        assertEquals("cmp_needy_medical", medical.first().id)

        val relief = CampaignSearchEngine.filterAndSort(
            campaigns = campaigns,
            causeFilter = CampaignCauseFilter.RELIEF,
            urgencyFilter = null,
            sortOption = CampaignSortOption.LOWEST_UNIT_COST,
            searchQuery = ""
        )
        assertEquals(3, relief.size)
        assertEquals("cmp_turkana_water", relief.first().id)

        val queryEducation = CampaignSearchEngine.filterAndSort(
            campaigns = campaigns,
            causeFilter = CampaignCauseFilter.ALL,
            urgencyFilter = UrgencyLevel.ACTIVE,
            sortOption = CampaignSortOption.PRIORITY,
            searchQuery = "education"
        )
        assertEquals(1, queryEducation.size)
        assertEquals("cmp_children_school", queryEducation.first().id)
    }

    @Test
    fun `pakistan region campaigns and worldwide collection summary stay synchronized`() {
        val campaigns = ReliefSeedData.initialCampaigns().map { it.toDomain() }
        assertEquals(5, campaigns.size)
        assertTrue(campaigns.all { it.country == "Pakistan" })
        assertTrue(campaigns.all { it.imageKey.startsWith("pk_") })
        assertTrue(campaigns.all { it.verifiedAuditCode.startsWith("QR-PAK-") })

        val summary = WorldwideCollectionSummary.build(campaigns)
        assertEquals(5, summary.corridors.size)
        assertEquals(100, summary.corridors.sumOf { it.sharePercent })
        assertEquals(summary.totalRaisedUsd, summary.corridors.sumOf { it.amountUsd }, 0.01)
        assertEquals(summary.totalInternationalDonors, summary.corridors.sumOf { it.donorsCount })
    }

    @Test
    fun `receipt pdf content builder includes date amount cause and tangible impact metrics`() {
        val campaign = ReliefSeedData.initialCampaigns().first().toDomain()
        val record = DonationRecord(
            id = "QR-REC-9941",
            campaignId = campaign.id,
            campaignTitle = campaign.title,
            originalCurrency = SupportedCurrency.GBP,
            originalAmount = 100.0,
            operationalTipOriginal = 0.0,
            fxRateToUsd = 0.79,
            settledUsd = 126.58,
            unitsFunded = 4,
            unitLabel = campaign.unitLabel,
            frequency = DonationFrequency.ONE_TIME,
            paymentMethodLabel = "In-App Wallet (1-Click)",
            maskedLastFour = "1CLK",
            isQuietAnonymous = true,
            dedicationNote = "Winter Punjab Ration",
            verificationHash = "abc123def4567890",
            status = "Settled to Admin",
            timestampMillis = 1_770_000_000_000L,
            isPaused = false
        )

        val summary = ReceiptPdfContentBuilder.build(
            record = record,
            campaign = campaign,
            organizationName = "Quiet Relief Admin Trust"
        )

        assertEquals("QR-REC-9941", summary.receiptId)
        assertTrue(summary.suggestedFileName.startsWith("QuietRelief_Receipt_QR-REC-9941_"))
        assertTrue(summary.suggestedFileName.endsWith(".pdf"))
        assertTrue(summary.formattedDate.isNotBlank())
        assertEquals(campaign.title, summary.causeTitle)
        assertEquals("Widow Ration", summary.causeCategoryLabel)
        assertEquals("Lahore & Southern Punjab, Pakistan", summary.regionLabel)
        assertTrue(summary.amountPaidDisplay.contains("GBP"))
        assertTrue(summary.netSettledUsdDisplay.contains("USD"))
        assertEquals("4 widow ration parcel", summary.unitsFundedDisplay)
        assertEquals("Winter Punjab Ration", summary.dedicationNote)
        assertEquals("abc123def4567890", summary.verificationHash)

        assertEquals(5, summary.impactMetrics.size)
        assertEquals("4 widow ration parcel", summary.impactMetrics[0].value)
        assertEquals("84 meals", summary.impactMetrics[1].value)
        assertEquals("5 kits", summary.impactMetrics[2].value)
        assertEquals("3 parcels", summary.impactMetrics[3].value)
        assertEquals("3 terms", summary.impactMetrics[4].value)
    }

    @Test
    fun `top donors leaderboard ranks anonymous entries descending and places current user live`() {
        val prefs = DonorPreferences(
            preferredCurrency = SupportedCurrency.USD,
            detectedLocaleCountry = "United States"
        )
        val emptyStats = PersonalImpactStats()
        val baselineBoard = TopDonorsLeaderboardEngine.build(
            scope = LeaderboardScope.ALL_TIME,
            personalStats = emptyStats,
            preferences = prefs
        )
        assertEquals(9, baselineBoard.entries.size)
        assertEquals(null, baselineBoard.currentUserEntry)
        assertEquals(1, baselineBoard.entries.first().rank)
        assertTrue(
            baselineBoard.entries.zipWithNext().all { (a, b) ->
                a.totalContributedUsd >= b.totalContributedUsd && a.rank + 1 == b.rank
            }
        )

        val activeUserStats = PersonalImpactStats(
            totalSettledUsd = 9500.0,
            totalUnitsFunded = 300,
            totalGiftsCount = 5,
            mealsEquivalent = 6333,
            monthlyHistory = listOf(
                MonthlyContributionSummary(
                    monthKey = "2026-11",
                    displayLabel = "Nov 2026",
                    totalUsd = 1600.0,
                    totalUnits = 50,
                    giftCount = 2
                )
            )
        )
        val allTimeBoard = TopDonorsLeaderboardEngine.build(
            scope = LeaderboardScope.ALL_TIME,
            personalStats = activeUserStats,
            preferences = prefs
        )
        assertEquals(10, allTimeBoard.entries.size)
        assertNotNull(allTimeBoard.currentUserEntry)
        assertEquals(4, allTimeBoard.currentUserEntry!!.rank)
        assertEquals("You (Anonymous)", allTimeBoard.currentUserEntry!!.anonymousHandle)
        assertEquals(3, allTimeBoard.nextRankEntry!!.rank)
        assertTrue(allTimeBoard.amountToNextRankUsd > 0.0)

        val monthlyBoard = TopDonorsLeaderboardEngine.build(
            scope = LeaderboardScope.THIS_MONTH,
            personalStats = activeUserStats,
            preferences = prefs,
            nowMillis = 1_795_737_600_000L // Nov 2026
        )
        assertNotNull(monthlyBoard.currentUserEntry)
        assertEquals(3, monthlyBoard.currentUserEntry!!.rank)
    }

    @Test
    fun `goal celebration detector fires only when campaign crosses 100 percent goal`() {
        val base = ReliefSeedData.initialCampaigns().map { it.toDomain() }
        val initialStates = base.associate { it.id to it.isGoalReached }
        assertTrue(initialStates.values.none { it })

        // Still below goal -> null
        val partialUpdate = base.map {
            if (it.id == "cmp_widow_ration") it.copy(raisedUsd = it.goalUsd - 10.0) else it
        }
        assertEquals(
            null,
            GoalCelebrationDetector.findNewlyReachedGoalCampaign(initialStates, partialUpdate)
        )

        // Crosses 100% -> triggers celebration for that campaign
        val goalReachedUpdate = base.map {
            if (it.id == "cmp_widow_ration") it.copy(raisedUsd = it.goalUsd) else it
        }
        val triggered = GoalCelebrationDetector.findNewlyReachedGoalCampaign(initialStates, goalReachedUpdate)
        assertNotNull(triggered)
        assertEquals("cmp_widow_ration", triggered!!.id)
        assertTrue(triggered.isGoalReached)

        // Subsequent emission while already reached -> does not re-trigger
        val nextStates = goalReachedUpdate.associate { it.id to it.isGoalReached }
        assertEquals(
            null,
            GoalCelebrationDetector.findNewlyReachedGoalCampaign(nextStates, goalReachedUpdate)
        )
    }

    @Test
    fun `notification engine builds gentle recurring goal, supported campaign, and world relief payloads`() {
        val campaigns = ReliefSeedData.initialCampaigns().map { it.toDomain() }
        val impactEvents = ReliefSeedData.initialImpactEvents(1_795_737_600_000L).map { it.toDomain() }
        val targetCampaign = campaigns[1] // cmp_girls_support
        val nov2026Millis = 1_795_737_600_000L

        val donations = listOf(
            DonationRecord(
                id = "QR-TEST-1",
                campaignId = targetCampaign.id,
                campaignTitle = targetCampaign.title,
                originalCurrency = SupportedCurrency.USD,
                originalAmount = 60.0,
                operationalTipOriginal = 0.0,
                fxRateToUsd = 1.0,
                settledUsd = 60.0,
                unitsFunded = 1,
                unitLabel = targetCampaign.unitLabel,
                frequency = DonationFrequency.MONTHLY,
                paymentMethodLabel = "In-App Wallet (1-Click)",
                maskedLastFour = "1CLK",
                isQuietAnonymous = true,
                dedicationNote = "",
                verificationHash = "hash1",
                status = "Active Monthly Wallet Transfer",
                timestampMillis = nov2026Millis,
                isPaused = false
            )
        )
        val underGoalStats = PersonalImpactStats(
            totalSettledUsd = 60.0,
            totalUnitsFunded = 1,
            totalGiftsCount = 1,
            mealsEquivalent = 40,
            monthlyHistory = listOf(
                MonthlyContributionSummary("2026-11", "Nov 26", 60.0, 1, 1)
            )
        )
        val prefs = DonorPreferences(
            preferredCurrency = SupportedCurrency.USD,
            notificationsEnabled = true,
            recurringRemindersEnabled = true,
            supportedCampaignUpdatesEnabled = true,
            worldReliefUpdatesEnabled = true,
            monthlyGivingGoalUsd = 100.0
        )

        val enabledPayloads = ReliefNotificationEngine.buildEnabledPayloads(
            preferences = prefs,
            personalStats = underGoalStats,
            donations = donations,
            campaigns = campaigns,
            impactEvents = impactEvents,
            rateFromUsd = 1.0,
            nowMillis = nov2026Millis
        )
        assertEquals(3, enabledPayloads.size)

        val recurring = enabledPayloads.first { it.topic == NotificationTopic.RECURRING_GOAL }
        assertEquals("Gentle Recurring Goal Check-In", recurring.title)
        assertTrue(recurring.body.contains("60%"))
        assertTrue(recurring.body.contains("1 active monthly pledge"))
        assertEquals("ledger", recurring.targetRoute)

        val supported = enabledPayloads.first { it.topic == NotificationTopic.SUPPORTED_CAMPAIGN_UPDATE }
        assertTrue(supported.title.contains("Supported Cause Update"))
        assertTrue(supported.body.contains(targetCampaign.title))
        assertEquals("campaign/${targetCampaign.id}", supported.targetRoute)

        val world = enabledPayloads.first { it.topic == NotificationTopic.WORLD_RELIEF_DISPATCH }
        assertTrue(world.title.contains("World Relief Dispatch"))
        assertTrue(world.body.contains("global donors"))
        assertEquals("impact", world.targetRoute)

        // Goal met state switches title to celebratory check-in
        val metStats = underGoalStats.copy(
            totalSettledUsd = 120.0,
            monthlyHistory = listOf(MonthlyContributionSummary("2026-11", "Nov 26", 120.0, 2, 2))
        )
        val goalMetPayload = ReliefNotificationEngine.buildRecurringGoalReminder(
            personalStats = metStats,
            donations = donations,
            monthlyGoalUsd = 100.0,
            currency = SupportedCurrency.USD,
            rateFromUsd = 1.0,
            nowMillis = nov2026Millis
        )
        assertEquals("Monthly Relief Goal Reached", goalMetPayload.title)

        // Master off returns empty
        assertTrue(
            ReliefNotificationEngine.buildEnabledPayloads(
                preferences = prefs.copy(notificationsEnabled = false),
                personalStats = underGoalStats,
                donations = donations,
                campaigns = campaigns,
                impactEvents = impactEvents,
                rateFromUsd = 1.0,
                nowMillis = nov2026Millis
            ).isEmpty()
        )
    }

    @Test
    fun `pakistani mobile wallets and bank ibans validate and generate raast trace ids`() {
        assertTrue(PaymentSecurity.isValidPakistaniMobileNumber("03001234567"))
        assertTrue(PaymentSecurity.isValidPakistaniMobileNumber("0345-1234567"))
        assertTrue(PaymentSecurity.isValidPakistaniMobileNumber("+923121234567"))
        assertFalse(PaymentSecurity.isValidPakistaniMobileNumber("0421234567"))
        assertFalse(PaymentSecurity.isValidPakistaniMobileNumber("0300123"))

        assertTrue(PaymentSecurity.isValidPakistaniIban("PK36MEZN0002810104829112"))
        assertTrue(PaymentSecurity.isValidPakistaniIban("PK42 HABB 0007 9001 4829 1003"))
        assertFalse(PaymentSecurity.isValidPakistaniIban("GB29NWBK60161331926819"))
        assertFalse(PaymentSecurity.isValidPakistaniIban("PK1234"))

        assertTrue(
            PaymentSecurity.isValidPakistaniPayoutDestination(
                isMobileWallet = true,
                isPakistanBank = false,
                input = "03331234567"
            )
        )
        assertFalse(
            PaymentSecurity.isValidPakistaniPayoutDestination(
                isMobileWallet = true,
                isPakistanBank = false,
                input = "123456"
            )
        )
        assertTrue(
            PaymentSecurity.isValidPakistaniPayoutDestination(
                isMobileWallet = false,
                isPakistanBank = true,
                input = "PK36MEZN0002810104829112"
            )
        )

        val trace = PaymentSecurity.generateRaastTraceId("PAY-8F21A9", 1_770_000_123_456L)
        assertTrue(trace.startsWith("RAAST-8F21-"))
        assertEquals(17, trace.length)
    }

    @Test
    fun `annual giving aggregator groups gifts by year and category with impact equivalents`() {
        val campaigns = ReliefSeedData.initialCampaigns().map { it.toDomain() }
        val nov2026Millis = 1_795_737_600_000L // 2026
        val jan2025Millis = 1_736_985_600_000L // 2025

        val donations = listOf(
            DonationRecord(
                id = "QR-A1",
                campaignId = campaigns[0].id,
                campaignTitle = campaigns[0].title,
                originalCurrency = SupportedCurrency.USD,
                originalAmount = 64.0,
                operationalTipOriginal = 0.0,
                fxRateToUsd = 1.0,
                settledUsd = 64.0,
                unitsFunded = 2,
                unitLabel = campaigns[0].unitLabel,
                frequency = DonationFrequency.ONE_TIME,
                paymentMethodLabel = "In-App Wallet",
                maskedLastFour = "1CLK",
                isQuietAnonymous = true,
                dedicationNote = "",
                verificationHash = "hashA1",
                status = "Settled",
                timestampMillis = nov2026Millis,
                isPaused = false,
                syncStatus = com.example.model.SyncStatus.PENDING_SYNC
            ),
            DonationRecord(
                id = "QR-A2",
                campaignId = campaigns[2].id,
                campaignTitle = campaigns[2].title,
                originalCurrency = SupportedCurrency.USD,
                originalAmount = 40.0,
                operationalTipOriginal = 0.0,
                fxRateToUsd = 1.0,
                settledUsd = 40.0,
                unitsFunded = 1,
                unitLabel = campaigns[2].unitLabel,
                frequency = DonationFrequency.MONTHLY,
                paymentMethodLabel = "In-App Wallet",
                maskedLastFour = "1CLK",
                isQuietAnonymous = true,
                dedicationNote = "",
                verificationHash = "hashA2",
                status = "Active",
                timestampMillis = nov2026Millis + 60_000L,
                isPaused = false,
                syncStatus = com.example.model.SyncStatus.SYNCED
            ),
            DonationRecord(
                id = "QR-OLD",
                campaignId = campaigns[3].id,
                campaignTitle = campaigns[3].title,
                originalCurrency = SupportedCurrency.USD,
                originalAmount = 25.0,
                operationalTipOriginal = 0.0,
                fxRateToUsd = 1.0,
                settledUsd = 25.0,
                unitsFunded = 1,
                unitLabel = campaigns[3].unitLabel,
                frequency = DonationFrequency.ONE_TIME,
                paymentMethodLabel = "In-App Wallet",
                maskedLastFour = "1CLK",
                isQuietAnonymous = true,
                dedicationNote = "",
                verificationHash = "hashOld",
                status = "Settled",
                timestampMillis = jan2025Millis,
                isPaused = false
            )
        )

        val years = com.example.model.AnnualGivingAggregator.availableYears(donations, defaultYear = 2026)
        assertEquals(listOf(2026, 2025), years)

        val summary2026 = com.example.model.AnnualGivingAggregator.buildForYear(
            year = 2026,
            donations = donations,
            campaigns = campaigns,
            displayCurrency = SupportedCurrency.PKR,
            rateFromUsd = 278.5
        )
        assertEquals(2026, summary2026.year)
        assertEquals(2, summary2026.totalGifts)
        assertEquals(104.0, summary2026.totalUsd, 0.01)
        assertEquals(3, summary2026.totalUnitsFunded)
        assertEquals(2, summary2026.categoryBreakdowns.size)
        assertEquals(28964.0, summary2026.totalDisplayCurrency, 0.1)
    }
}
