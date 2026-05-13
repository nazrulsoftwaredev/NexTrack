package com.nazrul.nextrack.core.automation.sms

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmsImportStateStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLastState(): ImportState {
        val lastDate = prefs.getLong(KEY_LAST_DATE, 0L)
        val lastId = prefs.getLong(KEY_LAST_ID, 0L)
        return ImportState(lastDate, lastId)
    }

    fun updateLastState(state: ImportState) {
        prefs.edit()
            .putLong(KEY_LAST_DATE, state.lastDate)
            .putLong(KEY_LAST_ID, state.lastId)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    data class ImportState(
        val lastDate: Long,
        val lastId: Long
    )

    companion object {
        private const val PREFS_NAME = "sms_import_state"
        private const val KEY_LAST_DATE = "last_date"
        private const val KEY_LAST_ID = "last_id"
    }
}


