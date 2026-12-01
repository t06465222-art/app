package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ReliefRepository
import com.example.data.local.ReliefDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.network.NetworkModule
import com.example.data.remote.FirestoreSyncDataSource
import com.example.model.AdminPayoutRecord
import com.example.model.AnnualGivingAggregator
import com.example.model.Campaign
import com.example.model.CampaignCauseFilter
import com.example.model.CampaignSearchEngine
import com.example.model.CampaignSortOption
import com.example.model.DonationFrequency
import com.example.model.DonationHistoryFilter
import com.example.model.DonationRecord
import com.example.model.DonorPreferences
import com.example.model.FxRatesState
import com.example.model.GoalCelebrationDetector
import com.example.model.ImpactEvent
import com.example.model.PakistaniPayoutChannel
import com.example.model.PaymentMethodType
import com.example.model.PersonalImpactStats
import com.example.model.ReminderCadence
import com.example.model.SupportedCurrency
import com.example.model.ThemePreference
import com.example.model.UrgencyLevel
import com.example.model.WalletBalances
import com.example.notifications.ReliefNotificationHelper
import com.example.util.AnnualSummaryPdfGenerator
import com.example.util.ConnectivityObserver
import com.example.util.NotificationTopic
import com.example.util.ParsedAdminQrPayload
import com.example.util.PaymentSecurity
import com.example.util.ReceiptPdfGenerator
import com.example.util.ReliefNotificationEngine
import com.example.util.ReliefNotificationPayload
import com.example.util.SavedAnnualPdf
import com.example.util.SavedReceiptPdf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CheckoutUiState(
    val isOpen: Boolean = false,
    val selectedCampaign: Campaign? = null,
    val currency: SupportedCurrency = SupportedCurrency.detectFromDeviceLocale(),
    val amountInput: String = "50",
    val frequency: DonationFrequency = DonationFrequency.ONE_TIME,
    val donorCoversFee: Boolean = true,
    val paymentMethod: PaymentMethodType = PaymentMethodType.IN_APP_WALLET,
    val senderWalletOrAccountInput: String = "",
    val transferReferenceInput: String = "",
    val isQuietAnonymous: Boolean = true,
    val dedicationNote: String = "",
    val validationError: String? = null,
    val isProcessing: Boolean = false
)

data class MainUiState(
    val isLoading: Boolean = true,
    val currentUserId: String = "",
    val currentUserDisplayName: String = "",
    val currentUserEmail: String = "",
    val isOnline: Boolean = true,
    val pendingSyncCount: Int = 0,
    val isSyncingNow: Boolean = false,
    val campaigns: List<Campaign> = emptyList(),
    val filteredCampaigns: List<Campaign> = emptyList(),
    val selectedCauseFilter: CampaignCauseFilter = CampaignCauseFilter.ALL,
    val selectedUrgencyFilter: UrgencyLevel? = null,
    val selectedSortOption: CampaignSortOption = CampaignSortOption.PRIORITY,
    val causeCounts: Map<CampaignCauseFilter, Int> = emptyMap(),
    val searchQuery: String = "",
    val impactEvents: List<ImpactEvent> = emptyList(),
    val selectedImpactCampaignId: String? = null,
    val donations: List<DonationRecord> = emptyList(),
    val filteredDonations: List<DonationRecord> = emptyList(),
    val selectedDonationFilter: DonationHistoryFilter = DonationHistoryFilter.ALL,
    val personalImpactStats: PersonalImpactStats = PersonalImpactStats(),
    val walletBalances: WalletBalances = WalletBalances(),
    val adminPayouts: List<AdminPayoutRecord> = emptyList(),
    val fxRates: FxRatesState = FxRatesState(),
    val preferences: DonorPreferences = DonorPreferences(),
    val isCurrencySheetOpen: Boolean = false,
    val completedReceipt: DonationRecord? = null,
    val celebratingGoalCampaign: Campaign? = null,
    val isGeneratingReceiptPdf: Boolean = false,
    val lastSavedReceiptPdf: SavedReceiptPdf? = null,
    val isGeneratingAnnualPdf: Boolean = false,
    val lastSavedAnnualPdf: SavedAnnualPdf? = null,
    val latestInAppReminder: ReliefNotificationPayload? = null,
    val statusMessage: String? = null
)

class QuietReliefViewModel @JvmOverloads constructor(
    application: Application,
    private val currentUserId: String = "",
    private val currentUserDisplayName: String = "Quiet Relief Donor",
    private val currentUserEmail: String = ""
) : AndroidViewModel(application) {

    private val connectivityObserver = ConnectivityObserver(application)

    private val repository: ReliefRepository by lazy {
        val db = ReliefDatabase.getInstance(application)
        val prefs = UserPreferencesDataStore(application)
        val firestoreSync = if (currentUserId.isNotBlank()) {
            FirestoreSyncDataSource(application)
        } else {
            null
        }
        ReliefRepository(
            dao = db.reliefDao(),
            fxApi = NetworkModule.frankfurterService,
            prefsStore = prefs,
            firestoreSync = firestoreSync,
            userId = currentUserId,
            userDisplayName = currentUserDisplayName
        )
    }

    private val selectedCauseFilter = MutableStateFlow(CampaignCauseFilter.ALL)
    private val selectedUrgencyFilter = MutableStateFlow<UrgencyLevel?>(null)
    private val selectedSortOption = MutableStateFlow(CampaignSortOption.PRIORITY)
    private val searchQuery = MutableStateFlow("")
    private val selectedImpactCampaignId = MutableStateFlow<String?>(null)
    private val selectedDonationFilter = MutableStateFlow(DonationHistoryFilter.ALL)
    private val isCurrencySheetOpen = MutableStateFlow(false)
    private val completedReceipt = MutableStateFlow<DonationRecord?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val isInitialized = MutableStateFlow(false)
    private val isGeneratingReceiptPdf = MutableStateFlow(false)
    private val lastSavedReceiptPdf = MutableStateFlow<SavedReceiptPdf?>(null)
    private val isGeneratingAnnualPdf = MutableStateFlow(false)
    private val lastSavedAnnualPdf = MutableStateFlow<SavedAnnualPdf?>(null)
    private val celebratingGoalCampaign = MutableStateFlow<Campaign?>(null)
    private val latestInAppReminder = MutableStateFlow<ReliefNotificationPayload?>(null)
    private val isSyncingNow = MutableStateFlow(false)
    private val previousGoalStates = mutableMapOf<String, Boolean>()
    private var hasCapturedInitialGoalStates = false
    private var cloudSyncJobs: List<Job> = emptyList()

    private val _checkoutState = MutableStateFlow(CheckoutUiState())
    val checkoutState: StateFlow<CheckoutUiState> = _checkoutState.asStateFlow()

    private val campaignControlsFlow = combine(
        selectedCauseFilter,
        selectedUrgencyFilter,
        selectedSortOption,
        searchQuery
    ) { cause, urgency, sort, query ->
        CampaignControls(cause, urgency, sort, query)
    }

    private val filterFlow = combine(
        campaignControlsFlow,
        selectedImpactCampaignId,
        selectedDonationFilter
    ) { controls, impactCampaignId, donationFilter ->
        FilterBundle(controls, impactCampaignId, donationFilter)
    }

    private val pdfFlow = combine(
        isGeneratingReceiptPdf,
        lastSavedReceiptPdf,
        isGeneratingAnnualPdf,
        lastSavedAnnualPdf
    ) { genReceipt, savedReceipt, genAnnual, savedAnnual ->
        PdfBundle(genReceipt, savedReceipt, genAnnual, savedAnnual)
    }

    private val extraUiFlow = combine(
        pdfFlow,
        celebratingGoalCampaign,
        latestInAppReminder,
        connectivityObserver.isOnline,
        isSyncingNow
    ) { pdf, celebrating, reminder, isOnline, syncing ->
        ExtraUiBundle(pdf, celebrating, reminder, isOnline, syncing)
    }

    private val modalFlow = combine(
        isCurrencySheetOpen,
        completedReceipt,
        statusMessage,
        isInitialized,
        extraUiFlow
    ) { currencyOpen, receipt, msg, ready, extra ->
        QuadState(
            currencyOpen = currencyOpen,
            receipt = receipt,
            message = msg,
            ready = ready,
            extra = extra
        )
    }

    private val walletFlow = combine(
        repository.walletBalances,
        repository.adminPayouts,
        repository.pendingSyncCount
    ) { balances, payouts, pendingCount ->
        WalletSyncBundle(balances, payouts, pendingCount)
    }

    private val dataFlow = combine(
        repository.campaigns,
        repository.impactEvents,
        repository.donations,
        repository.personalImpactStats,
        walletFlow
    ) { campaigns, impactEvents, donations, personalStats, walletSync ->
        DataBundle(
            campaigns = campaigns,
            impactEvents = impactEvents,
            donations = donations,
            personalStats = personalStats,
            walletBalances = walletSync.balances,
            adminPayouts = walletSync.payouts,
            pendingSyncCount = walletSync.pendingCount
        )
    }

    val uiState: StateFlow<MainUiState> = combine(
        dataFlow,
        repository.fxRates,
        repository.preferences,
        filterFlow,
        modalFlow
    ) { data, fxRates, prefs, filters, modals ->
        val controls = filters.campaignControls
        val filteredCampaigns = CampaignSearchEngine.filterAndSort(
            campaigns = data.campaigns,
            causeFilter = controls.causeFilter,
            urgencyFilter = controls.urgencyFilter,
            sortOption = controls.sortOption,
            searchQuery = controls.searchQuery
        )
        val causeCounts = CampaignSearchEngine.countByCause(data.campaigns)

        val filteredDonations = when (filters.donationFilter) {
            DonationHistoryFilter.ALL -> data.donations
            DonationHistoryFilter.ONE_TIME -> data.donations.filter { it.frequency == DonationFrequency.ONE_TIME }
            DonationHistoryFilter.MONTHLY -> data.donations.filter { it.frequency == DonationFrequency.MONTHLY }
        }

        MainUiState(
            isLoading = !modals.ready && data.campaigns.isEmpty(),
            currentUserId = currentUserId,
            currentUserDisplayName = currentUserDisplayName,
            currentUserEmail = currentUserEmail,
            isOnline = modals.extra.isOnline,
            pendingSyncCount = data.pendingSyncCount,
            isSyncingNow = modals.extra.isSyncingNow,
            campaigns = data.campaigns,
            filteredCampaigns = filteredCampaigns,
            selectedCauseFilter = controls.causeFilter,
            selectedUrgencyFilter = controls.urgencyFilter,
            selectedSortOption = controls.sortOption,
            causeCounts = causeCounts,
            searchQuery = controls.searchQuery,
            impactEvents = data.impactEvents,
            selectedImpactCampaignId = filters.impactCampaignId,
            donations = data.donations,
            filteredDonations = filteredDonations,
            selectedDonationFilter = filters.donationFilter,
            personalImpactStats = data.personalStats,
            walletBalances = data.walletBalances,
            adminPayouts = data.adminPayouts,
            fxRates = fxRates,
            preferences = prefs,
            isCurrencySheetOpen = modals.currencyOpen,
            completedReceipt = modals.receipt,
            celebratingGoalCampaign = modals.extra.celebratingCampaign,
            isGeneratingReceiptPdf = modals.extra.pdf.isGeneratingReceiptPdf,
            lastSavedReceiptPdf = modals.extra.pdf.lastSavedReceiptPdf,
            isGeneratingAnnualPdf = modals.extra.pdf.isGeneratingAnnualPdf,
            lastSavedAnnualPdf = modals.extra.pdf.lastSavedAnnualPdf,
            latestInAppReminder = modals.extra.latestInAppReminder,
            statusMessage = modals.message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(
            currentUserId = currentUserId,
            currentUserDisplayName = currentUserDisplayName,
            currentUserEmail = currentUserEmail
        )
    )

    init {
        ReliefNotificationHelper.ensureNotificationChannels(getApplication())
        viewModelScope.launch {
            repository.ensureSeeded()
            isInitialized.value = true
            cloudSyncJobs = repository.startCloudListeners(viewModelScope)
            if (connectivityObserver.isOnline.value) {
                repository.syncPendingOperations()
                repository.refreshFxRates()
            }
        }
        viewModelScope.launch {
            var wasOffline = !connectivityObserver.isOnline.value
            connectivityObserver.isOnline.collect { online ->
                if (!online) {
                    wasOffline = true
                } else if (wasOffline) {
                    wasOffline = false
                    syncPendingChanges(announceOnReconnect = true)
                    repository.refreshFxRates()
                }
            }
        }
        viewModelScope.launch {
            repository.preferences.collect { prefs ->
                ReliefNotificationHelper.syncPeriodicSchedule(getApplication(), prefs)
            }
        }
        viewModelScope.launch {
            repository.campaigns.collect { campaigns ->
                if (campaigns.isEmpty()) return@collect
                if (!hasCapturedInitialGoalStates) {
                    campaigns.forEach { previousGoalStates[it.id] = it.isGoalReached }
                    hasCapturedInitialGoalStates = true
                } else {
                    val newlyReached = GoalCelebrationDetector.findNewlyReachedGoalCampaign(
                        previousGoalStates = previousGoalStates,
                        currentCampaigns = campaigns
                    )
                    campaigns.forEach { previousGoalStates[it.id] = it.isGoalReached }
                    if (newlyReached != null) {
                        celebratingGoalCampaign.value = newlyReached
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        cloudSyncJobs.forEach { it.cancel() }
        connectivityObserver.unregister()
    }

    suspend fun prepareForSignOut() {
        cloudSyncJobs.forEach { it.cancel() }
        cloudSyncJobs = emptyList()
        repository.clearUserDataForSignOut()
    }

    fun syncPendingChanges(announceOnReconnect: Boolean = false) {
        if (isSyncingNow.value || currentUserId.isBlank()) return
        if (!connectivityObserver.isOnline.value) {
            statusMessage.value = "Still offline — queued updates remain safe locally."
            return
        }
        viewModelScope.launch {
            isSyncingNow.value = true
            val res = repository.syncPendingOperations()
            isSyncingNow.value = false
            res.onSuccess { syncedCount ->
                if (syncedCount > 0) {
                    statusMessage.value = "Connection restored. Synced $syncedCount pending update(s) to cloud ledger."
                } else if (!announceOnReconnect) {
                    statusMessage.value = "Cloud ledger is up to date."
                }
            }.onFailure { err ->
                if (!announceOnReconnect) {
                    statusMessage.value = err.message ?: "Sync deferred — will retry automatically."
                }
            }
        }
    }

    fun completeOnboarding(
        currency: SupportedCurrency,
        quietAnonymousDefault: Boolean,
        monthlyGivingGoalUsd: Double,
        reminderCadence: ReminderCadence
    ) {
        viewModelScope.launch {
            repository.completeOnboarding(
                currency = currency,
                quietAnonymousDefault = quietAnonymousDefault,
                monthlyGivingGoalUsd = monthlyGivingGoalUsd,
                reminderCadence = reminderCadence
            )
            statusMessage.value = "Giving preferences saved to your profile."
        }
    }

    fun applyScannedQrPayload(payload: ParsedAdminQrPayload) {
        val state = uiState.value
        val targetCampaign = state.campaigns.firstOrNull { it.id == payload.campaignId }
            ?: state.campaigns.firstOrNull()
            ?: return
        val scannedCurrency = SupportedCurrency.fromCode(payload.currencyCode)
        val rate = state.fxRates.rateFor(scannedCurrency)
        val amountLocal = payload.amount?.takeIf { it > 0.0 }
        val amountStr = if (amountLocal != null) {
            if (scannedCurrency.fractionDigits == 0) amountLocal.toInt().toString()
            else "%.0f".format(amountLocal)
        } else {
            val defaultLocal = targetCampaign.unitCostUsd * rate
            if (scannedCurrency.fractionDigits == 0) defaultLocal.toInt().toString()
            else "%.0f".format(defaultLocal)
        }

        _checkoutState.value = CheckoutUiState(
            isOpen = true,
            selectedCampaign = targetCampaign,
            currency = scannedCurrency,
            amountInput = amountStr,
            paymentMethod = PaymentMethodType.IN_APP_WALLET,
            isQuietAnonymous = state.preferences.quietAnonymousDefault
        )
    }

    fun selectCauseFilter(filter: CampaignCauseFilter) {
        selectedCauseFilter.value = filter
    }

    fun selectUrgencyFilter(urgency: UrgencyLevel?) {
        selectedUrgencyFilter.value = urgency
    }

    fun selectSortOption(sortOption: CampaignSortOption) {
        selectedSortOption.value = sortOption
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun resetCampaignFilters() {
        selectedCauseFilter.value = CampaignCauseFilter.ALL
        selectedUrgencyFilter.value = null
        selectedSortOption.value = CampaignSortOption.PRIORITY
        searchQuery.value = ""
    }

    fun selectImpactCampaignFilter(campaignId: String?) {
        selectedImpactCampaignId.value = campaignId
    }

    fun selectDonationFilter(filter: DonationHistoryFilter) {
        selectedDonationFilter.value = filter
    }

    fun openCurrencySheet() {
        isCurrencySheetOpen.value = true
    }

    fun closeCurrencySheet() {
        isCurrencySheetOpen.value = false
    }

    fun setPreferredCurrency(currency: SupportedCurrency) {
        viewModelScope.launch {
            repository.setPreferredCurrency(currency)
            isCurrencySheetOpen.value = false
        }
    }

    fun resetCurrencyToLocale() {
        viewModelScope.launch {
            repository.resetCurrencyToDeviceLocale()
            isCurrencySheetOpen.value = false
        }
    }

    fun setQuietAnonymousDefault(enabled: Boolean) {
        viewModelScope.launch {
            repository.setQuietAnonymousDefault(enabled)
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            repository.setThemePreference(theme)
        }
    }

    fun updateAdminSettlementDetails(
        walletId: String,
        accountTitle: String,
        bankName: String,
        accountNumber: String,
        payoutChannel: PakistaniPayoutChannel = uiState.value.preferences.adminPayoutChannel
    ) {
        val trimmedNumber = accountNumber.trim()
        if (walletId.isBlank() || accountTitle.isBlank() || trimmedNumber.isBlank()) {
            statusMessage.value = "Admin Wallet ID, Account Title, and Destination Account cannot be empty"
            return
        }
        val isMobileWallet = payoutChannel.railType == com.example.model.PayoutRailType.MOBILE_WALLET
        val isPkBank = payoutChannel.railType == com.example.model.PayoutRailType.PAKISTAN_BANK
        if (!PaymentSecurity.isValidPakistaniPayoutDestination(isMobileWallet, isPkBank, trimmedNumber)) {
            statusMessage.value = if (isMobileWallet) {
                "Enter a valid Pakistani mobile number (03XX-XXXXXXX) or PK IBAN for ${payoutChannel.shortLabel}."
            } else {
                "Enter a valid PK IBAN (24 chars starting with PK) or bank account number for ${payoutChannel.shortLabel}."
            }
            return
        }
        viewModelScope.launch {
            repository.updateAdminSettlementDetails(
                walletId = walletId,
                accountTitle = accountTitle,
                bankName = bankName.ifBlank { payoutChannel.institutionName },
                accountNumber = trimmedNumber,
                payoutChannel = payoutChannel
            )
            statusMessage.value = "Updated ${payoutChannel.institutionName} official admin payout destination"
        }
    }

    fun refreshFxRates() {
        viewModelScope.launch {
            val result = repository.refreshFxRates()
            statusMessage.value = if (result.isSuccess) {
                "FX rates synced from ECB reference"
            } else {
                "Using cached ECB & reference rates (offline)"
            }
        }
    }

    fun notifyCopied(label: String) {
        statusMessage.value = "Copied $label to clipboard"
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun topUpUserWallet(amountUsd: Double) {
        if (amountUsd <= 0.0) return
        viewModelScope.launch {
            val state = uiState.value
            val currency = state.preferences.preferredCurrency
            val rate = state.fxRates.rateFor(currency)
            repository.topUpUserWallet(amountUsd).onSuccess {
                statusMessage.value = "Added ${currency.formatFromUsd(amountUsd, rate)} ${currency.code} to your In-App Relief Wallet"
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Unable to add wallet funds"
            }
        }
    }

    fun oneClickWalletTransfer(campaign: Campaign, usdAmount: Double = campaign.unitCostUsd) {
        val state = uiState.value
        val currency = state.preferences.preferredCurrency
        val rate = state.fxRates.rateFor(currency)
        val amountLocal = (usdAmount * rate).coerceAtLeast(1.0)
        if (state.walletBalances.userWalletUsd + 0.0001 < usdAmount) {
            statusMessage.value = "Low In-App Wallet balance (${currency.formatFromUsd(state.walletBalances.userWalletUsd, rate)}). Top up to 1-click transfer."
            openDonationSheet(campaign, usdAmount)
            return
        }
        viewModelScope.launch {
            val result = repository.processDonation(
                campaignId = campaign.id,
                currency = currency,
                baseAmountOriginal = amountLocal,
                donorCoversTransferFee = true,
                rateFromUsd = rate,
                frequency = DonationFrequency.ONE_TIME,
                paymentMethod = PaymentMethodType.IN_APP_WALLET,
                paymentLabelDetail = "In-App Wallet (1-Click)",
                destinationIdentifier = state.preferences.adminWalletId,
                senderReferenceLastFour = "1CLK",
                localeCountry = state.preferences.detectedLocaleCountry,
                isQuietAnonymous = state.preferences.quietAnonymousDefault,
                dedicationNote = ""
            )
            result.onSuccess { receipt ->
                completedReceipt.value = receipt
                if (!connectivityObserver.isOnline.value) {
                    statusMessage.value = "Recorded locally — transfer will sync automatically when online."
                }
            }.onFailure { err ->
                statusMessage.value = err.message ?: "1-Click wallet transfer failed"
            }
        }
    }

    fun transferAdminPoolToOwnAccount(customAmountUsd: Double? = null) {
        val state = uiState.value
        val currency = state.preferences.preferredCurrency
        val rate = state.fxRates.rateFor(currency)
        val pkrRate = state.fxRates.rateFor(SupportedCurrency.PKR)
        val channel = state.preferences.adminPayoutChannel
        val isMobileWallet = channel.railType == com.example.model.PayoutRailType.MOBILE_WALLET
        val isPkBank = channel.railType == com.example.model.PayoutRailType.PAKISTAN_BANK
        if (!PaymentSecurity.isValidPakistaniPayoutDestination(
                isMobileWallet,
                isPkBank,
                state.preferences.adminAccountNumber
            )
        ) {
            statusMessage.value = "Update your ${channel.shortLabel} mobile number or PK IBAN before withdrawing."
            return
        }

        viewModelScope.launch {
            val result = repository.transferAdminPoolToOwnAccount(
                displayCurrency = currency,
                rateFromUsd = rate,
                pkrRateFromUsd = pkrRate,
                preferences = state.preferences,
                customAmountUsd = customAmountUsd
            )
            result.onSuccess { payout ->
                val pkrFormatted = SupportedCurrency.PKR.formatNative(payout.amountPkr, showDecimals = false)
                statusMessage.value = if (connectivityObserver.isOnline.value) {
                    "Official ${payout.payoutChannel.shortLabel} transfer (${payout.raastTraceId}): $pkrFormatted PKR sent to ${payout.destinationAccountNumber}"
                } else {
                    "Queued ${payout.payoutChannel.shortLabel} withdrawal ($pkrFormatted PKR) — will sync & settle when online."
                }
            }.onFailure { err ->
                statusMessage.value = err.message ?: "No funds available in Admin Charity Wallet"
            }
        }
    }

    fun openDonationSheet(campaign: Campaign? = null, initialUsdSuggested: Double? = null) {
        val currentState = uiState.value
        val targetCampaign = campaign ?: currentState.campaigns.firstOrNull() ?: return
        val currency = currentState.preferences.preferredCurrency
        val rate = currentState.fxRates.rateFor(currency)
        val defaultAmount = if (initialUsdSuggested != null) {
            val converted = (initialUsdSuggested * rate)
            if (currency.fractionDigits == 0) converted.toInt().toString()
            else "%.0f".format(converted)
        } else {
            currency.defaultPresetAmounts.getOrElse(1) { 50 }.toString()
        }

        _checkoutState.value = CheckoutUiState(
            isOpen = true,
            selectedCampaign = targetCampaign,
            currency = currency,
            amountInput = defaultAmount,
            isQuietAnonymous = currentState.preferences.quietAnonymousDefault
        )
    }

    fun closeDonationSheet() {
        _checkoutState.update { it.copy(isOpen = false, validationError = null, isProcessing = false) }
    }

    fun selectCheckoutCampaign(campaign: Campaign) {
        _checkoutState.update { it.copy(selectedCampaign = campaign, validationError = null) }
    }

    fun selectCheckoutCurrency(currency: SupportedCurrency) {
        val current = _checkoutState.value
        val oldAmount = current.amountInput.toDoubleOrNull()
        val rates = uiState.value.fxRates
        val updatedInput = if (oldAmount != null && oldAmount > 0.0) {
            val oldRate = rates.rateFor(current.currency)
            val newRate = rates.rateFor(currency)
            val converted = (oldAmount / oldRate) * newRate
            if (currency.fractionDigits == 0) converted.toInt().toString()
            else "%.0f".format(converted.coerceAtLeast(1.0))
        } else {
            currency.defaultPresetAmounts.getOrElse(1) { 50 }.toString()
        }
        _checkoutState.update {
            it.copy(currency = currency, amountInput = updatedInput, validationError = null)
        }
    }

    fun updateCheckoutAmount(input: String) {
        val filtered = input.filter { it.isDigit() || it == '.' }
        _checkoutState.update { it.copy(amountInput = filtered, validationError = null) }
    }

    fun selectCheckoutFrequency(frequency: DonationFrequency) {
        _checkoutState.update { it.copy(frequency = frequency) }
    }

    fun toggleDonorCoversFee(enabled: Boolean) {
        _checkoutState.update { it.copy(donorCoversFee = enabled) }
    }

    fun selectPaymentMethod(method: PaymentMethodType) {
        _checkoutState.update { it.copy(paymentMethod = method, validationError = null) }
    }

    fun updateSenderWalletOrAccount(raw: String) {
        _checkoutState.update { it.copy(senderWalletOrAccountInput = raw.take(36), validationError = null) }
    }

    fun updateTransferReference(raw: String) {
        _checkoutState.update { it.copy(transferReferenceInput = raw.take(48), validationError = null) }
    }

    fun toggleCheckoutAnonymous(anonymous: Boolean) {
        _checkoutState.update { it.copy(isQuietAnonymous = anonymous) }
    }

    fun updateDedicationNote(note: String) {
        _checkoutState.update { it.copy(dedicationNote = note.take(140)) }
    }

    fun submitDonation() {
        val state = _checkoutState.value
        val campaign = state.selectedCampaign ?: return
        val amount = state.amountInput.toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            _checkoutState.update { it.copy(validationError = "Enter a valid transfer amount greater than zero.") }
            return
        }

        val rates = uiState.value.fxRates
        val prefs = uiState.value.preferences
        val rateFromUsd = rates.rateFor(state.currency)
        val usdEquivalent = amount / rateFromUsd
        if (usdEquivalent < 1.0) {
            _checkoutState.update { it.copy(validationError = "Minimum transfer is equivalent to $1.00 USD.") }
            return
        }

        val methodLabel: String
        val destinationIdentifier: String
        val senderRefLastFour: String
        when (state.paymentMethod) {
            PaymentMethodType.IN_APP_WALLET -> {
                val userBalanceUsd = uiState.value.walletBalances.userWalletUsd
                if (userBalanceUsd + 0.0001 < usdEquivalent) {
                    _checkoutState.update {
                        it.copy(
                            validationError = "Insufficient In-App Wallet balance (${state.currency.formatFromUsd(userBalanceUsd, rateFromUsd)} ${state.currency.code} available). Tap a Top Up chip above."
                        )
                    }
                    return
                }
                methodLabel = "In-App Wallet (1-Click)"
                destinationIdentifier = prefs.adminWalletId
                senderRefLastFour = "1CLK"
            }
            PaymentMethodType.ADMIN_BANK_ACCOUNT -> {
                if (!PaymentSecurity.isValidBankAccountOrIban(state.senderWalletOrAccountInput)) {
                    _checkoutState.update {
                        it.copy(validationError = "Enter your sender IBAN or bank account reference (6–34 alphanumeric characters).")
                    }
                    return
                }
                if (!PaymentSecurity.isValidTransferReference(state.transferReferenceInput)) {
                    _checkoutState.update {
                        it.copy(validationError = "Enter your bank transfer reference / UTR / wire ID (4–48 characters).")
                    }
                    return
                }
                methodLabel = "Admin Account"
                destinationIdentifier = prefs.adminAccountNumber
                senderRefLastFour = state.transferReferenceInput.trim().takeLast(4).uppercase()
            }
        }

        val localeCountry = prefs.detectedLocaleCountry
        _checkoutState.update { it.copy(isProcessing = true, validationError = null) }

        viewModelScope.launch {
            val result = repository.processDonation(
                campaignId = campaign.id,
                currency = state.currency,
                baseAmountOriginal = amount,
                donorCoversTransferFee = state.donorCoversFee,
                rateFromUsd = rateFromUsd,
                frequency = state.frequency,
                paymentMethod = state.paymentMethod,
                paymentLabelDetail = methodLabel,
                destinationIdentifier = destinationIdentifier,
                senderReferenceLastFour = senderRefLastFour,
                localeCountry = localeCountry,
                isQuietAnonymous = state.isQuietAnonymous,
                dedicationNote = state.dedicationNote
            )

            result.onSuccess { receipt ->
                _checkoutState.update {
                    it.copy(
                        isOpen = false,
                        isProcessing = false,
                        senderWalletOrAccountInput = "",
                        transferReferenceInput = "",
                        validationError = null
                    )
                }
                completedReceipt.value = receipt
                if (!connectivityObserver.isOnline.value) {
                    statusMessage.value = "Recorded locally — transfer will sync automatically when online."
                }
            }.onFailure { error ->
                _checkoutState.update {
                    it.copy(
                        isProcessing = false,
                        validationError = error.message ?: "Unable to record direct transfer."
                    )
                }
            }
        }
    }

    fun showReceipt(record: DonationRecord) {
        completedReceipt.value = record
    }

    fun dismissReceipt() {
        completedReceipt.value = null
    }

    fun deleteDonation(donationId: String) {
        viewModelScope.launch {
            repository.deleteDonation(donationId)
            completedReceipt.value = null
            statusMessage.value = "Removed entry from local & cloud ledger"
        }
    }

    fun toggleRecurringPause(record: DonationRecord) {
        viewModelScope.launch {
            repository.setRecurringPaused(record.id, !record.isPaused)
        }
    }

    fun cancelRecurring(record: DonationRecord) {
        viewModelScope.launch {
            repository.cancelRecurring(record.id)
        }
    }

    fun downloadReceiptPdf(record: DonationRecord) {
        if (isGeneratingReceiptPdf.value) return
        val currentState = uiState.value
        val campaign = currentState.campaigns.firstOrNull { it.id == record.campaignId }
        val orgTitle = currentState.preferences.adminAccountTitle
        isGeneratingReceiptPdf.value = true

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ReceiptPdfGenerator.saveReceiptPdf(
                    context = getApplication(),
                    record = record,
                    campaign = campaign,
                    organizationName = orgTitle
                )
            }
            isGeneratingReceiptPdf.value = false
            result.onSuccess { saved ->
                lastSavedReceiptPdf.value = saved
                statusMessage.value = if (saved.savedToDownloads) {
                    "Downloaded PDF receipt to Downloads: ${saved.fileName}"
                } else {
                    "PDF receipt ready to save or share: ${saved.fileName}"
                }
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Unable to generate PDF receipt"
            }
        }
    }

    fun exportReceiptPdfToUri(record: DonationRecord, targetUri: Uri) {
        val currentState = uiState.value
        val campaign = currentState.campaigns.firstOrNull { it.id == record.campaignId }
        val orgTitle = currentState.preferences.adminAccountTitle
        isGeneratingReceiptPdf.value = true

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ReceiptPdfGenerator.writePdfToUri(
                    context = getApplication(),
                    targetUri = targetUri,
                    record = record,
                    campaign = campaign,
                    organizationName = orgTitle
                )
            }
            isGeneratingReceiptPdf.value = false
            result.onSuccess {
                statusMessage.value = "Saved PDF receipt successfully"
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Unable to save PDF receipt"
            }
        }
    }

    fun exportAnnualSummaryPdf(year: Int) {
        if (isGeneratingAnnualPdf.value) return
        val state = uiState.value
        val currency = state.preferences.preferredCurrency
        val rate = state.fxRates.rateFor(currency)
        val summary = AnnualGivingAggregator.buildForYear(
            year = year,
            donations = state.donations,
            campaigns = state.campaigns,
            displayCurrency = currency,
            rateFromUsd = rate
        )
        isGeneratingAnnualPdf.value = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                AnnualSummaryPdfGenerator.saveAnnualPdf(
                    context = getApplication(),
                    summary = summary,
                    donorName = currentUserDisplayName,
                    organizationName = state.preferences.adminAccountTitle
                )
            }
            isGeneratingAnnualPdf.value = false
            result.onSuccess { saved ->
                lastSavedAnnualPdf.value = saved
                statusMessage.value = if (saved.savedToDownloads) {
                    "Downloaded Annual Summary PDF to Downloads: ${saved.fileName}"
                } else {
                    "Annual Summary PDF ready: ${saved.fileName}"
                }
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Unable to generate annual summary PDF"
            }
        }
    }

    fun exportAnnualPdfToUri(year: Int, targetUri: Uri) {
        val state = uiState.value
        val currency = state.preferences.preferredCurrency
        val rate = state.fxRates.rateFor(currency)
        val summary = AnnualGivingAggregator.buildForYear(
            year = year,
            donations = state.donations,
            campaigns = state.campaigns,
            displayCurrency = currency,
            rateFromUsd = rate
        )
        isGeneratingAnnualPdf.value = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                AnnualSummaryPdfGenerator.writePdfToUri(
                    context = getApplication(),
                    targetUri = targetUri,
                    summary = summary,
                    donorName = currentUserDisplayName,
                    organizationName = state.preferences.adminAccountTitle
                )
            }
            isGeneratingAnnualPdf.value = false
            result.onSuccess {
                statusMessage.value = "Saved $year Annual Giving Statement PDF"
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Unable to save annual summary PDF"
            }
        }
    }

    fun triggerGoalCelebration(campaign: Campaign) {
        celebratingGoalCampaign.value = campaign
    }

    fun dismissGoalCelebration() {
        celebratingGoalCampaign.value = null
    }

    fun updateNotificationPreferences(
        notificationsEnabled: Boolean? = null,
        recurringRemindersEnabled: Boolean? = null,
        supportedCampaignUpdatesEnabled: Boolean? = null,
        worldReliefUpdatesEnabled: Boolean? = null,
        reminderCadence: ReminderCadence? = null,
        monthlyGivingGoalUsd: Double? = null
    ) {
        viewModelScope.launch {
            repository.updateNotificationPreferences(
                notificationsEnabled = notificationsEnabled,
                recurringRemindersEnabled = recurringRemindersEnabled,
                supportedCampaignUpdatesEnabled = supportedCampaignUpdatesEnabled,
                worldReliefUpdatesEnabled = worldReliefUpdatesEnabled,
                reminderCadence = reminderCadence,
                monthlyGivingGoalUsd = monthlyGivingGoalUsd
            )
            if (notificationsEnabled == true) {
                statusMessage.value = "Gentle world & local reminders scheduled (${uiState.value.preferences.reminderCadence.label})"
            } else if (notificationsEnabled == false) {
                statusMessage.value = "Gentle background reminders paused"
            } else if (reminderCadence != null) {
                statusMessage.value = "Reminder cadence updated to ${reminderCadence.label}"
            }
        }
    }

    fun sendGentleNotification(topic: NotificationTopic? = null) {
        val state = uiState.value
        val prefs = state.preferences
        val currency = prefs.preferredCurrency
        val rate = state.fxRates.rateFor(currency)

        val resolvedTopic = topic ?: when {
            prefs.recurringRemindersEnabled -> NotificationTopic.RECURRING_GOAL
            prefs.supportedCampaignUpdatesEnabled -> NotificationTopic.SUPPORTED_CAMPAIGN_UPDATE
            else -> NotificationTopic.WORLD_RELIEF_DISPATCH
        }

        val payload = when (resolvedTopic) {
            NotificationTopic.RECURRING_GOAL -> ReliefNotificationEngine.buildRecurringGoalReminder(
                personalStats = state.personalImpactStats,
                donations = state.donations,
                monthlyGoalUsd = prefs.monthlyGivingGoalUsd,
                currency = currency,
                rateFromUsd = rate
            )
            NotificationTopic.SUPPORTED_CAMPAIGN_UPDATE -> ReliefNotificationEngine.buildSupportedCampaignUpdate(
                donations = state.donations,
                campaigns = state.campaigns,
                impactEvents = state.impactEvents,
                currency = currency,
                rateFromUsd = rate
            )
            NotificationTopic.WORLD_RELIEF_DISPATCH -> ReliefNotificationEngine.buildWorldReliefDispatch(
                campaigns = state.campaigns,
                impactEvents = state.impactEvents,
                currency = currency,
                rateFromUsd = rate
            )
        }

        val posted = ReliefNotificationHelper.postNotification(getApplication(), payload)
        latestInAppReminder.value = payload
        statusMessage.value = if (posted) {
            "Gentle reminder sent: ${payload.title}"
        } else {
            "System notifications off — showing gentle reminder in-app."
        }
    }

    fun dismissInAppReminder() {
        latestInAppReminder.value = null
    }

    private data class WalletSyncBundle(
        val balances: WalletBalances,
        val payouts: List<AdminPayoutRecord>,
        val pendingCount: Int
    )

    private data class DataBundle(
        val campaigns: List<Campaign>,
        val impactEvents: List<ImpactEvent>,
        val donations: List<DonationRecord>,
        val personalStats: PersonalImpactStats,
        val walletBalances: WalletBalances,
        val adminPayouts: List<AdminPayoutRecord>,
        val pendingSyncCount: Int
    )

    private data class CampaignControls(
        val causeFilter: CampaignCauseFilter,
        val urgencyFilter: UrgencyLevel?,
        val sortOption: CampaignSortOption,
        val searchQuery: String
    )

    private data class FilterBundle(
        val campaignControls: CampaignControls,
        val impactCampaignId: String?,
        val donationFilter: DonationHistoryFilter
    )

    private data class PdfBundle(
        val isGeneratingReceiptPdf: Boolean,
        val lastSavedReceiptPdf: SavedReceiptPdf?,
        val isGeneratingAnnualPdf: Boolean,
        val lastSavedAnnualPdf: SavedAnnualPdf?
    )

    private data class ExtraUiBundle(
        val pdf: PdfBundle,
        val celebratingCampaign: Campaign?,
        val latestInAppReminder: ReliefNotificationPayload?,
        val isOnline: Boolean,
        val isSyncingNow: Boolean
    )

    private data class QuadState(
        val currencyOpen: Boolean,
        val receipt: DonationRecord?,
        val message: String?,
        val ready: Boolean,
        val extra: ExtraUiBundle
    )
}
