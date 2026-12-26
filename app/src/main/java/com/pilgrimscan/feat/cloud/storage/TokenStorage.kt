package com.pilgrimscan.feat.cloud.storage

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

interface TokenStorage {
    fun getAuthToken(): String?

    fun saveAuthToken(token: String)

    fun clearAuthToken()

    fun getLastEmail(): String? = null

    fun saveLastEmail(email: String) = Unit
}

class EncryptedTokenStorage(
    context: Context,
) : TokenStorage {
    private val masterKey =
        MasterKey
            .Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

    private val sharedPreferences =
        EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )

    override fun getAuthToken(): String? = sharedPreferences.getString(KEY_AUTH_TOKEN, null)

    override fun saveAuthToken(token: String) {
        sharedPreferences.edit().putString(KEY_AUTH_TOKEN, token).apply()
    }

    override fun clearAuthToken() {
        sharedPreferences.edit().remove(KEY_AUTH_TOKEN).apply()
    }

    override fun getLastEmail(): String? = sharedPreferences.getString(KEY_LAST_EMAIL, null)

    override fun saveLastEmail(email: String) {
        sharedPreferences.edit().putString(KEY_LAST_EMAIL, email).apply()
    }

    companion object {
        private const val SECURE_PREFS_FILE = "pilgrim_secure_partner_prefs"
        private const val KEY_AUTH_TOKEN = "jwt_partner_token"
        private const val KEY_LAST_EMAIL = "last_partner_email"
    }
}
