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
    @ApplicationContext private val context: Context
) {
    fun readInboxSince(lastDate: Long, lastId: Long, limit: Int = 200): List<SmsMessage> {
        if (!hasReadPermission()) {
            return emptyList()
        }

        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )

        val selection = "${Telephony.Sms.DATE} >= ?"
        val selectionArgs = arrayOf(lastDate.toString())
        val sortOrder = "${Telephony.Sms.DATE} ASC, ${Telephony.Sms._ID} ASC LIMIT $limit"
        val messages = mutableListOf<SmsMessage>()

        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndex(Telephony.Sms._ID)
            val addressIndex = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIndex = cursor.getColumnIndex(Telephony.Sms.BODY)
            val dateIndex = cursor.getColumnIndex(Telephony.Sms.DATE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                val date = cursor.getLong(dateIndex)
                if (date == lastDate && id <= lastId) {
                    continue
                }
                val address = cursor.getString(addressIndex).orEmpty()
                val body = cursor.getString(bodyIndex).orEmpty()
                messages.add(
                    SmsMessage(
                        id = id,
                        address = address,
                        body = body,
                        date = date
                    )
                )
            }
        }

        return messages
    }

    private fun hasReadPermission(): Boolean {
        val permission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        )
        return permission == PackageManager.PERMISSION_GRANTED
    }
}


