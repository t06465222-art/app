package com.example.notifications

import android.app.job.JobParameters
import android.app.job.JobService
import com.example.data.local.ReliefDatabase
import com.example.data.local.ReliefSeedData
import com.example.data.local.UserPreferencesDataStore
import com.example.model.MonthlyContributionSummary
import com.example.model.PersonalImpactStats
import com.example.util.ReliefNotificationEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReliefReminderJobService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        activeJob = serviceScope.launch {
            try {
                val context = applicationContext
                val prefsStore = UserPreferencesDataStore(context)
                val preferences = prefsStore.preferencesFlow.first()

                if (!preferences.notificationsEnabled ||
                    !ReliefNotificationHelper.hasNotificationPermission(context)
                ) {
                    return@launch
                }

                val dao = ReliefDatabase.getInstance(context).reliefDao()
                if (dao.getCampaignCount() == 0) {
                    val now = System.currentTimeMillis()
                    dao.insertCampaigns(ReliefSeedData.initialCampaigns())
                    dao.insertImpactEvents(ReliefSeedData.initialImpactEvents(now))
                    dao.insertFxRates(ReliefSeedData.initialFxRates(now))
                }

                val campaigns = dao.observeCampaigns().first().map { it.toDomain() }
                val donations = dao.observeDonations().first().map { it.toDomain() }
                val impactEvents = dao.observeImpactEvents().first().map { it.toDomain() }
                val fxRates = dao.observeFxRates().first()
                val totalUsd = dao.observeTotalSettledUsd().first()
                val totalUnits = dao.observeTotalUnitsFunded().first()
                val giftCount = dao.observeDonationCount().first()
                val monthlyRows = dao.observeMonthlyContributionTotals().first()

                val personalStats = PersonalImpactStats(
                    totalSettledUsd = totalUsd,
                    totalUnitsFunded = totalUnits,
                    totalGiftsCount = giftCount,
                    mealsEquivalent = (totalUsd / 1.50).toInt(),
                    monthlyHistory = monthlyRows.map { row ->
                        MonthlyContributionSummary(
                            monthKey = row.monthKey,
                            displayLabel = row.monthKey,
                            totalUsd = row.totalUsd,
                            totalUnits = row.totalUnits,
                            giftCount = row.giftCount
                        )
                    }
                )

                val preferredCurrency = preferences.preferredCurrency
                val rateFromUsd = fxRates
                    .firstOrNull { it.currencyCode == preferredCurrency.code }
                    ?.rateFromUsd
                    ?: preferredCurrency.fallbackRateFromUsd

                val payloads = ReliefNotificationEngine.buildEnabledPayloads(
                    preferences = preferences,
                    personalStats = personalStats,
                    donations = donations,
                    campaigns = campaigns,
                    impactEvents = impactEvents,
                    rateFromUsd = rateFromUsd
                )

                payloads.forEach { payload ->
                    ReliefNotificationHelper.postNotification(context, payload)
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
