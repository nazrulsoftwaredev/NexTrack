package com.nazrul.nextrack.core.automation.sms

data class SmsMessage(
    val id: Long,
    val address: String,
    val body: String,
    val date: Long
)

