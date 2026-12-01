package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DonorPreferences
import com.example.model.PakistaniPayoutChannel
import com.example.model.ReminderCadence
import com.example.model.SupportedCurrency
import com.example.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.donorPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "quiet_relief_prefs"
)

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val PREFERRED_CURRENCY = stringPreferencesKey("preferred_currency")
        val QUIET_ANONYMOUS_DEFAULT = booleanPreferencesKey("quiet_anonymous_default")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val ADMIN_WALLET_ID = stringPreferencesKey("admin_wallet_id")
        val ADMIN_PAYOUT_CHANNEL = stringPreferencesKey("admin_payout_channel")
        val ADMIN_ACCOUNT_TITLE = stringPreferencesKey("admin_account_title")
        val ADMIN_BANK_NAME = stringPreferencesKey("admin_bank_name")
        val ADMIN_ACCOUNT_NUMBER = stringPreferencesKey("admin_account_number")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val RECURRING_REMINDERS_ENABLED = booleanPreferencesKey("recurring_reminders_enabled")
        val SUPPORTED_CAMPAIGN_UPDATES_ENABLED = booleanPreferencesKey("supported_campaign_updates_enabled")
        val WORLD_RELIEF_UPDATES_ENABLED = booleanPreferencesKey("world_relief_updates_enabled")
        val REMINDER_CADENCE = stringPreferencesKey("reminder_cadence")
        val MONTHLY_GIVING_GOAL_USD = doublePreferencesKey("monthly_giving_goal_usd")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    }

    val preferencesFlow: Flow<DonorPreferences> = context.donorPrefsDataStore.data.map { prefs ->
        val locale = Locale.getDefault()
        val savedCode = prefs[Keys.PREFERRED_CURRENCY]
        val resolvedCurrency = if (savedCode != null) {
            SupportedCurrency.fromCode(savedCode)
        } else {
            SupportedCurrency.detectFromDeviceLocale(locale)
        }
        val quietDefault = prefs[Keys.QUIET_ANONYMOUS_DEFAULT] ?: true
        val themeName = prefs[Keys.THEME_PREFERENCE] ?: ThemePreference.SYSTEM.name
        val cadenceName = prefs[Keys.REMINDER_CADENCE] ?: ReminderCadence.WEEKLY.name
        val channelName = prefs[Keys.ADMIN_PAYOUT_CHANNEL] ?: PakistaniPayoutChannel.JAZZCASH.name
        val payoutChannel = PakistaniPayoutChannel.entries.firstOrNull { it.name == channelName }
            ?: PakistaniPayoutChannel.JAZZCASH

        DonorPreferences(
            preferredCurrency = resolvedCurrency,
            detectedLocaleCountry = locale.displayCountry.ifBlank { locale.country.ifBlank { "Global" } },
            isAutoDetectedCurrency = savedCode == null,
            quietAnonymousDefault = quietDefault,
            themePreference = ThemePreference.entries.firstOrNull { it.name == themeName }
                ?: ThemePreference.SYSTEM,
            adminWalletId = prefs[Keys.ADMIN_WALLET_ID]?.takeIf { it.isNotBlank() }
                ?: "QR-ADMIN-WALLET-01",
            adminPayoutChannel = payoutChannel,
            adminAccountTitle = prefs[Keys.ADMIN_ACCOUNT_TITLE]?.takeIf { it.isNotBlank() }
                ?: "Quiet Relief Admin Trust",
            adminBankName = prefs[Keys.ADMIN_BANK_NAME]?.takeIf { it.isNotBlank() }
                ?: payoutChannel.institutionName,
            adminAccountNumber = prefs[Keys.ADMIN_ACCOUNT_NUMBER]?.takeIf { it.isNotBlank() }
                ?: payoutChannel.sampleAccountNumber,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            recurringRemindersEnabled = prefs[Keys.RECURRING_REMINDERS_ENABLED] ?: true,
            supportedCampaignUpdatesEnabled = prefs[Keys.SUPPORTED_CAMPAIGN_UPDATES_ENABLED] ?: true,
            worldReliefUpdatesEnabled = prefs[Keys.WORLD_RELIEF_UPDATES_ENABLED] ?: true,
            reminderCadence = ReminderCadence.entries.firstOrNull { it.name == cadenceName }
                ?: ReminderCadence.WEEKLY,
            monthlyGivingGoalUsd = (prefs[Keys.MONTHLY_GIVING_GOAL_USD] ?: 100.0).coerceAtLeast(10.0),
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false
        )
    }

    suspend fun setPreferredCurrency(currency: SupportedCurrency) {
        context.donorPrefsDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_CURRENCY] = currency.code
        }
    }

    suspend fun resetCurrencyToDeviceLocale() {
        context.donorPrefsDataStore.edit { prefs ->
            prefs.remove(Keys.PREFERRED_CURRENCY)
        }
    }

    suspend fun setQuietAnonymousDefault(enabled: Boolean) {
        context.donorPrefsDataStore.edit { prefs ->
            prefs[Keys.QUIET_ANONYMOUS_DEFAULT] = enabled
        }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.donorPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = theme.name
        }
    }

    suspend fun setHasCompletedOnboarding(completed: Boolean) {
        context.donorPrefsDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = completed
        }
    }

    suspend fun updateAdminSettlementDetails(
        walletId: String,
        accountTitle: String,
        bankName: String,
        accountNumber: String,
        payoutChannel: PakistaniPayoutChannel = PakistaniPayoutChannel.JAZZCASH
    ) {
        context.donorPrefsDataStore.edit { prefs ->
            prefs[Keys.ADMIN_WALLET_ID] = walletId.trim()
            prefs[Keys.ADMIN_PAYOUT_CHANNEL] = payoutChannel.name
            prefs[Keys.ADMIN_ACCOUNT_TITLE] = accountTitle.trim()
            prefs[Keys.ADMIN_BANK_NAME] = bankName.trim()
            prefs[Keys.ADMIN_ACCOUNT_NUMBER] = accountNumber.trim()
        }
    }

    suspend fun setNotificationPreferences(
        notificationsEnabled: Boolean? = null,
        recurringRemindersEnabled: Boolean? = null,
        supportedCampaignUpdatesEnabled: Boolean? = null,
        worldReliefUpdatesEnabled: Boolean? = null,
        reminderCadence: ReminderCadence? = null,
        monthlyGivingGoalUsd: Double? = null
    ) {
        context.donorPrefsDataStore.edit { prefs ->
            notificationsEnabled?.let { prefs[Keys.NOTIFICATIONS_ENABLED] = it }
            recurringRemindersEnabled?.let { prefs[Keys.RECURRING_REMINDERS_ENABLED] = it }
            supportedCampaignUpdatesEnabled?.let { prefs[Keys.SUPPORTED_CAMPAIGN_UPDATES_ENABLED] = it }
            worldReliefUpdatesEnabled?.let { prefs[Keys.WORLD_RELIEF_UPDATES_ENABLED] = it }
            reminderCadence?.let { prefs[Keys.REMINDER_CADENCE] = it.name }
            monthlyGivingGoalUsd?.let { prefs[Keys.MONTHLY_GIVING_GOAL_USD] = it.coerceAtLeast(10.0) }
        }
    }

    suspend fun applyCloudProfile(
        preferredCurrencyCode: String,
        quietAnonymousDefault: Boolean,
        hasCompletedOnboarding: Boolean,
        monthlyGivingGoalUsd: Double,
        reminderCadence: ReminderCadence,
        notificationsEnabled: Boolean,
        recurringRemindersEnabled: Boolean,
        supportedCampaignUpdatesEnabled: Boolean,
        worldReliefUpdatesEnabled: Boolean,
        adminWalletId: String,
        adminPayoutChannel: PakistaniPayoutChannel,
        adminAccountTitle: String,
        adminBankName: String,
        adminAccountNumber: String
    ) {
        context.donorPrefsDataStore.edit { prefs ->
            if (preferredCurrencyCode.length == 3) {
                prefs[Keys.PREFERRED_CURRENCY] = preferredCurrencyCode.uppercase(Locale.US)
            }
            prefs[Keys.QUIET_ANONYMOUS_DEFAULT] = quietAnonymousDefault
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = hasCompletedOnboarding
            prefs[Keys.MONTHLY_GIVING_GOAL_USD] = monthlyGivingGoalUsd.coerceAtLeast(10.0)
            prefs[Keys.REMINDER_CADENCE] = reminderCadence.name
            prefs[Keys.NOTIFICATIONS_ENABLED] = notificationsEnabled
            prefs[Keys.RECURRING_REMINDERS_ENABLED] = recurringRemindersEnabled
            prefs[Keys.SUPPORTED_CAMPAIGN_UPDATES_ENABLED] = supportedCampaignUpdatesEnabled
            prefs[Keys.WORLD_RELIEF_UPDATES_ENABLED] = worldReliefUpdatesEnabled
            if (adminWalletId.isNotBlank()) prefs[Keys.ADMIN_WALLET_ID] = adminWalletId
            prefs[Keys.ADMIN_PAYOUT_CHANNEL] = adminPayoutChannel.name
            if (adminAccountTitle.isNotBlank()) prefs[Keys.ADMIN_ACCOUNT_TITLE] = adminAccountTitle
            if (adminBankName.isNotBlank()) prefs[Keys.ADMIN_BANK_NAME] = adminBankName
            if (adminAccountNumber.isNotBlank()) prefs[Keys.ADMIN_ACCOUNT_NUMBER] = adminAccountNumber
        }
    }
}
