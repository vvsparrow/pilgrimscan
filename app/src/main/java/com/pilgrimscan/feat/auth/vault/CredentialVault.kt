package com.pilgrimscan.feat.auth.vault

import com.pilgrimscan.feat.auth.model.CameraCredentials
import java.util.concurrent.ConcurrentHashMap

class CredentialVault {
    private val hostCredentials = ConcurrentHashMap<String, CameraCredentials>()

    fun getCredentials(host: String): CameraCredentials = hostCredentials[host] ?: CameraCredentials(CameraCredentials.DEFAULT_USERNAME, "")

    fun setCredentials(
        host: String,
        credentials: CameraCredentials,
    ) {
        hostCredentials[host] = credentials
    }

    fun removeCredentials(host: String) {
        hostCredentials.remove(host)
    }

    fun clear() {
        hostCredentials.clear()
    }

    fun getPresets(): List<CameraCredentials> = PRESET_LIST

    companion object {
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
