package com.boardinghousefinder.app.data

import android.content.Context

/**
 * Keeps the Firebase tokens on the phone so the student stays logged in.
 * Stored in the app's private storage; no password is ever saved.
 */
class SessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("bhf_session", Context.MODE_PRIVATE)

    var idToken: String?
        get() = prefs.getString("idToken", null)
        set(value) = prefs.edit().putString("idToken", value).apply()

    var refreshToken: String?
        get() = prefs.getString("refreshToken", null)
        set(value) = prefs.edit().putString("refreshToken", value).apply()

    /** Wall-clock time (milliseconds) when the ID token stops being valid. */
    var expiresAtMs: Long
        get() = prefs.getLong("expiresAtMs", 0L)
        set(value) = prefs.edit().putLong("expiresAtMs", value).apply()

    fun hasSession(): Boolean = !refreshToken.isNullOrEmpty()

    fun clear() {
        prefs.edit().clear().apply()
    }
}
