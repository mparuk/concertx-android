package com.example.concertx.auth

import android.content.Context
import android.telephony.SmsManager
class SmsSender(context: Context) {
    private val smsManager = context.getSystemService(SmsManager::class.java)

    fun sendOtp(phoneNumber: String, code: String) {
        requireNotNull(smsManager) { "SMS service is unavailable" }
        smsManager.sendTextMessage(
            phoneNumber,
            null,
            "Your ConcertX OTP code is $code. Valid for 3 minutes.",
            null,
            null,
        )
    }
}
