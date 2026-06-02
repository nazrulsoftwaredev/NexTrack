package com.nazrul.nextrack.core.data.helper

import android.content.Context
import android.provider.ContactsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class DeviceContact(
    val id: Long,
    val name: String,
    val phone: String
)

data class FullContactDetails(
    val email: String? = null,
    val company: String? = null,
    val jobTitle: String? = null,
    val address: String? = null
)

@Singleton
class ContactHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /**
     * Queries the device contacts matching the name query constraint.
     * Returns a lightweight list of contacts with names and phones.
     */
    fun queryContacts(query: String): List<DeviceContact> {
        if (query.isBlank()) return emptyList()
        val list = mutableListOf<DeviceContact>()
        
        try {
            val contentResolver = context.contentResolver
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
            val selectionArgs = arrayOf("%$query%")
            val sortOrder = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC LIMIT 10"

            val cursor = contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)
            cursor?.use {
                val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val idIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)

                if (nameIndex >= 0 && numberIndex >= 0 && idIndex >= 0) {
                    while (it.moveToNext()) {
                        val name = it.getString(nameIndex)
                        var number = it.getString(numberIndex)
                        val contactId = it.getLong(idIndex)
                        
                        // Clean up number formatting
                        number = number.replace(Regex("[\\s\\-\\(\\)]"), "")
                        
                        list.add(DeviceContact(id = contactId, name = name, phone = number))
                    }
                }
            }
        } catch (e: SecurityException) {
            // Log permission denial or other security exception
            e.printStackTrace()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        return list.distinctBy { it.name.lowercase() + it.phone }
    }

    /**
     * Queries detailed fields (email, company, job title, address) for a specific contact ID.
     */
    fun getFullContactDetails(contactId: Long): FullContactDetails {
        var email: String? = null
        var company: String? = null
        var jobTitle: String? = null
        var address: String? = null
        val contentResolver = context.contentResolver

        try {
            // 1. Query Email
            val emailCursor = contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS),
                "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?",
                arrayOf(contactId.toString()),
                null
            )
            emailCursor?.use {
                if (it.moveToFirst()) {
                    email = it.getString(0)
                }
            }

            // 2. Query Organization details
            val orgCursor = contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Organization.COMPANY,
                    ContactsContract.CommonDataKinds.Organization.TITLE
                ),
                "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                arrayOf(contactId.toString(), ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE),
                null
            )
            orgCursor?.use {
                if (it.moveToFirst()) {
                    company = it.getString(0)
                    jobTitle = it.getString(1)
                }
            }

            // 3. Query Postal Address
            val addrCursor = contentResolver.query(
                ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS),
                "${ContactsContract.CommonDataKinds.StructuredPostal.CONTACT_ID} = ?",
                arrayOf(contactId.toString()),
                null
            )
            addrCursor?.use {
                if (it.moveToFirst()) {
                    address = it.getString(0)
                }
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return FullContactDetails(
            email = email,
            company = company,
            jobTitle = jobTitle,
            address = address
        )
    }
}
