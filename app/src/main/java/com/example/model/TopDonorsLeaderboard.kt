package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LeaderboardScope(val label: String) {
    ALL_TIME("All Time"),
    THIS_MONTH("This Month")
}

data class AnonymousDonorEntry(
    val id: String,
    val rank: Int,
    val anonymousHandle: String,
    val regionTag: String,
    val badgeTitle: String,
    val totalContributedUsd: Double,
    val unitsFunded: Int,
    val giftsCount: Int,
    val isCurrentUser: Boolean = false
)

data class TopDonorsLeaderboardState(
    val scope: LeaderboardScope,
    val entries: List<AnonymousDonorEntry>,
    val currentUserEntry: AnonymousDonorEntry?,
    val nextRankEntry: AnonymousDonorEntry?,
    val amountToNextRankUsd: Double,
    val totalCommunityDonors: Int
)

object TopDonorsLeaderboardEngine {

    private data class SeedDonorProfile(
        val id: String,
        val anonymousHandle: String,
        val regionTag: String,
        val badgeTitle: String,
        val allTimeUsd: Double,
        val allTimeUnits: Int,
        val allTimeGifts: Int,
        val monthlyUsd: Double,
        val monthlyUnits: Int,
        val monthlyGifts: Int
    )

    private val seedProfiles = listOf(
        SeedDonorProfile(
            id = "anon_408",
            anonymousHandle = "Quiet Steward #408",
            regionTag = "UK · GBP",
            badgeTitle = "Cornerstone Patron",
            allTimeUsd = 18450.0,
            allTimeUnits = 576,
            allTimeGifts = 24,
            monthlyUsd = 2400.0,
            monthlyUnits = 75,
            monthlyGifts = 3
        ),
        SeedDonorProfile(
            id = "anon_912",
            anonymousHandle = "Silent Crescent #912",
            regionTag = "UAE · AED",
            badgeTitle = "Widow Ration Ally",
            allTimeUsd = 14200.0,
            allTimeUnits = 443,
            allTimeGifts = 19,
            monthlyUsd = 1850.0,
            monthlyUnits = 58,
            monthlyGifts = 2
        ),
        SeedDonorProfile(
            id = "anon_274",
            anonymousHandle = "Pine Hearth #274",
            regionTag = "USA · USD",
            badgeTitle = "Education Pillar",
            allTimeUsd = 11680.0,
            allTimeUnits = 292,
            allTimeGifts = 16,
            monthlyUsd = 1520.0,
            monthlyUnits = 38,
            monthlyGifts = 2
        ),
        SeedDonorProfile(
            id = "anon_631",
            anonymousHandle = "Indus Guardian #631",
            regionTag = "Pakistan · PKR",
            badgeTitle = "Field Sustainer",
            allTimeUsd = 8940.0,
            allTimeUnits = 358,
            allTimeGifts = 21,
            monthlyUsd = 1120.0,
            monthlyUnits = 45,
            monthlyGifts = 3
        ),
        SeedDonorProfile(
            id = "anon_155",
            anonymousHandle = "Cedar Dawn #155",
            regionTag = "Canada · CAD",
            badgeTitle = "Medical Responder",
            allTimeUsd = 6750.0,
            allTimeUnits = 270,
            allTimeGifts = 14,
            monthlyUsd = 860.0,
            monthlyUnits = 34,
            monthlyGifts = 2
        ),
        SeedDonorProfile(
            id = "anon_519",
            anonymousHandle = "Alpine Mercy #519",
            regionTag = "Swiss · CHF",
            badgeTitle = "Dignity Supporter",
            allTimeUsd = 4320.0,
            allTimeUnits = 135,
            allTimeGifts = 11,
            monthlyUsd = 540.0,
            monthlyUnits = 17,
            monthlyGifts = 1
        ),
        SeedDonorProfile(
            id = "anon_803",
            anonymousHandle = "Riyadh Lantern #803",
            regionTag = "Saudi · SAR",
            badgeTitle = "Clean Water Ally",
            allTimeUsd = 2640.0,
            allTimeUnits = 146,
            allTimeGifts = 9,
            monthlyUsd = 320.0,
            monthlyUnits = 18,
            monthlyGifts = 1
        ),
        SeedDonorProfile(
            id = "anon_347",
            anonymousHandle = "Thames Neighbor #347",
            regionTag = "EU · EUR",
            badgeTitle = "Community Builder",
            allTimeUsd = 1180.0,
            allTimeUnits = 47,
            allTimeGifts = 6,
            monthlyUsd = 150.0,
            monthlyUnits = 6,
            monthlyGifts = 1
        ),
        SeedDonorProfile(
            id = "anon_722",
            anonymousHandle = "Swat Scholar #722",
            regionTag = "Singapore · SGD",
            badgeTitle = "Monthly Contributor",
            allTimeUsd = 480.0,
            allTimeUnits = 12,
            allTimeGifts = 4,
            monthlyUsd = 80.0,
            monthlyUnits = 2,
            monthlyGifts = 1
        )
    )

    fun build(
        scope: LeaderboardScope,
        personalStats: PersonalImpactStats,
        preferences: DonorPreferences,
        nowMillis: Long = System.currentTimeMillis()
    ): TopDonorsLeaderboardState {
        val currentMonthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(nowMillis))
        val userMonthSummary = personalStats.monthlyHistory.firstOrNull { it.monthKey == currentMonthKey }

        val userUsd = when (scope) {
            LeaderboardScope.ALL_TIME -> personalStats.totalSettledUsd
            LeaderboardScope.THIS_MONTH -> userMonthSummary?.totalUsd ?: 0.0
        }
        val userUnits = when (scope) {
            LeaderboardScope.ALL_TIME -> personalStats.totalUnitsFunded
            LeaderboardScope.THIS_MONTH -> userMonthSummary?.totalUnits ?: 0
        }
        val userGifts = when (scope) {
            LeaderboardScope.ALL_TIME -> personalStats.totalGiftsCount
            LeaderboardScope.THIS_MONTH -> userMonthSummary?.giftCount ?: 0
        }

        val combinedUnranked = seedProfiles.map { profile ->
            val usd = if (scope == LeaderboardScope.ALL_TIME) profile.allTimeUsd else profile.monthlyUsd
            val units = if (scope == LeaderboardScope.ALL_TIME) profile.allTimeUnits else profile.monthlyUnits
            val gifts = if (scope == LeaderboardScope.ALL_TIME) profile.allTimeGifts else profile.monthlyGifts
            AnonymousDonorEntry(
                id = profile.id,
                rank = 0,
                anonymousHandle = profile.anonymousHandle,
                regionTag = profile.regionTag,
                badgeTitle = profile.badgeTitle,
                totalContributedUsd = usd,
                unitsFunded = units,
                giftsCount = gifts,
                isCurrentUser = false
            )
        }.toMutableList()

        if (userUsd > 0.0) {
            val userBadge = when {
                userUsd >= 5000.0 -> "Cornerstone Patron"
                userUsd >= 1000.0 -> "Field Sustainer"
                userUsd >= 250.0 -> "Community Builder"
                else -> "Active Contributor"
            }
            combinedUnranked.add(
                AnonymousDonorEntry(
                    id = "anon_current_user",
                    rank = 0,
                    anonymousHandle = "You (Anonymous)",
                    regionTag = "${preferences.detectedLocaleCountry} · ${preferences.preferredCurrency.code}",
                    badgeTitle = userBadge,
                    totalContributedUsd = userUsd,
                    unitsFunded = userUnits,
                    giftsCount = userGifts,
                    isCurrentUser = true
                )
            )
        }

        val ranked = combinedUnranked
            .sortedWith(
                compareByDescending<AnonymousDonorEntry> { it.totalContributedUsd }
                    .thenByDescending { it.unitsFunded }
                    .thenBy { if (it.isCurrentUser) 0 else 1 }
            )
            .mapIndexed { index, entry ->
                entry.copy(rank = index + 1)
            }

        val currentUserEntry = ranked.firstOrNull { it.isCurrentUser }
        val nextRankEntry = if (currentUserEntry != null && currentUserEntry.rank > 1) {
            ranked.getOrNull(currentUserEntry.rank - 2)
        } else if (currentUserEntry == null) {
            ranked.lastOrNull()
        } else {
            null
        }

        val amountToNextRankUsd = when {
            currentUserEntry == null -> nextRankEntry?.totalContributedUsd?.coerceAtLeast(10.0) ?: 25.0
            nextRankEntry == null -> 0.0
            else -> (nextRankEntry.totalContributedUsd - currentUserEntry.totalContributedUsd + 1.0)
                .coerceAtLeast(1.0)
        }

        return TopDonorsLeaderboardState(
            scope = scope,
            entries = ranked,
            currentUserEntry = currentUserEntry,
            nextRankEntry = nextRankEntry,
            amountToNextRankUsd = amountToNextRankUsd,
            totalCommunityDonors = 6689 + if (userGifts > 0) 1 else 0
        )
    }
}
