package com.nazrul.nextrack.core.notification.engine

import android.content.Context
import android.content.SharedPreferences
import com.nazrul.nextrack.core.notification.model.NotificationPriority
import com.nazrul.nextrack.core.notification.model.SmartNotification
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationPolicy @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("notification_policy", Context.MODE_PRIVATE)

    companion object {
        private const val QUIET_START = 22 // 10 PM
        private const val QUIET_END = 7   // 7 AM
        private const val MAX_PER_HOUR = 8
        private const val HOURLY_COUNT_KEY = "hourly_count"
        private const val HOURLY_RESET_KEY = "hourly_reset"
    }

    fun canDeliver(notification: SmartNotification): Boolean {
        // Critical always delivers
        if (notification.priority == NotificationPriority.CRITICAL) return true

        // Quiet hours (except HIGH+)
        if (isQuietHours() && notification.priority.ordinal > NotificationPriority.HIGH.ordinal) return false

        // Cooldown dedup
        if (!passesCooldown(notification.dedupeKey, notification.cooldownMs)) return false

        // Rate limit
        if (!passesRateLimit()) return false

        return true
    }

    fun recordDelivery(notification: SmartNotification) {
        prefs.edit()
            .putLong("dedup_${notification.dedupeKey}", System.currentTimeMillis())
            .apply()
        incrementHourlyCount()
    }

    private fun passesCooldown(key: String, cooldownMs: Long): Boolean {
        val lastShown = prefs.getLong("dedup_$key", 0L)
        return System.currentTimeMillis() - lastShown >= cooldownMs
    }

    private fun isQuietHours(): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return hour >= QUIET_START || hour < QUIET_END
    }

    private fun passesRateLimit(): Boolean {
        val now = System.currentTimeMillis()
        val resetAt = prefs.getLong(HOURLY_RESET_KEY, 0L)
        if (now - resetAt > 3_600_000L) {
            prefs.edit().putInt(HOURLY_COUNT_KEY, 0).putLong(HOURLY_RESET_KEY, now).apply()
            return true
        }
        return prefs.getInt(HOURLY_COUNT_KEY, 0) < MAX_PER_HOUR
    }

    private fun incrementHourlyCount() {
        val current = prefs.getInt(HOURLY_COUNT_KEY, 0)
        prefs.edit().putInt(HOURLY_COUNT_KEY, current + 1).apply()
    }
}
