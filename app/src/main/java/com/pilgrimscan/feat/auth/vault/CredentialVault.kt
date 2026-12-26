package com.pilgrimscan.feat.auth.vault

import android.content.Context
import android.content.SharedPreferences
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.model.SiteMasterProfile
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import java.util.concurrent.ConcurrentHashMap

class CredentialVault(
    private val context: Context? = null,
) {
    private val memoryCache = ConcurrentHashMap<String, CameraCredentials>()
    private val hostToMac = ConcurrentHashMap<String, String>()
    private val deviceNames = ConcurrentHashMap<String, String>()
    private var siteMasterCache: SiteMasterProfile = SiteMasterProfile()
    private val persistentPrefs: SharedPreferences? by lazy { EncryptedVaultPrefs.open(context) }

    init {
        loadPersistedData()
    }

    private fun loadPersistedData() {
        val prefs = persistentPrefs ?: return
        try {
            prefs.getString(KEY_SITE_MASTER_PROFILE, null)?.let {
                CredentialSerializer.deserializeProfile(it)?.let { profile -> siteMasterCache = profile }
            }
            for ((key, value) in prefs.all) {
                if (value !is String || key == KEY_SITE_MASTER_PROFILE) continue
                if (key.startsWith(PREFIX_DEVICE_NAME)) {
                    val mac = key.removePrefix(PREFIX_DEVICE_NAME)
                    if (mac.isNotBlank() && value.isNotBlank()) {
                        deviceNames[mac] = value
                    }
                } else {
                    CredentialSerializer.deserializeCredentials(value)?.let { creds ->
                        memoryCache[key] = creds
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    fun bindHostToMac(host: String, mac: String?) {
        val normalizedMac = mac?.takeIf { it.isNotBlank() }?.let { DiscoveredDevice.normalizeMac(it) } ?: return
        if (host.isNotBlank()) hostToMac[host] = normalizedMac
    }

    fun setDeviceName(mac: String?, name: String?) {
        val normalizedMac = mac?.takeIf { it.isNotBlank() }?.let { DiscoveredDevice.normalizeMac(it) } ?: return
        val clean = name?.trim().orEmpty()
        if (clean.isEmpty()) {
            deviceNames.remove(normalizedMac)
            persistentPrefs?.edit()?.remove("$PREFIX_DEVICE_NAME$normalizedMac")?.apply()
        } else {
            deviceNames[normalizedMac] = clean
            persistentPrefs?.edit()?.putString("$PREFIX_DEVICE_NAME$normalizedMac", clean)?.apply()
        }
    }

    fun getDeviceName(mac: String?): String? {
        val normalizedMac = mac?.takeIf { it.isNotBlank() }?.let { DiscoveredDevice.normalizeMac(it) } ?: return null
        return deviceNames[normalizedMac]
    }

    fun getAllDeviceNames(): Map<String, String> = HashMap(deviceNames)

    fun getSiteMasterProfile(): SiteMasterProfile = siteMasterCache

    fun setSiteMasterProfile(profile: SiteMasterProfile) {
        siteMasterCache = profile
        persistentPrefs?.edit()?.putString(KEY_SITE_MASTER_PROFILE, CredentialSerializer.serializeProfile(profile))?.apply()
    }

    fun getCredentials(mac: String?, host: String): CameraCredentials {
        val normalizedMac = mac?.takeIf { it.isNotBlank() }?.let { DiscoveredDevice.normalizeMac(it) }
        val macCreds = normalizedMac?.let { memoryCache[it] }
        if (macCreds != null && macCreds.password.isNotEmpty()) return macCreds

        val hostCreds = if (host.isNotBlank()) memoryCache[host] else null
        if (hostCreds != null && hostCreds.password.isNotEmpty()) return hostCreds

        val mappedCreds = if (host.isNotBlank()) hostToMac[host]?.let { memoryCache[it] } else null
        if (mappedCreds != null && mappedCreds.password.isNotEmpty()) return mappedCreds

        if (siteMasterCache.isEnabled && siteMasterCache.password.isNotEmpty()) {
            return CameraCredentials(siteMasterCache.username, siteMasterCache.password)
        }

        return macCreds ?: hostCreds ?: mappedCreds ?: CameraCredentials(CameraCredentials.DEFAULT_USERNAME, "")
    }

    fun getCredentials(host: String): CameraCredentials = getCredentials(mac = null, host = host)

    fun setCredentials(mac: String?, host: String, credentials: CameraCredentials) {
        val normalizedMac = mac?.takeIf { it.isNotBlank() }?.let { DiscoveredDevice.normalizeMac(it) }
        val serialized = CredentialSerializer.serializeCredentials(credentials)
        normalizedMac?.let { memoryCache[it] = credentials }
        if (host.isNotBlank()) {
            memoryCache[host] = credentials
            if (normalizedMac != null) hostToMac[host] = normalizedMac
        }
        persistentPrefs?.edit()?.apply {
            normalizedMac?.let { putString(it, serialized) }
            if (host.isNotBlank()) putString(host, serialized)
            apply()
        }
    }

    fun setCredentials(host: String, credentials: CameraCredentials) = setCredentials(mac = null, host = host, credentials = credentials)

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
        hostToMac.clear()
        deviceNames.clear()
        siteMasterCache = SiteMasterProfile()
        persistentPrefs?.edit()?.clear()?.apply()
    }

    fun getPresets(): List<CameraCredentials> = PRESET_LIST

    companion object {
        private const val KEY_SITE_MASTER_PROFILE = "__site_master_profile__"
        private const val PREFIX_DEVICE_NAME = "__device_name__:"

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
