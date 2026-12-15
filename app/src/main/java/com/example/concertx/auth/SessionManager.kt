package com.example.concertx.auth

import android.content.Context

class SessionManager(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun startSession(userId: Int) {
        preferences.edit().putInt(KEY_USER_ID, userId).apply()
    }

    fun getLoggedInUserId(): Int = preferences.getInt(KEY_USER_ID, NO_USER_ID)

    fun isLoggedIn(): Boolean = getLoggedInUserId() != NO_USER_ID

    fun clearSession() {
        preferences.edit().remove(KEY_USER_ID).apply()
    }

    companion object {
        const val PREFERENCES_NAME = "concertx_session"
        const val KEY_USER_ID = "USER_ID"
        private const val NO_USER_ID = -1
    }
}
