package com.example.concertx.auth

import android.content.Context
import java.security.SecureRandom

class OtpManager(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun createCode(): String = String.format("%06d", SecureRandom().nextInt(1_000_000))

    fun startLogin(userId: Int, code: String, sentAt: Long = System.currentTimeMillis()) {
        preferences.edit()
            .putString(KEY_CODE, code)
            .putLong(KEY_SENT_AT, sentAt)
            .putInt(KEY_RESEND_COUNT, 0)
            .putInt(KEY_PENDING_USER_ID, userId)
            .apply()
    }

    fun recordResend(code: String, sentAt: Long = System.currentTimeMillis()) {
        preferences.edit()
            .putString(KEY_CODE, code)
            .putLong(KEY_SENT_AT, sentAt)
            .putInt(KEY_RESEND_COUNT, resendCount() + 1)
            .apply()
    }

    fun getCode(): String? = preferences.getString(KEY_CODE, null)

    fun getPendingUserId(): Int = preferences.getInt(KEY_PENDING_USER_ID, NO_USER_ID)

    fun getSentAt(): Long = preferences.getLong(KEY_SENT_AT, 0L)

    fun getResendsRemaining(): Int = (MAX_RESENDS - resendCount()).coerceAtLeast(0)

    fun isExpired(now: Long = System.currentTimeMillis()): Boolean {
        val sentAt = preferences.getLong(KEY_SENT_AT, 0L)
        return getCode().isNullOrEmpty() || sentAt == 0L || now - sentAt > OTP_VALIDITY_MS
    }

    fun canResendNow(now: Long = System.currentTimeMillis()): Boolean =
        now - preferences.getLong(KEY_SENT_AT, 0L) >= RESEND_COOLDOWN_MS

    fun canResendMore(): Boolean = resendCount() < MAX_RESENDS

    fun millisUntilResend(now: Long = System.currentTimeMillis()): Long =
        (RESEND_COOLDOWN_MS - (now - preferences.getLong(KEY_SENT_AT, 0L))).coerceAtLeast(0L)

    fun clearPendingOtp() {
        preferences.edit().clear().apply()
    }

    private fun resendCount(): Int = preferences.getInt(KEY_RESEND_COUNT, 0)

    companion object {
        const val PREFERENCES_NAME = "concertx_otp"
        const val MAX_RESENDS = 3
        const val OTP_VALIDITY_MS = 3 * 60 * 1000L
        const val RESEND_COOLDOWN_MS = 30 * 1000L
        private const val KEY_CODE = "code"
        private const val KEY_SENT_AT = "sentAt"
        private const val KEY_RESEND_COUNT = "resendCount"
        private const val KEY_PENDING_USER_ID = "pendingUserId"
        private const val NO_USER_ID = -1
    }
}
