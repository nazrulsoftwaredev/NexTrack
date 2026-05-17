package com.nazrul.nextrack.core.automation.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmsInboxReader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val config: BankSmsConfig
) {
    /**
     * Fix 7: Two-phase SMS loading.
     * Phase 1: Load _id, address, date (lightweight metadata).
     * Phase 2: Load body only for messages from allowed senders.
     * This avoids loading large SMS bodies for non-matching messages.
     */
    fun readInboxSince(lastDate: Long, lastId: Long, limit: Int = 200): List<SmsMessage> {
        if (!hasReadPermission()) return emptyList()

        val allowedSenders = config.getAllowedSenders()
        if (allowedSenders.isEmpty()) return emptyList()

        // Phase 1: Metadata query with sender filter
        val metaProjection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.DATE
        )

        // Use LIKE matching to handle carrier-prefixed senders (e.g., "AD-DBBL", "VM-16216")
        val senderClauses = allowedSenders.joinToString(" OR ") { "${Telephony.Sms.ADDRESS} LIKE ?" }
        val selection = "${Telephony.Sms.DATE} >= ? AND ($senderClauses)"
        val selectionArgs = arrayOf(lastDate.toString()) + allowedSenders.map { "%$it%" }.toTypedArray()
        val sortOrder = "${Telephony.Sms.DATE} ASC, ${Telephony.Sms._ID} ASC LIMIT $limit"

        val matchingIds = mutableListOf<Triple<Long, String, Long>>() // id, address, date

        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            metaProjection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndex(Telephony.Sms._ID)
            val addressIndex = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
            val dateIndex = cursor.getColumnIndex(Telephony.Sms.DATE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                val date = cursor.getLong(dateIndex)
                if (date == lastDate && id <= lastId) continue
                val address = cursor.getString(addressIndex).orEmpty()
                matchingIds.add(Triple(id, address, date))
            }
        }

        if (matchingIds.isEmpty()) return emptyList()

        // Phase 2: Load body only for matched IDs
        val messages = mutableListOf<SmsMessage>()
        for (chunk in matchingIds.chunked(50)) {
            val idPlaceholders = chunk.joinToString(",") { "?" }
            val bodySelection = "${Telephony.Sms._ID} IN ($idPlaceholders)"
            val bodyArgs = chunk.map { it.first.toString() }.toTypedArray()

            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                arrayOf(Telephony.Sms._ID, Telephony.Sms.BODY),
                bodySelection,
                bodyArgs,
                null
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndex(Telephony.Sms._ID)
                val bodyIndex = cursor.getColumnIndex(Telephony.Sms.BODY)

                val bodyMap = HashMap<Long, String>()
                while (cursor.moveToNext()) {
                    bodyMap[cursor.getLong(idIndex)] = cursor.getString(bodyIndex).orEmpty()
                }

                for ((id, address, date) in chunk) {
                    val body = bodyMap[id] ?: continue
                    messages.add(SmsMessage(id = id, address = address, body = body, date = date))
                }
            }
        }

        return messages
    }

    private fun hasReadPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
}
