package com.pilgrimscan.feat.auth.evaluator

import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.auth.verifier.AuthVerificationStore
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice

class AuthStatusEvaluator(
    private val vault: CredentialVault,
    private val verificationStore: AuthVerificationStore = AuthVerificationStore(),
) {
    fun evaluate(device: DiscoveredDevice): CameraAuthStatus {
        if (!device.isActivated) {
            return CameraAuthStatus.FACTORY_DEFAULT
        }

        val creds = vault.getCredentials(device.macAddress, device.ipAddress)
        if (creds.password.isBlank()) {
            return CameraAuthStatus.UNAUTHORIZED
        }

        if (isFactoryDefaultPassword(creds.username, creds.password)) {
            return CameraAuthStatus.FACTORY_DEFAULT
        }

        return verificationStore.getStatus(device, creds) ?: CameraAuthStatus.SAVED_UNVERIFIED
    }

    fun isFactoryDefaultPassword(
        username: String,
        password: String,
    ): Boolean {
        if (password.isBlank()) return true
        val normalizedPass = password.trim().lowercase()
        return FACTORY_DEFAULT_PASSWORDS.contains(normalizedPass)
    }

    companion object {
        val FACTORY_DEFAULT_PASSWORDS =
            setOf(
                "admin",
                "12345",
                "123456",
                "admin123",
                "admin12345",
                "pass",
                "password",
                "root",
                "fliradmin",
                "1234",
                "12345678",
                "user",
                "1111",
                "123456a",
                "admin1234",
                "system",
            )
    }
}
