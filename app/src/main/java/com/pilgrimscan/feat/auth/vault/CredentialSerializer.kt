package com.pilgrimscan.feat.auth.vault

import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.model.SiteMasterProfile
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object CredentialSerializer {
    fun serializeCredentials(credentials: CameraCredentials): String {
        val u = URLEncoder.encode(credentials.username, StandardCharsets.UTF_8.name())
        val p = URLEncoder.encode(credentials.password, StandardCharsets.UTF_8.name())
        return "$u:$p"
    }

    fun deserializeCredentials(serialized: String): CameraCredentials? {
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

    fun serializeProfile(profile: SiteMasterProfile): String {
        val u = URLEncoder.encode(profile.username, StandardCharsets.UTF_8.name())
        val p = URLEncoder.encode(profile.password, StandardCharsets.UTF_8.name())
        val e = if (profile.isEnabled) "1" else "0"
        return "$u:$p:$e"
    }

    fun deserializeProfile(serialized: String): SiteMasterProfile? {
        val parts = serialized.split(":", limit = 3)
        if (parts.size < 2) return null
        return try {
            val u = URLDecoder.decode(parts[0], StandardCharsets.UTF_8.name())
            val p = URLDecoder.decode(parts[1], StandardCharsets.UTF_8.name())
            val isEnabled = if (parts.size >= 3) parts[2] == "1" else p.isNotEmpty()
            SiteMasterProfile(username = u, password = p, isEnabled = isEnabled)
        } catch (_: Exception) {
            null
        }
    }
}
