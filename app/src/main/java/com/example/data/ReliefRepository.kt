package com.example.data

import com.example.data.local.AdminPayoutEntity
import com.example.data.local.DonationEntity
import com.example.data.local.FxRateEntity
import com.example.data.local.ImpactEventEntity
import com.example.data.local.ReliefDao
import com.example.data.local.ReliefSeedData
import com.example.data.local.UserPreferencesDataStore
import com.example.data.local.WalletAccountEntity
import com.example.data.network.FrankfurterApiService
import com.example.data.payment.MultiCurrencyPaymentGateway
import com.example.data.remote.FirestoreSyncDataSource
import com.example.model.AdminPayoutRecord
import com.example.model.Campaign
import com.example.model.DonationFrequency
import com.example.model.DonationRecord
import com.example.model.DonorPreferences
import com.example.model.FxRatesState
import com.example.model.ImpactEvent
import com.example.model.ImpactTranslator
import com.example.model.MonthlyContributionSummary
import com.example.model.PakistaniPayoutChannel
import com.example.model.PaymentMethodType
import com.example.model.PersonalImpactStats
import com.example.model.ReminderCadence
import com.example.model.SupportedCurrency
import com.example.model.SyncStatus
import com.example.model.ThemePreference
import com.example.model.WalletBalances
import com.example.util.PaymentSecurity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

class ReliefRepository(
    private val dao: ReliefDao,
    private val fxApi: FrankfurterApiService,
    private val prefsStore: UserPreferencesDataStore,
    private val firestoreSync: FirestoreSyncDataSource? = null,
    private val userId: String = "",
    private val userDisplayName: String = "Quiet Relief Donor"
) {

    private val isLiveFx = MutableStateFlow(false)
    private val isRefreshingFx = MutableStateFlow(false)
    private val pushedDonationIds = mutableSetOf<String>()

    val campaigns: Flow<List<Campaign>> = dao.observeCampaigns().map { list ->
        list.map { it.toDomain() }
    }

    val donations: Flow<List<DonationRecord>> = dao.observeDonations().map { list ->
        list.map { it.toDomain() }
    }

    val personalImpactStats: Flow<PersonalImpactStats> = combine(
        dao.observeTotalSettledUsd(),
        dao.observeTotalUnitsFunded(),
        dao.observeDonationCount(),
        dao.observeMonthlyContributionTotals()
    ) { totalUsd, totalUnits, giftCount, monthlyRows ->
        val inputFormat = SimpleDateFormat("yyyy-MM", Locale.US)
        val outputFormat = SimpleDateFormat("MMM yy", Locale.US)
        val summaries = monthlyRows.map { row ->
            val label = try {
                val parsed = inputFormat.parse(row.monthKey)
                if (parsed != null) outputFormat.format(parsed) else row.monthKey
            } catch (_: Exception) {
                row.monthKey
            }
            MonthlyContributionSummary(
                monthKey = row.monthKey,
                displayLabel = label,
                totalUsd = row.totalUsd,
                totalUnits = row.totalUnits,
                giftCount = row.giftCount
            )
        }
        PersonalImpactStats(
            totalSettledUsd = totalUsd,
            totalUnitsFunded = totalUnits,
            totalGiftsCount = giftCount,
            mealsEquivalent = (totalUsd / 1.50).toInt(),
            monthlyHistory = summaries
        )
    }

    val impactEvents: Flow<List<ImpactEvent>> = dao.observeImpactEvents().map { list ->
        list.map { it.toDomain() }
    }

    val preferences: Flow<DonorPreferences> = prefsStore.preferencesFlow

    val pendingSyncCount: Flow<Int> = dao.observePendingSyncCount()

    val fxRates: Flow<FxRatesState> = combine(
        dao.observeFxRates(),
        isLiveFx,
        isRefreshingFx
    ) { entities, live, refreshing ->
        if (entities.isEmpty()) {
            FxRatesState(isLiveFromNetwork = live, isRefreshing = refreshing)
        } else {
            val map = buildMap {
                put("USD", 1.0)
                entities.forEach { put(it.currencyCode, it.rateFromUsd) }
            }
            val dateLabel = entities.firstOrNull()?.dateLabel ?: "ECB & Reference FX"
            FxRatesState(
                ratesFromUsd = map,
                dateLabel = dateLabel,
                isLiveFromNetwork = live,
                isRefreshing = refreshing
            )
        }
    }

    val walletBalances: Flow<WalletBalances> = combine(
        dao.observeWalletBalanceUsd(ReliefDao.WALLET_USER_ID),
        dao.observeWalletBalanceUsd(ReliefDao.WALLET_ADMIN_POOL_ID)
    ) { userUsd, adminPoolUsd ->
        WalletBalances(userWalletUsd = userUsd, adminPoolUsd = adminPoolUsd)
    }

    val adminPayouts: Flow<List<AdminPayoutRecord>> = dao.observeAdminPayouts().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (dao.getCampaignCount() == 0) {
            dao.insertCampaigns(ReliefSeedData.initialCampaigns())
            dao.insertImpactEvents(ReliefSeedData.initialImpactEvents(now))
            dao.insertFxRates(ReliefSeedData.initialFxRates(now))
        }
        if (dao.getWalletCount() == 0) {
            dao.insertWalletAccounts(ReliefSeedData.initialWalletAccounts(now))
        }
    }

    fun startCloudListeners(scope: CoroutineScope): List<Job> {
        val remote = firestoreSync ?: return emptyList()
        if (userId.isBlank()) return emptyList()

        val profileJob = scope.launch(Dispatchers.IO) {
            try {
                remote.observeUserProfile(userId).collect { dto ->
                    if (dto == null) {
                        syncProfileNow()
                    } else {
                        val cadence = ReminderCadence.entries.firstOrNull { it.name == dto.reminderCadence }
                            ?: ReminderCadence.WEEKLY
                        val channel = PakistaniPayoutChannel.entries.firstOrNull { it.name == dto.adminPayoutChannel }
                            ?: PakistaniPayoutChannel.JAZZCASH
                        prefsStore.applyCloudProfile(
                            preferredCurrencyCode = dto.preferredCurrencyCode,
                            quietAnonymousDefault = dto.quietAnonymousDefault,
                            hasCompletedOnboarding = dto.hasCompletedOnboarding,
                            monthlyGivingGoalUsd = dto.monthlyGivingGoalUsd,
                            reminderCadence = cadence,
                            notificationsEnabled = dto.notificationsEnabled,
                            recurringRemindersEnabled = dto.recurringRemindersEnabled,
                            supportedCampaignUpdatesEnabled = dto.supportedCampaignUpdatesEnabled,
                            worldReliefUpdatesEnabled = dto.worldReliefUpdatesEnabled,
                            adminWalletId = dto.adminWalletId,
                            adminPayoutChannel = channel,
                            adminAccountTitle = dto.adminAccountTitle,
                            adminBankName = dto.adminBankName,
                            adminAccountNumber = dto.adminAccountNumber
                        )
                        val hasPending = dao.getPendingDonations().isNotEmpty() || dao.getPendingPayouts().isNotEmpty()
                        if (!hasPending) {
                            val now = System.currentTimeMillis()
                            dao.upsertWalletAccount(
                                WalletAccountEntity(ReliefDao.WALLET_USER_ID, dto.userWalletUsd, now)
                            )
                            dao.upsertWalletAccount(
                                WalletAccountEntity(ReliefDao.WALLET_ADMIN_POOL_ID, dto.adminPoolUsd, now)
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Offline or transient listener failure safely retained in Room cache
            }
        }

        val donationsJob = scope.launch(Dispatchers.IO) {
            try {
                remote.observeDonations(userId).collect { cloudDonations ->
                    if (cloudDonations.isNotEmpty()) {
                        val pendingIds = dao.getPendingDonations().map { it.id }.toSet()
                        val safeUpserts = cloudDonations.filter { it.id !in pendingIds }
                        if (safeUpserts.isNotEmpty()) {
                            dao.upsertDonations(safeUpserts)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }

        val payoutsJob = scope.launch(Dispatchers.IO) {
            try {
                remote.observePayouts(userId).collect { cloudPayouts ->
                    if (cloudPayouts.isNotEmpty()) {
                        val pendingIds = dao.getPendingPayouts().map { it.id }.toSet()
                        val safeUpserts = cloudPayouts.filter { it.id !in pendingIds }
                        if (safeUpserts.isNotEmpty()) {
                            dao.upsertPayouts(safeUpserts)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }

        val campaignsJob = scope.launch(Dispatchers.IO) {
            try {
                remote.observeCampaignProgress().collect { cloudCampaigns ->
                    cloudCampaigns.forEach { remoteCmp ->
                        val local = dao.getCampaignById(remoteCmp.id)
                        if (local != null && remoteCmp.raisedUsd > local.raisedUsd) {
                            dao.upsertCampaign(
                                local.copy(
                                    raisedUsd = remoteCmp.raisedUsd,
                                    unitsDelivered = maxOf(local.unitsDelivered, remoteCmp.unitsDelivered),
                                    activeDonorsCount = maxOf(local.activeDonorsCount, remoteCmp.activeDonorsCount)
                                )
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }

        return listOf(profileJob, donationsJob, payoutsJob, campaignsJob)
    }

    suspend fun clearUserDataForSignOut() = withContext(Dispatchers.IO) {
        dao.clearUserDataForSignOut()
    }

    suspend fun topUpUserWallet(amountUsd: Double): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (amountUsd <= 0.0) {
                return@withContext Result.failure(IllegalArgumentException("Top-up amount must be positive"))
            }
            val now = System.currentTimeMillis()
            if (dao.getWalletCount() == 0) {
                dao.insertWalletAccounts(ReliefSeedData.initialWalletAccounts(now))
            }
            dao.adjustWalletBalance(ReliefDao.WALLET_USER_ID, amountUsd, now)
            syncProfileNow()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshFxRates(): Result<Unit> = withContext(Dispatchers.IO) {
        isRefreshingFx.value = true
        try {
            val response = fxApi.getLatestRates(baseCurrency = "USD")
            val now = System.currentTimeMillis()
            val updated = SupportedCurrency.entries.map { currency ->
                val rate = if (currency == SupportedCurrency.USD) {
                    1.0
                } else {
                    response.rates[currency.code] ?: currency.fallbackRateFromUsd
                }
                FxRateEntity(
                    currencyCode = currency.code,
                    rateFromUsd = rate,
                    dateLabel = "ECB ${response.date}",
                    updatedAtMillis = now
                )
            }
            dao.insertFxRates(updated)
            isLiveFx.value = true
            Result.success(Unit)
        } catch (e: Exception) {
            isLiveFx.value = false
            Result.failure(e)
        } finally {
            isRefreshingFx.value = false
        }
    }

    suspend fun processDonation(
        campaignId: String,
        currency: SupportedCurrency,
        baseAmountOriginal: Double,
        donorCoversTransferFee: Boolean,
        rateFromUsd: Double,
        frequency: DonationFrequency,
        paymentMethod: PaymentMethodType,
        paymentLabelDetail: String,
        destinationIdentifier: String,
        senderReferenceLastFour: String,
        localeCountry: String,
        isQuietAnonymous: Boolean,
        dedicationNote: String
    ): Result<DonationRecord> = withContext(Dispatchers.IO) {
        try {
            val campaignEntity = dao.getCampaignById(campaignId)
                ?: return@withContext Result.failure(IllegalArgumentException("Campaign not found"))
            val campaign = campaignEntity.toDomain()

            if (baseAmountOriginal <= 0.0 || rateFromUsd <= 0.0) {
                return@withContext Result.failure(IllegalArgumentException("Invalid transfer amount"))
            }

            val breakdown = MultiCurrencyPaymentGateway.computeFeeBreakdown(
                currency = currency,
                baseAmountLocal = baseAmountOriginal,
                rateFromUsd = rateFromUsd,
                paymentMethod = paymentMethod,
                donorCoversFee = donorCoversTransferFee
            )
            val transferEnvelope = MultiCurrencyPaymentGateway.createDirectTransferEnvelope(
                campaignId = campaign.id,
                localeCountry = localeCountry,
                paymentMethod = paymentMethod,
                destinationIdentifier = destinationIdentifier,
                breakdown = breakdown
            )

            val impactTranslation = ImpactTranslator.translate(breakdown.netSettledUsd, campaign)
            val unitsFunded = impactTranslation.primaryUnits.coerceAtLeast(1)
            val now = System.currentTimeMillis()
            val donationId = "QR-${UUID.randomUUID().toString().take(8).uppercase()}"
            val verificationHash = PaymentSecurity.generateReceiptHash(
                donationId = donationId,
                campaignId = campaignId,
                currencyCode = currency.code,
                settledUsd = breakdown.netSettledUsd,
                timestampMillis = now
            )

            val feeCoveredOriginal = if (donorCoversTransferFee) breakdown.transferFeeLocal else 0.0
            val statusLabel = when {
                frequency == DonationFrequency.MONTHLY -> "Active Monthly Wallet Transfer"
                paymentMethod == PaymentMethodType.IN_APP_WALLET -> "1-Click App Wallet -> Admin Pool"
                else -> "Transferred Direct to Admin Account"
            }

            val donationEntity = DonationEntity(
                id = donationId,
                campaignId = campaign.id,
                campaignTitle = campaign.title,
                originalCurrencyCode = currency.code,
                originalAmount = baseAmountOriginal,
                operationalTipOriginal = feeCoveredOriginal,
                fxRateToUsd = rateFromUsd,
                settledUsd = breakdown.netSettledUsd,
                unitsFunded = unitsFunded,
                unitLabel = campaign.unitLabel,
                frequencyName = frequency.name,
                paymentMethodLabel = paymentLabelDetail,
                maskedLastFour = senderReferenceLastFour,
                isQuietAnonymous = isQuietAnonymous,
                dedicationNote = dedicationNote.trim(),
                verificationHash = verificationHash,
                status = statusLabel,
                timestampMillis = now,
                isPaused = false,
                syncStatusName = SyncStatus.PENDING_SYNC.name
            )

            val contributorTag = if (isQuietAnonymous) "Quiet 1-Click Relief" else "Verified Direct Relief"
            val impactEntity = ImpactEventEntity(
                id = "imp_${UUID.randomUUID().toString().take(8)}",
                campaignId = campaign.id,
                campaignTitle = campaign.title,
                region = "${campaign.region} · ${campaign.country}",
                categoryName = campaign.category.name,
                milestoneTitle = "$contributorTag Allocated ($unitsFunded ${campaign.unitLabel})",
                details = "${paymentMethod.label} -> Admin Pool (${destinationIdentifier.takeLast(8)}) · ${currency.formatNative(breakdown.netToAdminLocal)} ${currency.code} · ~${impactTranslation.mealsProvided} meals equiv · ${transferEnvelope.idempotencyKey.take(12)}",
                unitsDelta = unitsFunded,
                unitLabel = campaign.unitLabel,
                usdEquivalent = breakdown.netSettledUsd,
                verificationSource = "SHA-256 ${verificationHash.take(10)}",
                timestampMillis = now
            )

            dao.recordWalletTransferTransaction(
                deductUserWallet = (paymentMethod == PaymentMethodType.IN_APP_WALLET),
                donation = donationEntity,
                impactEvent = impactEntity
            )

            var finalEntity = donationEntity
            if (firestoreSync != null && userId.isNotBlank()) {
                val pushRes = firestoreSync.pushDonation(userId, donationEntity)
                if (pushRes.isSuccess) {
                    pushedDonationIds.add(donationId)
                    dao.markDonationSynced(donationId)
                    finalEntity = donationEntity.copy(syncStatusName = SyncStatus.SYNCED.name)
                    firestoreSync.incrementCampaignProgress(
                        campaign = campaignEntity,
                        addedUsd = breakdown.netSettledUsd,
                        addedUnits = unitsFunded
                    )
                    syncProfileNow()
                }
            }

            Result.success(finalEntity.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun transferAdminPoolToOwnAccount(
        displayCurrency: SupportedCurrency,
        rateFromUsd: Double,
        pkrRateFromUsd: Double = SupportedCurrency.PKR.fallbackRateFromUsd,
        preferences: DonorPreferences,
        customAmountUsd: Double? = null
    ): Result<AdminPayoutRecord> = withContext(Dispatchers.IO) {
        try {
            val availablePoolUsd = dao.getWalletBalanceUsd(ReliefDao.WALLET_ADMIN_POOL_ID)
            if (availablePoolUsd <= 0.005) {
                return@withContext Result.failure(
                    IllegalStateException("Admin Charity Wallet has no pending funds to transfer.")
                )
            }
            val withdrawUsd = if (customAmountUsd != null) {
                if (customAmountUsd <= 0.0) {
                    return@withContext Result.failure(IllegalArgumentException("Withdrawal amount must be positive."))
                }
                if (customAmountUsd > availablePoolUsd + 0.005) {
                    return@withContext Result.failure(IllegalArgumentException("Withdrawal exceeds available Admin Charity Wallet balance."))
                }
                customAmountUsd.coerceAtMost(availablePoolUsd)
            } else {
                availablePoolUsd
            }

            val channel = preferences.adminPayoutChannel
            val safeRate = rateFromUsd.coerceAtLeast(0.0001)
            val safePkrRate = pkrRateFromUsd.coerceAtLeast(1.0)
            val now = System.currentTimeMillis()
            val payoutId = "PAY-${UUID.randomUUID().toString().take(8).uppercase()}"
            val raastTraceId = PaymentSecurity.generateRaastTraceId(payoutId, now)
            val verificationHash = PaymentSecurity.generateReceiptHash(
                donationId = payoutId,
                campaignId = "ADMIN_OWN_ACCOUNT_${channel.name}",
                currencyCode = displayCurrency.code,
                settledUsd = withdrawUsd,
                timestampMillis = now
            )

            val payoutEntity = AdminPayoutEntity(
                id = payoutId,
                amountUsd = withdrawUsd,
                displayCurrencyCode = displayCurrency.code,
                amountDisplayCurrency = withdrawUsd * safeRate,
                amountPkr = withdrawUsd * safePkrRate,
                payoutChannelName = channel.name,
                settlementRail = channel.settlementRailName,
                raastTraceId = raastTraceId,
                destinationAccountTitle = preferences.adminAccountTitle,
                destinationBankName = preferences.adminBankName,
                destinationAccountNumber = preferences.adminAccountNumber,
                verificationHash = verificationHash,
                timestampMillis = now,
                syncStatusName = SyncStatus.PENDING_SYNC.name
            )
            dao.executeAdminPayoutToOwnAccount(payoutEntity)

            var finalEntity = payoutEntity
            if (firestoreSync != null && userId.isNotBlank()) {
                val pushRes = firestoreSync.pushPayout(userId, payoutEntity)
                if (pushRes.isSuccess) {
                    dao.markPayoutSynced(payoutId)
                    finalEntity = payoutEntity.copy(syncStatusName = SyncStatus.SYNCED.name)
                    syncProfileNow()
                }
            }

            Result.success(finalEntity.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncPendingOperations(): Result<Int> = withContext(Dispatchers.IO) {
        val remote = firestoreSync ?: return@withContext Result.success(0)
        if (userId.isBlank()) return@withContext Result.success(0)

        return@withContext try {
            var syncedCount = 0
            val pendingDonations = dao.getPendingDonations()
            pendingDonations.forEach { donation ->
                val res = remote.pushDonation(userId, donation)
                if (res.isSuccess) {
                    dao.markDonationSynced(donation.id)
                    syncedCount++
                    if (donation.id !in pushedDonationIds &&
                        donation.status != "Monthly Pledge Paused" &&
                        donation.status != "Recurring Cancelled"
                    ) {
                        pushedDonationIds.add(donation.id)
                        dao.getCampaignById(donation.campaignId)?.let { cmp ->
                            remote.incrementCampaignProgress(
                                campaign = cmp,
                                addedUsd = donation.settledUsd,
                                addedUnits = donation.unitsFunded
                            )
                        }
                    }
                }
            }

            val pendingPayouts = dao.getPendingPayouts()
            pendingPayouts.forEach { payout ->
                val res = remote.pushPayout(userId, payout)
                if (res.isSuccess) {
                    dao.markPayoutSynced(payout.id)
                    syncedCount++
                }
            }

            syncProfileNow()
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun syncProfileNow() {
        val remote = firestoreSync ?: return
        if (userId.isBlank()) return
        val prefs = prefsStore.preferencesFlow.first()
        val userBal = dao.getWalletBalanceUsd(ReliefDao.WALLET_USER_ID)
        val adminBal = dao.getWalletBalanceUsd(ReliefDao.WALLET_ADMIN_POOL_ID)
        remote.upsertUserProfile(
            userId = userId,
            displayName = userDisplayName,
            preferences = prefs,
            balances = WalletBalances(userWalletUsd = userBal, adminPoolUsd = adminBal)
        )
    }

    suspend fun deleteDonation(donationId: String) = withContext(Dispatchers.IO) {
        dao.deleteDonationById(donationId)
        if (firestoreSync != null && userId.isNotBlank()) {
            firestoreSync.deleteDonation(userId, donationId)
        }
    }

    suspend fun setRecurringPaused(donationId: String, paused: Boolean) = withContext(Dispatchers.IO) {
        val status = if (paused) "Monthly Pledge Paused" else "Active Monthly Direct Transfer"
        dao.updateDonationPauseState(donationId, paused, status, SyncStatus.PENDING_SYNC.name)
        val updated = dao.getAllDonationsOnce().firstOrNull { it.id == donationId }
        if (updated != null && firestoreSync != null && userId.isNotBlank()) {
            if (firestoreSync.pushDonation(userId, updated).isSuccess) {
                dao.markDonationSynced(donationId)
            }
        }
    }

    suspend fun cancelRecurring(donationId: String) = withContext(Dispatchers.IO) {
        dao.cancelRecurringDonation(donationId, SyncStatus.PENDING_SYNC.name)
        val updated = dao.getAllDonationsOnce().firstOrNull { it.id == donationId }
        if (updated != null && firestoreSync != null && userId.isNotBlank()) {
            if (firestoreSync.pushDonation(userId, updated).isSuccess) {
                dao.markDonationSynced(donationId)
            }
        }
    }

    suspend fun setPreferredCurrency(currency: SupportedCurrency) {
        prefsStore.setPreferredCurrency(currency)
        syncProfileNow()
    }

    suspend fun resetCurrencyToDeviceLocale() {
        prefsStore.resetCurrencyToDeviceLocale()
        syncProfileNow()
    }

    suspend fun setQuietAnonymousDefault(enabled: Boolean) {
        prefsStore.setQuietAnonymousDefault(enabled)
        syncProfileNow()
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        prefsStore.setThemePreference(theme)
    }

    suspend fun completeOnboarding(
        currency: SupportedCurrency,
        quietAnonymousDefault: Boolean,
        monthlyGivingGoalUsd: Double,
        reminderCadence: ReminderCadence
    ) {
        prefsStore.setPreferredCurrency(currency)
        prefsStore.setQuietAnonymousDefault(quietAnonymousDefault)
        prefsStore.setNotificationPreferences(
            monthlyGivingGoalUsd = monthlyGivingGoalUsd,
            reminderCadence = reminderCadence
        )
        prefsStore.setHasCompletedOnboarding(true)
        syncProfileNow()
    }

    suspend fun updateAdminSettlementDetails(
        walletId: String,
        accountTitle: String,
        bankName: String,
        accountNumber: String,
        payoutChannel: PakistaniPayoutChannel = PakistaniPayoutChannel.JAZZCASH
    ) {
        prefsStore.updateAdminSettlementDetails(
            walletId = walletId,
            accountTitle = accountTitle,
            bankName = bankName,
            accountNumber = accountNumber,
            payoutChannel = payoutChannel
        )
        syncProfileNow()
    }

    suspend fun updateNotificationPreferences(
        notificationsEnabled: Boolean? = null,
        recurringRemindersEnabled: Boolean? = null,
        supportedCampaignUpdatesEnabled: Boolean? = null,
        worldReliefUpdatesEnabled: Boolean? = null,
        reminderCadence: ReminderCadence? = null,
        monthlyGivingGoalUsd: Double? = null
    ) {
        prefsStore.setNotificationPreferences(
            notificationsEnabled = notificationsEnabled,
            recurringRemindersEnabled = recurringRemindersEnabled,
            supportedCampaignUpdatesEnabled = supportedCampaignUpdatesEnabled,
            worldReliefUpdatesEnabled = worldReliefUpdatesEnabled,
            reminderCadence = reminderCadence,
            monthlyGivingGoalUsd = monthlyGivingGoalUsd
        )
        syncProfileNow()
    }
}
