package com.esa.warungseblak.data.local

import android.content.Context
import android.content.SharedPreferences

class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getApiUrl(): String = prefs.getString(KEY_API_URL, "")?.trim().orEmpty()

    fun setApiUrl(url: String) {
        prefs.edit().putString(KEY_API_URL, url.trim()).apply()
    }

    fun getPin(): String = prefs.getString(KEY_PIN, "")?.trim().orEmpty()

    fun setPin(pin: String) {
        prefs.edit().putString(KEY_PIN, pin.trim()).apply()
    }

    fun isLoggedIn(): Boolean = getApiUrl().isNotBlank() && getPin().isNotBlank()

    fun saveSession(apiUrl: String, pin: String) {
        prefs.edit()
            .putString(KEY_API_URL, apiUrl.trim())
            .putString(KEY_PIN, pin.trim())
            .apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_PIN)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "warung_seblak_prefs"
        private const val KEY_API_URL = "api_url"
        private const val KEY_PIN = "admin_pin"
    }
}
