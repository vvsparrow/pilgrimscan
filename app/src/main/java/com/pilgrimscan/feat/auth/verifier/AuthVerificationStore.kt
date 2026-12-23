package com.pilgrimscan.feat.auth.verifier

import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import java.util.concurrent.ConcurrentHashMap

class AuthVerificationStore {
    private data class Entry(
        val signature: String,
        val status: CameraAuthStatus,
    )

    private val entries = ConcurrentHashMap<String, Entry>()

    fun markChecking(
        device: DiscoveredDevice,
        credentials: CameraCredentials,
    ) {
        entries[deviceKey(device)] = Entry(signature(credentials), CameraAuthStatus.CHECKING)
    }

    fun markOutcome(
        device: DiscoveredDevice,
        credentials: CameraCredentials,
        outcome: AuthVerificationOutcome,
    ): CameraAuthStatus {
        val status =
            when (outcome) {
                AuthVerificationOutcome.VERIFIED -> CameraAuthStatus.AUTHORIZED
                AuthVerificationOutcome.REJECTED -> CameraAuthStatus.UNAUTHORIZED
                AuthVerificationOutcome.UNREACHABLE -> CameraAuthStatus.SAVED_UNVERIFIED
            }
        entries[deviceKey(device)] = Entry(signature(credentials), status)
        return status
    }

    fun getStatus(
        device: DiscoveredDevice,
        credentials: CameraCredentials,
    ): CameraAuthStatus? {
        val entry = entries[deviceKey(device)] ?: return null
        return if (entry.signature == signature(credentials)) entry.status else null
    }

    fun clear() {
        entries.clear()
    }

    private fun deviceKey(device: DiscoveredDevice): String =
        device.macAddress.ifBlank { device.ipAddress }.uppercase()

    private fun signature(credentials: CameraCredentials): String =
        "${credentials.username}\u0000${credentials.password}"
}
