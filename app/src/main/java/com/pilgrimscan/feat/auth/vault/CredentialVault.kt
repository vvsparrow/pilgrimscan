package com.pilgrimscan.feat.auth.vault

import android.content.Context
import android.content.SharedPreferences
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

class CredentialVault(
    private val context: Context? = null
) {
    private val memoryCache = ConcurrentHashMap<String, CameraCredentials>()
    private val persistentPrefs: SharedPreferences? by lazy { initEncryptedPreferences() }

    init {
        loadPersistedCredentials()
    }

    private fun initEncryptedPreferences(): SharedPreferences? {
        val ctx = context ?: return null
        return try {
            createEncryptedPrefs(ctx)
        } catch (_: Exception) {
            try {
                // Defensive recovery for corrupted Keystore / OEM anomalies
                val prefsFile = File(ctx.filesDir.parent, "shared_prefs/$PREFS_FILE_NAME.xml")
                if (prefsFile.exists()) {
                    prefsFile.delete()
                }
                createEncryptedPrefs(ctx)
            } catch (_: Exception) {
                // Unrecoverable Keystore error. Gracefully fall back to in-memory mode.
                null
            }
        }
    }

    private fun createEncryptedPrefs(ctx: Context): SharedPreferences {
        val masterKeyClass = Class.forName("androidx.security.crypto.MasterKey\$Builder")
        val masterKeyConstructor = masterKeyClass.getConstructor(Context::class.java)
        val masterKeyBuilder = masterKeyConstructor.newInstance(ctx)
        val schemeMethod = masterKeyClass.getMethod("setKeyScheme", Class.forName("androidx.security.crypto.MasterKey\$KeyScheme"))
        val keySchemeEnum = Class.forName("androidx.security.crypto.MasterKey\$KeyScheme").getField("AES256_GCM").get(null)
        schemeMethod.invoke(masterKeyBuilder, keySchemeEnum)
        val buildMethod = masterKeyClass.getMethod("build")
        val masterKey = buildMethod.invoke(masterKeyBuilder)

        val espClass = Class.forName("androidx.security.crypto.EncryptedSharedPreferences")
        val prefKeySchemeEnum = Class.forName("androidx.security.crypto.EncryptedSharedPreferences\$PrefKeyEncryptionScheme")
            .getField("AES256_SIV").get(null)
        val prefValueSchemeEnum = Class.forName("androidx.security.crypto.EncryptedSharedPreferences\$PrefValueEncryptionScheme")
            .getField("AES256_GCM").get(null)

        val createMethod = espClass.getMethod(
            "create",
            Context::class.java,
            String::class.java,
            Class.forName("androidx.security.crypto.MasterKey"),
            Class.forName("androidx.security.crypto.EncryptedSharedPreferences\$PrefKeyEncryptionScheme"),
            Class.forName("androidx.security.crypto.EncryptedSharedPreferences\$PrefValueEncryptionScheme")
        )

        return createMethod.invoke(
            null,
            ctx,
            PREFS_FILE_NAME,
            masterKey,
            prefKeySchemeEnum,
            prefValueSchemeEnum
        ) as SharedPreferences
    }

    private fun loadPersistedCredentials() {
        val prefs = persistentPrefs ?: return
        try {
            val allEntries = prefs.all
            for ((key, value) in allEntries) {
                if (value is String) {
                    deserializeCredentials(value)?.let { creds ->
                        memoryCache[key] = creds
                    }
                }
            }
        } catch (_: Exception) {
            // Memory cache remains functional
        }
    }

    fun getCredentials(mac: String?, host: String): CameraCredentials {
        val normalizedMac = mac?.takeIf { it.isNotBlank() }?.let { DiscoveredDevice.normalizeMac(it) }
        if (normalizedMac != null && memoryCache.containsKey(normalizedMac)) {
            return memoryCache[normalizedMac] ?: CameraCredentials()
        }
        if (host.isNotBlank() && memoryCache.containsKey(host)) {
            return memoryCache[host] ?: CameraCredentials()
        }
        return CameraCredentials(CameraCredentials.DEFAULT_USERNAME, "")
    }

    fun getCredentials(host: String): CameraCredentials = getCredentials(mac = null, host = host)

    fun setCredentials(
        mac: String?,
        host: String,
        credentials: CameraCredentials,
    ) {
        val normalizedMac = mac?.takeIf { it.isNotBlank() }?.let { DiscoveredDevice.normalizeMac(it) }
        val serialized = serializeCredentials(credentials)

        normalizedMac?.let { memoryCache[it] = credentials }
        if (host.isNotBlank()) {
            memoryCache[host] = credentials
        }

        persistentPrefs?.let { prefs ->
            prefs.edit().apply {
                normalizedMac?.let { putString(it, serialized) }
                if (host.isNotBlank()) {
                    putString(host, serialized)
                }
                apply()
            }
        }
    }

    fun setCredentials(
        host: String,
        credentials: CameraCredentials,
    ) {
        setCredentials(mac = null, host = host, credentials = credentials)
    }

    fun removeCredentials(mac: String?, host: String) {
        val normalizedMac = mac?.takeIf { it.isNotBlank() }?.let { DiscoveredDevice.normalizeMac(it) }

        normalizedMac?.let { memoryCache.remove(it) }
        if (host.isNotBlank()) {
            memoryCache.remove(host)
        }

        persistentPrefs?.let { prefs ->
            prefs.edit().apply {
                normalizedMac?.let { remove(it) }
                if (host.isNotBlank()) {
                    remove(host)
                }
                apply()
            }
        }
    }

    fun removeCredentials(host: String) {
        removeCredentials(mac = null, host = host)
    }

    fun clear() {
        memoryCache.clear()
        persistentPrefs?.edit()?.clear()?.apply()
    }

    fun getPresets(): List<CameraCredentials> = PRESET_LIST

    private fun serializeCredentials(credentials: CameraCredentials): String {
        val u = URLEncoder.encode(credentials.username, StandardCharsets.UTF_8.name())
        val p = URLEncoder.encode(credentials.password, StandardCharsets.UTF_8.name())
        return "$u:$p"
    }

    private fun deserializeCredentials(serialized: String): CameraCredentials? {
        val parts = serialized.split(":", limit = 2)
        if (parts.size != 2) return null
        return try {
            val u = URLDecoder.decode(parts[0], StandardCharsets.UTF_8.name())
            val p = URLDecoder.decode(parts[1], StandardCharsets.UTF_8.name())
            CameraCredentials(username = u, password = p)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val PREFS_FILE_NAME = "pilgrim_vault_secure_store"

        private val PRESET_LIST =
            listOf(
                CameraCredentials("admin", "admin"),
                CameraCredentials("admin", "12345"),
                CameraCredentials("admin", "123456"),
                CameraCredentials("admin", "admin123"),
                CameraCredentials("admin", "admin12345"),
                CameraCredentials("admin", "fliradmin"),
                CameraCredentials("admin", "pass"),
                CameraCredentials("root", "root"),
                CameraCredentials("root", "pass"),
                CameraCredentials("admin", ""),
            )
    }
}
