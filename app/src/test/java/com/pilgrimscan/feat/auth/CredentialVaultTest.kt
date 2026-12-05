package com.pilgrimscan.feat.auth

import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.vault.CredentialVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CredentialVaultTest {
    @Test
    fun testGetDefaultCredentialsForUnknownHost() {
        val vault = CredentialVault()
        val creds = vault.getCredentials("192.168.1.99")
        assertEquals("admin", creds.username)
        assertEquals("", creds.password)
    }

    @Test
    fun testSetAndRetrieveCredentials() {
        val vault = CredentialVault()
        vault.setCredentials("192.168.1.50", CameraCredentials("admin", "SecretPass123"))
        val retrieved = vault.getCredentials("192.168.1.50")
        assertEquals("admin", retrieved.username)
        assertEquals("SecretPass123", retrieved.password)
    }

    @Test
    fun testPresetsContainStandardDefaults() {
        val vault = CredentialVault()
        val presets = vault.getPresets()
        assertTrue(presets.any { it.username == "admin" && it.password == "12345" })
        assertTrue(presets.any { it.username == "admin" && it.password == "admin" })
    }

    @Test
    fun testRemoveAndClear() {
        val vault = CredentialVault()
        vault.setCredentials("10.0.0.1", CameraCredentials("admin", "pass"))
        vault.removeCredentials("10.0.0.1")
        assertEquals("", vault.getCredentials("10.0.0.1").password)
    }
}
