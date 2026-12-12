package com.nska.app

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object BiometricCredentialStore {

    private const val FILE_NAME = "nska_secure_biometric_prefs"
    private const val KEY_ENABLED = "fp_enabled"
    private const val KEY_UID = "fp_uid"
    private const val KEY_EMAIL = "fp_email"
    private const val KEY_PASSWORD = "fp_password"

    private fun prefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context.applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            EncryptedSharedPreferences.create(
                context.applicationContext,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
        }
    }

    fun saveCredentials(context: Context, uid: String, email: String, password: String) {
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, true)
            .putString(KEY_UID, uid.trim())
            .putString(KEY_EMAIL, email.trim())
            .putString(KEY_PASSWORD, password)
            .apply()
    }

    fun isEnabled(context: Context): Boolean {
        val p = prefs(context)
        return p.getBoolean(KEY_ENABLED, false) &&
            !p.getString(KEY_EMAIL, "").isNullOrBlank() &&
            !p.getString(KEY_PASSWORD, "").isNullOrBlank()
    }

    fun getUid(context: Context): String = prefs(context).getString(KEY_UID, "").orEmpty()
    fun getEmail(context: Context): String = prefs(context).getString(KEY_EMAIL, "").orEmpty()
    fun getPassword(context: Context): String = prefs(context).getString(KEY_PASSWORD, "").orEmpty()

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
