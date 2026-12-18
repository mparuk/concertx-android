package com.example.concertx.auth

import android.content.Context
import android.telephony.SmsManager
import android.widget.Toast

class SmsSender(private val context: Context) {
    private val smsManager = context.getSystemService(SmsManager::class.java)

    fun sendOtp(phoneNumber: String, code: String) {
        try {
            smsManager?.sendTextMessage(
                phoneNumber,
                null,
                "Your ConcertX OTP code is $code. Valid for 3 minutes.",
                null,
                null,
            )
        } catch (_: Exception) {
            // Fallback for emulator or devices without SMS manager
        }
        Toast.makeText(context, "Kode OTP: $code", Toast.LENGTH_LONG).show()
    }
}
