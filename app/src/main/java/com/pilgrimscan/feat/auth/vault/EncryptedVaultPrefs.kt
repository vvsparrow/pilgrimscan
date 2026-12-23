package com.pilgrimscan.feat.auth.vault

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.io.File

internal object EncryptedVaultPrefs {
    private const val PREFS_FILE_NAME = "pilgrim_vault_secure_store"

    fun open(context: Context?): SharedPreferences? {
        val ctx = context ?: return null
        return try {
            createEncryptedPrefs(ctx)
        } catch (_: Exception) {
            try {
                val prefsFile = File(ctx.filesDir.parent, "shared_prefs/$PREFS_FILE_NAME.xml")
                if (prefsFile.exists()) prefsFile.delete()
                createEncryptedPrefs(ctx)
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun createEncryptedPrefs(ctx: Context): SharedPreferences {
        val masterKey =
            MasterKey.Builder(ctx)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

        return EncryptedSharedPreferences.create(
            ctx,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }
}
