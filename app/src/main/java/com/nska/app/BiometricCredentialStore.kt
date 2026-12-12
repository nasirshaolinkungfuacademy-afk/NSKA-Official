package com.nska.app

import android.content.Context

object BiometricCredentialStore {

    private const val PREFS_NAME = "nska_biometric_prefs"
    private const val KEY_ENABLED = "biometric_enabled"
    private const val KEY_UID = "biometric_uid"
    private const val KEY_EMAIL = "biometric_email"
    private const val KEY_PASSWORD = "biometric_password"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_ENABLED, false)
    }

    fun getUid(context: Context): String {
        return prefs(context).getString(KEY_UID, "").orEmpty()
    }

    fun getEmail(context: Context): String {
        return prefs(context).getString(KEY_EMAIL, "").orEmpty()
    }

    fun getPassword(context: Context): String {
        return prefs(context).getString(KEY_PASSWORD, "").orEmpty()
    }

    fun saveUid(context: Context, uid: String) {
        prefs(context).edit()
            .putString(KEY_UID, uid.trim())
            .apply()
    }

    fun saveCredentials(
        context: Context,
        uid: String,
        email: String,
        password: String
    ) {
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, true)
            .putString(KEY_UID, uid.trim())
            .putString(KEY_EMAIL, email.trim())
            .putString(KEY_PASSWORD, password)
            .apply()
    }

    fun clear(context: Context) {
        prefs(context).edit()
            .remove(KEY_ENABLED)
            .remove(KEY_UID)
            .remove(KEY_EMAIL)
            .remove(KEY_PASSWORD)
            .apply()
    }
}
