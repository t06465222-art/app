package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class MonthlyContributionRow(
    val monthKey: String,
    val totalUsd: Double,
    val totalUnits: Int,
    val giftCount: Int
)

@Dao
interface ReliefDao {

    @Query("SELECT * FROM campaigns ORDER BY CASE urgencyName WHEN 'CRITICAL' THEN 0 WHEN 'ACTIVE' THEN 1 ELSE 2 END, raisedUsd DESC")
    fun observeCampaigns(): Flow<List<CampaignEntity>>

    @Query("SELECT * FROM campaigns WHERE id = :campaignId LIMIT 1")
    suspend fun getCampaignById(campaignId: String): CampaignEntity?

    @Query("SELECT COUNT(*) FROM campaigns")
    suspend fun getCampaignCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCampaigns(campaigns: List<CampaignEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCampaign(campaign: CampaignEntity)

    @Query(
        """
        UPDATE campaigns
        SET raisedUsd = raisedUsd + :addedUsd,
            unitsDelivered = unitsDelivered + :addedUnits,
            activeDonorsCount = activeDonorsCount + 1
        WHERE id = :campaignId
        """
    )
    suspend fun incrementCampaignProgress(campaignId: String, addedUsd: Double, addedUnits: Int)

    @Query("SELECT * FROM donations ORDER BY timestampMillis DESC")
    fun observeDonations(): Flow<List<DonationEntity>>

    @Query("SELECT * FROM donations ORDER BY timestampMillis DESC")
    suspend fun getAllDonationsOnce(): List<DonationEntity>

    @Query("SELECT * FROM donations WHERE syncStatusName = 'PENDING_SYNC' ORDER BY timestampMillis ASC")
    suspend fun getPendingDonations(): List<DonationEntity>

    @Query("UPDATE donations SET syncStatusName = 'SYNCED' WHERE id = :donationId")
    suspend fun markDonationSynced(donationId: String)

    @Query("SELECT COALESCE(SUM(settledUsd), 0.0) FROM donations")
    fun observeTotalSettledUsd(): Flow<Double>

    @Query("SELECT COALESCE(SUM(unitsFunded), 0) FROM donations")
    fun observeTotalUnitsFunded(): Flow<Int>

    @Query("SELECT COUNT(*) FROM donations")
    fun observeDonationCount(): Flow<Int>

    @Query(
        """
        SELECT strftime('%Y-%m', timestampMillis / 1000, 'unixepoch', 'localtime') AS monthKey,
               COALESCE(SUM(settledUsd), 0.0) AS totalUsd,
               COALESCE(SUM(unitsFunded), 0) AS totalUnits,
               COUNT(*) AS giftCount
        FROM donations
        GROUP BY monthKey
        ORDER BY monthKey ASC
        """
    )
    fun observeMonthlyContributionTotals(): Flow<List<MonthlyContributionRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDonation(donation: DonationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDonations(donations: List<DonationEntity>)

    @Query("DELETE FROM donations WHERE id = :donationId")
    suspend fun deleteDonationById(donationId: String)

    @Query("DELETE FROM donations")
    suspend fun clearAllDonations()

    @Query("UPDATE donations SET isPaused = :paused, status = :status, syncStatusName = :syncStatusName WHERE id = :donationId")
    suspend fun updateDonationPauseState(
        donationId: String,
        paused: Boolean,
        status: String,
        syncStatusName: String = "PENDING_SYNC"
    )

    @Query("UPDATE donations SET frequencyName = 'ONE_TIME', status = 'Recurring Cancelled', isPaused = 1, syncStatusName = :syncStatusName WHERE id = :donationId")
    suspend fun cancelRecurringDonation(
        donationId: String,
        syncStatusName: String = "PENDING_SYNC"
    )

    @Query("SELECT * FROM impact_events ORDER BY timestampMillis DESC")
    fun observeImpactEvents(): Flow<List<ImpactEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImpactEvents(events: List<ImpactEventEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImpactEvent(event: ImpactEventEntity)

    @Query("SELECT * FROM fx_rates")
    fun observeFxRates(): Flow<List<FxRateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFxRates(rates: List<FxRateEntity>)

    // Wallet & Admin Pool operations
    @Query("SELECT COUNT(*) FROM wallet_accounts")
    suspend fun getWalletCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWalletAccounts(accounts: List<WalletAccountEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWalletAccount(account: WalletAccountEntity)

    @Query("SELECT COALESCE((SELECT balanceUsd FROM wallet_accounts WHERE id = :walletId LIMIT 1), 0.0)")
    fun observeWalletBalanceUsd(walletId: String): Flow<Double>

    @Query("SELECT COALESCE((SELECT balanceUsd FROM wallet_accounts WHERE id = :walletId LIMIT 1), 0.0)")
    suspend fun getWalletBalanceUsd(walletId: String): Double

    @Query("UPDATE wallet_accounts SET balanceUsd = balanceUsd + :deltaUsd, updatedAtMillis = :updatedAt WHERE id = :walletId")
    suspend fun adjustWalletBalance(walletId: String, deltaUsd: Double, updatedAt: Long)

    @Query("DELETE FROM wallet_accounts")
    suspend fun clearAllWallets()

    @Query("SELECT * FROM admin_payouts ORDER BY timestampMillis DESC")
    fun observeAdminPayouts(): Flow<List<AdminPayoutEntity>>

    @Query("SELECT * FROM admin_payouts WHERE syncStatusName = 'PENDING_SYNC' ORDER BY timestampMillis ASC")
    suspend fun getPendingPayouts(): List<AdminPayoutEntity>

    @Query("UPDATE admin_payouts SET syncStatusName = 'SYNCED' WHERE id = :payoutId")
    suspend fun markPayoutSynced(payoutId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdminPayout(payout: AdminPayoutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayouts(payouts: List<AdminPayoutEntity>)

    @Query("DELETE FROM admin_payouts")
    suspend fun clearAllPayouts()

    @Query(
        """
        SELECT (SELECT COUNT(*) FROM donations WHERE syncStatusName = 'PENDING_SYNC')
             + (SELECT COUNT(*) FROM admin_payouts WHERE syncStatusName = 'PENDING_SYNC')
        """
    )
    fun observePendingSyncCount(): Flow<Int>

    @Transaction
    suspend fun clearUserDataForSignOut() {
        clearAllDonations()
        clearAllPayouts()
        clearAllWallets()
    }

    @Transaction
    suspend fun recordWalletTransferTransaction(
        deductUserWallet: Boolean,
        donation: DonationEntity,
        impactEvent: ImpactEventEntity
    ) {
        val now = donation.timestampMillis
        if (deductUserWallet) {
            val currentUserBalance = getWalletBalanceUsd(WALLET_USER_ID)
            if (currentUserBalance + 0.0001 < donation.settledUsd) {
                throw IllegalStateException("Insufficient In-App Wallet balance. Top up your wallet first.")
            }
            adjustWalletBalance(WALLET_USER_ID, -donation.settledUsd, now)
        }
        // Every user donation credits the Admin Charity Wallet Pool
        adjustWalletBalance(WALLET_ADMIN_POOL_ID, donation.settledUsd, now)
        insertDonation(donation)
        incrementCampaignProgress(
            campaignId = donation.campaignId,
            addedUsd = donation.settledUsd,
            addedUnits = donation.unitsFunded
        )
        insertImpactEvent(impactEvent)
    }

    @Transaction
    suspend fun executeAdminPayoutToOwnAccount(
        payout: AdminPayoutEntity
    ) {
        val currentAdminPool = getWalletBalanceUsd(WALLET_ADMIN_POOL_ID)
        if (currentAdminPool <= 0.0 || payout.amountUsd > currentAdminPool + 0.0001) {
            throw IllegalStateException("Admin Charity Wallet has no available balance to transfer.")
        }
        adjustWalletBalance(WALLET_ADMIN_POOL_ID, -payout.amountUsd, payout.timestampMillis)
        insertAdminPayout(payout)
    }

    companion object {
        const val WALLET_USER_ID = "user_wallet"
        const val WALLET_ADMIN_POOL_ID = "admin_pool"
    }
}
