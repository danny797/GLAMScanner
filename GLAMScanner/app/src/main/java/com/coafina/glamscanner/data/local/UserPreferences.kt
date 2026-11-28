package com.coafina.glamscanner.data.local

import android.content.Context
import android.content.SharedPreferences

class UserPreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("glam_user_prefs", Context.MODE_PRIVATE)

    // Institución y Procedencia por defecto
    var defaultInstitution: String
        get() = prefs.getString(KEY_DEFAULT_INSTITUTION, "") ?: ""
        set(value) = prefs.edit().putString(KEY_DEFAULT_INSTITUTION, value.trim()).apply()

    var defaultOriginSite: String
        get() = prefs.getString(KEY_DEFAULT_ORIGIN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_DEFAULT_ORIGIN, value.trim()).apply()

    var defaultLicenseCode: String
        get() = prefs.getString(KEY_DEFAULT_LICENSE, "CC-BY-SA-4.0") ?: "CC-BY-SA-4.0"
        set(value) = prefs.edit().putString(KEY_DEFAULT_LICENSE, value.trim()).apply()

    // Configuración Estudio 360°
    var defaultSlotCount: Int
        get() = prefs.getInt(KEY_DEFAULT_SLOTS, 8)
        set(value) = prefs.edit().putInt(KEY_DEFAULT_SLOTS, value).apply()

    var autoRemoveBackground: Boolean
        get() = prefs.getBoolean(KEY_AUTO_REMOVE_BG, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_REMOVE_BG, value).apply()

    var csvDelimiter: String
        get() = prefs.getString(KEY_CSV_DELIMITER, ",") ?: ","
        set(value) = prefs.edit().putString(KEY_CSV_DELIMITER, value).apply()

    // Wikimedia Commons
    var wikimediaUsername: String
        get() = prefs.getString(KEY_WIKI_USER, "") ?: ""
        set(value) = prefs.edit().putString(KEY_WIKI_USER, value.trim()).apply()

    var wikimediaBotPassword: String
        get() = prefs.getString(KEY_WIKI_PASS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_WIKI_PASS, value.trim()).apply()

    var useBetaCluster: Boolean
        get() = prefs.getBoolean(KEY_USE_BETA, false)
        set(value) = prefs.edit().putBoolean(KEY_USE_BETA, value).apply()

    var rememberCredentials: Boolean
        get() = prefs.getBoolean(KEY_REMEMBER, true)
        set(value) = prefs.edit().putBoolean(KEY_REMEMBER, value).apply()

    var tripoApiKey: String
        get() = prefs.getString(KEY_TRIPO_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TRIPO_KEY, value.trim()).apply()

    // Tour de Bienvenida (Onboarding inicial)
    var hasCompletedOnboarding: Boolean
        get() = prefs.getBoolean(KEY_HAS_COMPLETED_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_HAS_COMPLETED_ONBOARDING, value).apply()

    fun clearCredentials() {
        prefs.edit().remove(KEY_WIKI_USER).remove(KEY_WIKI_PASS).apply()
    }

    companion object {
        private const val KEY_DEFAULT_INSTITUTION = "default_institution"
        private const val KEY_DEFAULT_ORIGIN = "default_origin"
        private const val KEY_DEFAULT_LICENSE = "default_license"
        private const val KEY_DEFAULT_SLOTS = "default_slots"
        private const val KEY_AUTO_REMOVE_BG = "auto_remove_bg"
        private const val KEY_CSV_DELIMITER = "csv_delimiter"
        private const val KEY_TRIPO_KEY = "tripo_api_key"
        private const val KEY_HAS_COMPLETED_ONBOARDING = "has_completed_onboarding"

        private const val KEY_WIKI_USER = "wiki_username"
        private const val KEY_WIKI_PASS = "wiki_bot_password"
        private const val KEY_USE_BETA = "wiki_use_beta"
        private const val KEY_REMEMBER = "wiki_remember_credentials"
    }
}
