package com.example.util

import com.example.model.Campaign
import com.example.model.DonationFrequency
import com.example.model.DonationRecord
import com.example.model.DonorPreferences
import com.example.model.ImpactEvent
import com.example.model.PersonalImpactStats
import com.example.model.SupportedCurrency
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NotificationTopic {
    RECURRING_GOAL,
    SUPPORTED_CAMPAIGN_UPDATE,
    WORLD_RELIEF_DISPATCH
}

data class ReliefNotificationPayload(
    val notificationId: Int,
    val channelId: String,
    val topic: NotificationTopic,
    val title: String,
    val body: String,
    val targetRoute: String,
    val campaignId: String? = null
)

object ReliefNotificationEngine {

    const val CHANNEL_RECURRING_GOALS = "quiet_relief_recurring_goals"
    const val CHANNEL_CAMPAIGN_UPDATES = "quiet_relief_campaign_updates"
    const val CHANNEL_WORLD_DISPATCH = "quiet_relief_world_dispatches"

    fun buildRecurringGoalReminder(
        personalStats: PersonalImpactStats,
        donations: List<DonationRecord>,
        monthlyGoalUsd: Double,
        currency: SupportedCurrency,
        rateFromUsd: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): ReliefNotificationPayload {
        val currentMonthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(nowMillis))
        val thisMonthUsd = personalStats.monthlyHistory
            .firstOrNull { it.monthKey == currentMonthKey }
            ?.totalUsd ?: 0.0

        val activeRecurringCount = donations.count {
            it.frequency == DonationFrequency.MONTHLY && !it.isPaused
        }
        val safeGoalUsd = monthlyGoalUsd.coerceAtLeast(10.0)
        val progressPercent = ((thisMonthUsd / safeGoalUsd) * 100.0).toInt().coerceIn(0, 100)
        val remainingUsd = (safeGoalUsd - thisMonthUsd).coerceAtLeast(0.0)

        val title = if (thisMonthUsd >= safeGoalUsd) {
            "Monthly Relief Goal Reached"
        } else {
            "Gentle Recurring Goal Check-In"
        }

        val body = if (thisMonthUsd >= safeGoalUsd) {
            val pledgeNote = if (activeRecurringCount > 0) {
                "with $activeRecurringCount active monthly ${if (activeRecurringCount == 1) "pledge" else "pledges"} "
            } else ""
            "Your ${currency.formatFromUsd(thisMonthUsd, rateFromUsd)} this month ${pledgeNote}has met your ${currency.formatFromUsd(safeGoalUsd, rateFromUsd)} goal. Families in Pakistan thank you."
        } else if (activeRecurringCount > 0) {
            "You're at $progressPercent% of your ${currency.formatFromUsd(safeGoalUsd, rateFromUsd)} monthly goal ($activeRecurringCount active monthly ${if (activeRecurringCount == 1) "pledge" else "pledges"}). Just ${currency.formatFromUsd(remainingUsd, rateFromUsd)} left to complete this month's impact."
        } else {
            "You've contributed ${currency.formatFromUsd(thisMonthUsd, rateFromUsd)} toward your ${currency.formatFromUsd(safeGoalUsd, rateFromUsd)} monthly goal ($progressPercent%). Even one quiet 1-click gift funds vital rations."
        }

        return ReliefNotificationPayload(
            notificationId = 4101,
            channelId = CHANNEL_RECURRING_GOALS,
            topic = NotificationTopic.RECURRING_GOAL,
            title = title,
            body = body,
            targetRoute = "ledger"
        )
    }

    fun buildSupportedCampaignUpdate(
        donations: List<DonationRecord>,
        campaigns: List<Campaign>,
        impactEvents: List<ImpactEvent>,
        currency: SupportedCurrency,
        rateFromUsd: Double
    ): ReliefNotificationPayload {
        val supportedIds = donations.map { it.campaignId }.toSet()
        val supportedCampaign = campaigns.firstOrNull { it.id in supportedIds }
            ?: campaigns.firstOrNull()

        if (supportedCampaign == null) {
            return ReliefNotificationPayload(
                notificationId = 4102,
                channelId = CHANNEL_CAMPAIGN_UPDATES,
                topic = NotificationTopic.SUPPORTED_CAMPAIGN_UPDATE,
                title = "Campaign Field Update",
                body = "Your supported relief programs continue delivering verified aid parcels.",
                targetRoute = "impact"
            )
        }

        val latestEvent = impactEvents.firstOrNull { it.campaignId == supportedCampaign.id }
        val isSupportedByDonor = supportedCampaign.id in supportedIds
        val title = if (isSupportedByDonor) {
            "Supported Cause Update · ${supportedCampaign.progressPercent}%"
        } else {
            "Priority Relief Update · ${supportedCampaign.region}"
        }

        val raisedFormatted = currency.formatFromUsd(supportedCampaign.raisedUsd, rateFromUsd)
        val body = buildString {
            append("${supportedCampaign.title} in ${supportedCampaign.region} has reached $raisedFormatted ")
            append("(${supportedCampaign.unitsDelivered} ${supportedCampaign.unitLabel}s delivered). ")
            if (latestEvent != null) {
                append(latestEvent.milestoneTitle)
            } else {
                append("Thank you for standing quietly with families in ${supportedCampaign.country}.")
            }
        }

        return ReliefNotificationPayload(
            notificationId = 4102,
            channelId = CHANNEL_CAMPAIGN_UPDATES,
            topic = NotificationTopic.SUPPORTED_CAMPAIGN_UPDATE,
            title = title,
            body = body,
            targetRoute = "campaign/${supportedCampaign.id}",
            campaignId = supportedCampaign.id
        )
    }

    fun buildWorldReliefDispatch(
        campaigns: List<Campaign>,
        impactEvents: List<ImpactEvent>,
        currency: SupportedCurrency,
        rateFromUsd: Double
    ): ReliefNotificationPayload {
        val totalRaisedUsd = campaigns.sumOf { it.raisedUsd }
        val totalUnits = campaigns.sumOf { it.unitsDelivered }
        val totalDonors = campaigns.sumOf { it.activeDonorsCount }
        val latestEvent = impactEvents.firstOrNull()

        val title = if (latestEvent != null) {
            "World Relief Dispatch · ${latestEvent.region}"
        } else {
            "World Relief Pool · 38 Countries"
        }

        val body = buildString {
            append("$totalDonors global donors have pooled ${currency.formatFromUsd(totalRaisedUsd, rateFromUsd)} ")
            append("($totalUnits verified units). ")
            if (latestEvent != null) {
                append("${latestEvent.milestoneTitle}.")
            } else {
                append("Tap to view live international dispatches across Pakistan.")
            }
        }

        return ReliefNotificationPayload(
            notificationId = 4103,
            channelId = CHANNEL_WORLD_DISPATCH,
            topic = NotificationTopic.WORLD_RELIEF_DISPATCH,
            title = title,
            body = body,
            targetRoute = "impact"
        )
    }

    fun buildEnabledPayloads(
        preferences: DonorPreferences,
        personalStats: PersonalImpactStats,
        donations: List<DonationRecord>,
        campaigns: List<Campaign>,
        impactEvents: List<ImpactEvent>,
        rateFromUsd: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ReliefNotificationPayload> {
        if (!preferences.notificationsEnabled) return emptyList()
        val currency = preferences.preferredCurrency
        return buildList {
            if (preferences.recurringRemindersEnabled) {
                add(
                    buildRecurringGoalReminder(
                        personalStats = personalStats,
                        donations = donations,
                        monthlyGoalUsd = preferences.monthlyGivingGoalUsd,
                        currency = currency,
                        rateFromUsd = rateFromUsd,
                        nowMillis = nowMillis
                    )
                )
            }
            if (preferences.supportedCampaignUpdatesEnabled &&
                (donations.isNotEmpty() || campaigns.isNotEmpty())
            ) {
                add(
                    buildSupportedCampaignUpdate(
                        donations = donations,
                        campaigns = campaigns,
                        impactEvents = impactEvents,
                        currency = currency,
                        rateFromUsd = rateFromUsd
                    )
                )
            }
            if (preferences.worldReliefUpdatesEnabled && campaigns.isNotEmpty()) {
                add(
                    buildWorldReliefDispatch(
                        campaigns = campaigns,
                        impactEvents = impactEvents,
                        currency = currency,
                        rateFromUsd = rateFromUsd
                    )
                )
            }
        }
    }
}
