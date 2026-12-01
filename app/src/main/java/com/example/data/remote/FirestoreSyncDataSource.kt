package com.example.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.local.AdminPayoutEntity
import com.example.data.local.CampaignEntity
import com.example.data.local.DonationEntity
import com.example.model.DonorPreferences
import com.example.model.PakistaniPayoutChannel
import com.example.model.ReminderCadence
import com.example.model.SupportedCurrency
import com.example.model.SyncStatus
import com.example.model.WalletBalances
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfileDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Quiet Relief Donor",
    val preferredCurrencyCode: String = SupportedCurrency.USD.code,
    val quietAnonymousDefault: Boolean = true,
    val hasCompletedOnboarding: Boolean = false,
    val monthlyGivingGoalUsd: Double = 100.0,
    val reminderCadence: String = ReminderCadence.WEEKLY.name,
    val notificationsEnabled: Boolean = true,
    val recurringRemindersEnabled: Boolean = true,
    val supportedCampaignUpdatesEnabled: Boolean = true,
    val worldReliefUpdatesEnabled: Boolean = true,
    val userWalletUsd: Double = 250.0,
    val adminPoolUsd: Double = 0.0,
    val adminWalletId: String = "QR-ADMIN-WALLET-01",
    val adminPayoutChannel: String = PakistaniPayoutChannel.JAZZCASH.name,
    val adminAccountTitle: String = "Quiet Relief Admin Trust",
    val adminBankName: String = PakistaniPayoutChannel.JAZZCASH.institutionName,
    val adminAccountNumber: String = PakistaniPayoutChannel.JAZZCASH.sampleAccountNumber,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreDonationDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campaignId: String = "",
    val campaignTitle: String = "",
    val originalCurrencyCode: String = SupportedCurrency.USD.code,
    val originalAmount: Double = 0.0,
    val operationalTipOriginal: Double = 0.0,
    val fxRateToUsd: Double = 1.0,
    val settledUsd: Double = 0.0,
    val unitsFunded: Int = 1,
    val unitLabel: String = "unit",
    val frequencyName: String = "ONE_TIME",
    val paymentMethodLabel: String = "",
    val maskedLastFour: String = "",
    val quietAnonymous: Boolean = true,
    val dedicationNote: String = "",
    val verificationHash: String = "",
    val status: String = "",
    val timestampMillis: Long = 0L,
    val paused: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity(): DonationEntity = DonationEntity(
        id = id,
        campaignId = campaignId,
        campaignTitle = campaignTitle,
        originalCurrencyCode = originalCurrencyCode,
        originalAmount = originalAmount,
        operationalTipOriginal = operationalTipOriginal,
        fxRateToUsd = fxRateToUsd,
        settledUsd = settledUsd,
        unitsFunded = unitsFunded.coerceAtLeast(1),
        unitLabel = unitLabel,
        frequencyName = frequencyName,
        paymentMethodLabel = paymentMethodLabel,
        maskedLastFour = maskedLastFour,
        isQuietAnonymous = quietAnonymous,
        dedicationNote = dedicationNote,
        verificationHash = verificationHash,
        status = status,
        timestampMillis = timestampMillis,
        isPaused = paused,
        syncStatusName = SyncStatus.SYNCED.name
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreAdminPayoutDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amountUsd: Double = 0.0,
    val displayCurrencyCode: String = SupportedCurrency.USD.code,
    val amountDisplayCurrency: Double = 0.0,
    val amountPkr: Double = 0.0,
    val payoutChannel: String = PakistaniPayoutChannel.JAZZCASH.name,
    val settlementRail: String = PakistaniPayoutChannel.JAZZCASH.settlementRailName,
    val raastTraceId: String = "",
    val destinationAccountTitle: String = "",
    val destinationBankName: String = "",
    val destinationAccountNumber: String = "",
    val verificationHash: String = "",
    val timestampMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toEntity(): AdminPayoutEntity = AdminPayoutEntity(
        id = id,
        amountUsd = amountUsd,
        displayCurrencyCode = displayCurrencyCode,
        amountDisplayCurrency = amountDisplayCurrency,
        amountPkr = amountPkr,
        payoutChannelName = payoutChannel,
        settlementRail = settlementRail,
        raastTraceId = raastTraceId,
        destinationAccountTitle = destinationAccountTitle,
        destinationBankName = destinationBankName,
        destinationAccountNumber = destinationAccountNumber,
        verificationHash = verificationHash,
        timestampMillis = timestampMillis,
        syncStatusName = SyncStatus.SYNCED.name
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreCampaignProgressDto(
    @DocumentId val id: String = "",
    val title: String = "",
    val region: String = "",
    val country: String = "Pakistan",
    val partnerName: String = "",
    val categoryName: String = "",
    val goalUsd: Double = 0.0,
    val raisedUsd: Double = 0.0,
    val unitCostUsd: Double = 1.0,
    val unitLabel: String = "",
    val unitsDelivered: Int = 0,
    val totalUnitsTarget: Int = 1,
    val urgencyName: String = "ACTIVE",
    val verifiedAuditCode: String = "",
    val activeDonorsCount: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class FirestoreSyncDataSource(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<FirestoreUserProfileDto?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch for profile listener" }
        val path = "users/$uid/profile/main"
        emitAll(
            db.collection("users").document(uid).collection("profile").document("main")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(FirestoreUserProfileDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDonations(userId: String): Flow<List<DonationEntity>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch for donations listener" }
        val path = "users/$uid/donations"
        emitAll(
            db.collection("users").document(uid).collection("donations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FirestoreDonationDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePayouts(userId: String): Flow<List<AdminPayoutEntity>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch for payouts listener" }
        val path = "users/$uid/payouts"
        emitAll(
            db.collection("users").document(uid).collection("payouts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FirestoreAdminPayoutDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.toEntity() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCampaignProgress(): Flow<List<FirestoreCampaignProgressDto>> = flow {
        val uid = requireUserId()
        val path = "campaigns"
        emitAll(
            db.collection("campaigns")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FirestoreCampaignProgressDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        userId: String,
        displayName: String,
        preferences: DonorPreferences,
        balances: WalletBalances
    ): Result<Unit> {
        val docPath = "users/$userId/profile/main"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            val docRef = db.collection("users").document(uid).collection("profile").document("main")
            val safeName = displayName.trim().ifBlank { "Quiet Relief Donor" }.take(80)
            val safeWalletId = preferences.adminWalletId.trim().ifBlank { "QR-ADMIN-WALLET-01" }.take(48)
            val safeTitle = preferences.adminAccountTitle.trim().ifBlank { "Quiet Relief Admin Trust" }.take(80)
            val safeBank = preferences.adminBankName.trim().ifBlank { preferences.adminPayoutChannel.institutionName }.take(80)
            val safeNumber = preferences.adminAccountNumber.trim()
                .ifBlank { preferences.adminPayoutChannel.sampleAccountNumber }
                .let { if (it.length < 6) "03001234567" else it.take(34) }

            val baseFields = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to safeName,
                "preferredCurrencyCode" to preferences.preferredCurrency.code,
                "quietAnonymousDefault" to preferences.quietAnonymousDefault,
                "hasCompletedOnboarding" to preferences.hasCompletedOnboarding,
                "monthlyGivingGoalUsd" to preferences.monthlyGivingGoalUsd.coerceIn(10.0, 1_000_000.0),
                "reminderCadence" to preferences.reminderCadence.name,
                "notificationsEnabled" to preferences.notificationsEnabled,
                "recurringRemindersEnabled" to preferences.recurringRemindersEnabled,
                "supportedCampaignUpdatesEnabled" to preferences.supportedCampaignUpdatesEnabled,
                "worldReliefUpdatesEnabled" to preferences.worldReliefUpdatesEnabled,
                "userWalletUsd" to balances.userWalletUsd.coerceIn(0.0, 10_000_000.0),
                "adminPoolUsd" to balances.adminPoolUsd.coerceIn(0.0, 10_000_000.0),
                "adminWalletId" to safeWalletId,
                "adminPayoutChannel" to preferences.adminPayoutChannel.name,
                "adminAccountTitle" to safeTitle,
                "adminBankName" to safeBank,
                "adminAccountNumber" to safeNumber,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(baseFields).await()
            } else {
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun pushDonation(userId: String, donation: DonationEntity): Result<Unit> {
        val docPath = "users/$userId/donations/${donation.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            val docRef = db.collection("users").document(uid).collection("donations").document(donation.id)
            val fields = mutableMapOf<String, Any>(
                "userId" to uid,
                "campaignId" to donation.campaignId,
                "campaignTitle" to donation.campaignTitle.take(120).ifBlank { "Direct Relief" },
                "originalCurrencyCode" to donation.originalCurrencyCode,
                "originalAmount" to donation.originalAmount.coerceIn(0.01, 100_000_000.0),
                "operationalTipOriginal" to donation.operationalTipOriginal.coerceAtLeast(0.0),
                "fxRateToUsd" to donation.fxRateToUsd.coerceAtLeast(0.0001),
                "settledUsd" to donation.settledUsd.coerceIn(0.01, 1_000_000.0),
                "unitsFunded" to donation.unitsFunded.coerceIn(1, 1_000_000),
                "unitLabel" to donation.unitLabel.take(60).ifBlank { "unit" },
                "frequencyName" to donation.frequencyName,
                "paymentMethodLabel" to donation.paymentMethodLabel.take(60).ifBlank { "In-App Wallet" },
                "maskedLastFour" to donation.maskedLastFour.take(8).ifBlank { "1CLK" },
                "quietAnonymous" to donation.isQuietAnonymous,
                "dedicationNote" to donation.dedicationNote.take(140),
                "verificationHash" to donation.verificationHash.take(128).ifBlank { "VERIFIED-HASH" },
                "status" to donation.status.take(60).ifBlank { "Settled" },
                "timestampMillis" to donation.timestampMillis.coerceAtLeast(1L),
                "paused" to donation.isPaused,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(fields).await()
            } else {
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDonation(userId: String, donationId: String): Result<Unit> {
        val docPath = "users/$userId/donations/$donationId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            db.collection("users").document(uid).collection("donations").document(donationId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun pushPayout(userId: String, payout: AdminPayoutEntity): Result<Unit> {
        val docPath = "users/$userId/payouts/${payout.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            val docRef = db.collection("users").document(uid).collection("payouts").document(payout.id)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.success(Unit)
            }
            val safeAcctNumber = payout.destinationAccountNumber.trim()
                .let { if (it.length < 6) "03001234567" else it.take(34) }
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "amountUsd" to payout.amountUsd.coerceIn(0.01, 1_000_000.0),
                "displayCurrencyCode" to payout.displayCurrencyCode,
                "amountDisplayCurrency" to payout.amountDisplayCurrency.coerceAtLeast(0.01),
                "amountPkr" to payout.amountPkr.coerceAtLeast(1.0),
                "payoutChannel" to payout.payoutChannelName,
                "settlementRail" to payout.settlementRail.take(60).ifBlank { "SBP Raast Instant" },
                "raastTraceId" to payout.raastTraceId.take(64).ifBlank { "RAAST-SYNC-0001" },
                "destinationAccountTitle" to payout.destinationAccountTitle.take(80).ifBlank { "Quiet Relief Admin Trust" },
                "destinationBankName" to payout.destinationBankName.take(80).ifBlank { "JazzCash Mobile Wallet" },
                "destinationAccountNumber" to safeAcctNumber,
                "verificationHash" to payout.verificationHash.take(128).ifBlank { "VERIFIED-HASH" },
                "timestampMillis" to payout.timestampMillis.coerceAtLeast(1L),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementCampaignProgress(
        campaign: CampaignEntity,
        addedUsd: Double,
        addedUnits: Int
    ): Result<Unit> {
        val docPath = "campaigns/${campaign.id}"
        return try {
            requireUserId()
            val docRef = db.collection("campaigns").document(campaign.id)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    val prevRaised = snap.getDouble("raisedUsd") ?: campaign.raisedUsd
                    val prevUnits = snap.getLong("unitsDelivered")?.toInt() ?: campaign.unitsDelivered
                    val prevDonors = snap.getLong("activeDonorsCount")?.toInt() ?: campaign.activeDonorsCount
                    tx.update(
                        docRef,
                        mapOf(
                            "raisedUsd" to (prevRaised + addedUsd.coerceAtLeast(0.0)),
                            "unitsDelivered" to (prevUnits + addedUnits.coerceAtLeast(0)),
                            "activeDonorsCount" to (prevDonors + 1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        docRef,
                        mapOf(
                            "title" to campaign.title.take(120),
                            "region" to campaign.region.take(100),
                            "country" to campaign.country.take(60),
                            "partnerName" to campaign.partnerName.take(100),
                            "categoryName" to campaign.categoryName.take(40),
                            "goalUsd" to campaign.goalUsd.coerceAtLeast(1.0),
                            "raisedUsd" to campaign.raisedUsd.coerceAtLeast(0.0),
                            "unitCostUsd" to campaign.unitCostUsd.coerceAtLeast(1.0),
                            "unitLabel" to campaign.unitLabel.take(60),
                            "unitsDelivered" to campaign.unitsDelivered.coerceAtLeast(0),
                            "totalUnitsTarget" to campaign.totalUnitsTarget.coerceAtLeast(1),
                            "urgencyName" to campaign.urgencyName,
                            "verifiedAuditCode" to campaign.verifiedAuditCode.take(40),
                            "activeDonorsCount" to campaign.activeDonorsCount.coerceAtLeast(0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
