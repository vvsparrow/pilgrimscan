package com.pilgrimscan.feat.auth.vault

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.model.SiteMasterProfile
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class CredentialVault(
    private val context: Context? = null
) {
    private val memoryCache = ConcurrentHashMap<String, CameraCredentials>()
    private var siteMasterCache: SiteMasterProfile = SiteMasterProfile()
    private val persistentPrefs: SharedPreferences? by lazy { initEncryptedPreferences() }

    init {
        loadPersistedData()
    }

    private fun initEncryptedPreferences(): SharedPreferences? {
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
        val masterKey = MasterKey.Builder(ctx)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            ctx,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private fun loadPersistedData() {
        val prefs = persistentPrefs ?: return
        try {
            prefs.getString(KEY_SITE_MASTER_PROFILE, null)?.let {
                CredentialSerializer.deserializeProfile(it)?.let { profile -> siteMasterCache = profile }
            }
            for ((key, value) in prefs.all) {
                if (key != KEY_SITE_MASTER_PROFILE && value is String) {
                    CredentialSerializer.deserializeCredentials(value)?.let { creds ->
                        memoryCache[key] = creds
                    }
                }
            }
        } catch (_: Exception) {}
    }

    fun getSiteMasterProfile(): SiteMasterProfile = siteMasterCache

    fun setSiteMasterProfile(profile: SiteMasterProfile) {
        siteMasterCache = profile
        persistentPrefs?.edit()?.putString(KEY_SITE_MASTER_PROFILE, CredentialSerializer.serializeProfile(profile))?.apply()
    }

    fun getCredentials(mac: String?, host: String): CameraCredentials {
        val normalizedMac = mac?.takeIf { it.isNotBlank() }?.let { DiscoveredDevice.normalizeMac(it) }
        val macCreds = normalizedMac?.let { memoryCache[it] }
        if (macCreds != null && macCreds.password.isNotEmpty()) {
            return macCreds
        }

        val hostCreds = if (host.isNotBlank()) memoryCache[host] else null
        if (hostCreds != null && hostCreds.password.isNotEmpty()) {
            return hostCreds
        }

        if (siteMasterCache.isEnabled && siteMasterCache.password.isNotEmpty()) {
            return CameraCredentials(siteMasterCache.username, siteMasterCache.password)
        }

        return macCreds ?: hostCreds ?: CameraCredentials(CameraCredentials.DEFAULT_USERNAME, "")
    }

    fun getCredentials(host: String): CameraCredentials = getCredentials(mac = null, host = host)

    fun setCredentials(mac: String?, host: String, credentials: CameraCredentials) {
        val normalizedMac = mac?.takeIf { it.isNotBlank() }?.let { DiscoveredDevice.normalizeMac(it) }
        val serialized = CredentialSerializer.serializeCredentials(credentials)

        normalizedMac?.let { memoryCache[it] = credentials }
        if (host.isNotBlank()) memoryCache[host] = credentials

        persistentPrefs?.edit()?.apply {
            normalizedMac?.let { putString(it, serialized) }
            if (host.isNotBlank()) putString(host, serialized)
            apply()
        }
    }

    fun setCredentials(host: String, credentials: CameraCredentials) =
        setCredentials(mac = null, host = host, credentials = credentials)

    fun removeCredentials(mac: String?, host: String) {
        val normalizedMac = mac?.takeIf { it.isNotBlank() }?.let { DiscoveredDevice.normalizeMac(it) }
        normalizedMac?.let { memoryCache.remove(it) }
        if (host.isNotBlank()) memoryCache.remove(host)

        persistentPrefs?.edit()?.apply {
            normalizedMac?.let { remove(it) }
            if (host.isNotBlank()) remove(host)
            apply()
        }
    }

    fun clear() {
        memoryCache.clear()
        siteMasterCache = SiteMasterProfile()
        persistentPrefs?.edit()?.clear()?.apply()
    }

    fun getPresets(): List<CameraCredentials> = PRESET_LIST

    companion object {
        private const val PREFS_FILE_NAME = "pilgrim_vault_secure_store"
        private const val KEY_SITE_MASTER_PROFILE = "__site_master_profile__"

        private val PRESET_LIST = listOf(
            CameraCredentials("admin", "admin"),
            CameraCredentials("admin", "12345"),
            CameraCredentials("admin", "123456"),
            CameraCredentials("admin", "admin123"),
            CameraCredentials("admin", "admin12345"),
            CameraCredentials("admin", "fliradmin"),
            CameraCredentials("admin", "pass"),
            CameraCredentials("root", "root"),
            CameraCredentials("root", "pass"),
            CameraCredentials("admin", "")
        )
    }
}
