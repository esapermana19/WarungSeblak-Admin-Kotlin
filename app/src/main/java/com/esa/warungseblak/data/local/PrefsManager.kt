package com.esa.warungseblak.data.local

import android.content.Context
import android.content.SharedPreferences
import com.esa.warungseblak.BuildConfig

class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getApiUrl(): String {
    return prefs.getString(KEY_API_URL, null)?.trim()?.takeIf { it.isNotEmpty() }
        ?: BuildConfig.DEFAULT_API_URL}

    fun setApiUrl(url: String) {
        prefs.edit().putString(KEY_API_URL, url.trim()).apply()
    }

    fun getPin(): String = prefs.getString(KEY_PIN, "")?.trim().orEmpty()

    fun setPin(pin: String) {
        prefs.edit().putString(KEY_PIN, pin.trim()).apply()
    }

    fun isLoggedIn(): Boolean = getApiUrl().isNotBlank() && getPin().isNotBlank()

    fun isStoreOpen(): Boolean = prefs.getBoolean(KEY_IS_STORE_OPEN, true)

    fun setStoreOpen(isOpen: Boolean) {
        prefs.edit().putBoolean(KEY_IS_STORE_OPEN, isOpen).apply()
    }

    fun getReminderIntervalMinutes(): Int {
        val value = prefs.getInt(KEY_REMINDER_INTERVAL_MINUTES, 1)
        return if (value in listOf(1, 5, 10)) value else 1
    }

    fun setReminderIntervalMinutes(minutes: Int) {
        val valid = if (minutes in listOf(1, 5, 10)) minutes else 1
        prefs.edit().putInt(KEY_REMINDER_INTERVAL_MINUTES, valid).apply()
    }

    fun getStoreName(): String =
        prefs.getString(KEY_STORE_NAME, "Warung Seblak")?.trim().orEmpty().ifBlank { "Warung Seblak" }

    fun saveStoreName(name: String) {
        val clean = name.trim().ifBlank { "Warung Seblak" }
        prefs.edit().putString(KEY_STORE_NAME, clean).apply()
    }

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
        private const val KEY_IS_STORE_OPEN = "is_store_open"
        private const val KEY_REMINDER_INTERVAL_MINUTES = "reminder_interval_minutes"
        private const val KEY_STORE_NAME = "store_name"
    }
}
