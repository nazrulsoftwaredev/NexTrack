package com.nazrul.nextrack.core.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.nazrul.nextrack.core.database.AppDatabase
import com.nazrul.nextrack.core.domain.model.AppSettings
import com.nazrul.nextrack.core.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore("app_settings")

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase
) : SettingsRepository {

    private object Keys {
        val NOTIF_TRANSACTIONS = booleanPreferencesKey("notif_transactions")
        val NOTIF_DAILY_SUMMARY = booleanPreferencesKey("notif_daily_summary")
        val NOTIF_SPENDING = booleanPreferencesKey("notif_spending")
        val NOTIF_REMINDERS = booleanPreferencesKey("notif_reminders")
        val NOTIF_MIN_AMOUNT = intPreferencesKey("notif_min_amount")
        val NOTIF_SUMMARY_HOUR = intPreferencesKey("notif_summary_hour")
        val NOTIF_SUMMARY_MINUTE = intPreferencesKey("notif_summary_minute")
        val NOTIF_OVERDUE = booleanPreferencesKey("notif_overdue")
        val NOTIF_LOW_BALANCE = booleanPreferencesKey("notif_low_balance")
        val SMS_AUTO_IMPORT = booleanPreferencesKey("sms_auto_import")
        val SMS_REALTIME = booleanPreferencesKey("sms_realtime")
        val SMS_BACKGROUND = booleanPreferencesKey("sms_background")
        val SMS_SENDERS = stringSetPreferencesKey("sms_senders")
        val DATA_ARCHIVE = booleanPreferencesKey("data_archive")
        val DATA_RECONCILIATION = booleanPreferencesKey("data_reconciliation")
        val CURRENCY = stringPreferencesKey("currency")
        val NUMBER_FORMAT = stringPreferencesKey("number_format")
        val HAPTIC = booleanPreferencesKey("haptic")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val QUICK_DUE_STORE_ID = longPreferencesKey("quick_due_store_id")
        val QUICK_DUE_ITEM_NAME = stringPreferencesKey("quick_due_item_name")
        val QUICK_DUE_ITEM_PRICE = doublePreferencesKey("quick_due_item_price")
    }

    override fun getSettings(): Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            transactionAlerts = prefs[Keys.NOTIF_TRANSACTIONS] ?: true,
            dailySummary = prefs[Keys.NOTIF_DAILY_SUMMARY] ?: true,
            spendingAlerts = prefs[Keys.NOTIF_SPENDING] ?: true,
            reminders = prefs[Keys.NOTIF_REMINDERS] ?: true,
            minAlertAmount = prefs[Keys.NOTIF_MIN_AMOUNT] ?: 5000,
            summaryHour = prefs[Keys.NOTIF_SUMMARY_HOUR] ?: 21,
            summaryMinute = prefs[Keys.NOTIF_SUMMARY_MINUTE] ?: 0,
            overdueDueAlerts = prefs[Keys.NOTIF_OVERDUE] ?: true,
            lowBalanceWarning = prefs[Keys.NOTIF_LOW_BALANCE] ?: true,
            smsAutoImport = prefs[Keys.SMS_AUTO_IMPORT] ?: true,
            smsRealtime = prefs[Keys.SMS_REALTIME] ?: true,
            smsBackgroundScan = prefs[Keys.SMS_BACKGROUND] ?: true,
            smsAllowedSenders = prefs[Keys.SMS_SENDERS] ?: AppSettings.DEFAULT_SENDERS,
            autoArchive = prefs[Keys.DATA_ARCHIVE] ?: true,
            balanceReconciliation = prefs[Keys.DATA_RECONCILIATION] ?: true,
            currencySymbol = prefs[Keys.CURRENCY] ?: "৳",
            numberFormat = prefs[Keys.NUMBER_FORMAT] ?: "south_asian",
            hapticFeedback = prefs[Keys.HAPTIC] ?: true,
            themeMode = prefs[Keys.THEME_MODE] ?: "System",
            quickDueStoreId = prefs[Keys.QUICK_DUE_STORE_ID] ?: 0L,
            quickDueItemName = prefs[Keys.QUICK_DUE_ITEM_NAME].orEmpty(),
            quickDueItemPrice = prefs[Keys.QUICK_DUE_ITEM_PRICE] ?: 0.0
        )
    }

    override suspend fun updateSettings(settings: AppSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.NOTIF_TRANSACTIONS] = settings.transactionAlerts
            prefs[Keys.NOTIF_DAILY_SUMMARY] = settings.dailySummary
            prefs[Keys.NOTIF_SPENDING] = settings.spendingAlerts
            prefs[Keys.NOTIF_REMINDERS] = settings.reminders
            prefs[Keys.NOTIF_MIN_AMOUNT] = settings.minAlertAmount
            prefs[Keys.NOTIF_SUMMARY_HOUR] = settings.summaryHour
            prefs[Keys.NOTIF_SUMMARY_MINUTE] = settings.summaryMinute
            prefs[Keys.NOTIF_OVERDUE] = settings.overdueDueAlerts
            prefs[Keys.NOTIF_LOW_BALANCE] = settings.lowBalanceWarning
            prefs[Keys.SMS_AUTO_IMPORT] = settings.smsAutoImport
            prefs[Keys.SMS_REALTIME] = settings.smsRealtime
            prefs[Keys.SMS_BACKGROUND] = settings.smsBackgroundScan
            prefs[Keys.SMS_SENDERS] = settings.smsAllowedSenders
            prefs[Keys.DATA_ARCHIVE] = settings.autoArchive
            prefs[Keys.DATA_RECONCILIATION] = settings.balanceReconciliation
            prefs[Keys.CURRENCY] = settings.currencySymbol
            prefs[Keys.NUMBER_FORMAT] = settings.numberFormat
            prefs[Keys.HAPTIC] = settings.hapticFeedback
            prefs[Keys.THEME_MODE] = settings.themeMode
            prefs[Keys.QUICK_DUE_STORE_ID] = settings.quickDueStoreId
            prefs[Keys.QUICK_DUE_ITEM_NAME] = settings.quickDueItemName
            prefs[Keys.QUICK_DUE_ITEM_PRICE] = settings.quickDueItemPrice
        }
    }

    override suspend fun clearSmsCache() {
        // Clear the BankSmsParser LRU cache by resetting the sms import state
        context.getSharedPreferences("bank_sms_config", Context.MODE_PRIVATE).edit().clear().apply()
    }

    override suspend fun resetImportState() {
        context.getSharedPreferences("sms_import_state", Context.MODE_PRIVATE).edit().clear().apply()
    }

    override suspend fun clearAllData() = withContext(Dispatchers.IO) {
        try {
            db.clearAllTables()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        // Aggressively free up space where possible, but handle SQLITE_FULL
        try {
            val sdb = db.openHelper.writableDatabase
            sdb.execSQL("PRAGMA wal_checkpoint(TRUNCATE)")
            // VACUUM is risky if disk is extremely low as it needs 2x space.
            // But if we've already cleared tables, it's the only way to shrink the file.
            // We'll try it but it's often the cause of SQLITE_FULL.
            // sdb.execSQL("PRAGMA journal_mode=DELETE") 
            // sdb.execSQL("VACUUM")
            // sdb.execSQL("PRAGMA journal_mode=WAL")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
