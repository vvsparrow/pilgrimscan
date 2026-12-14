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
    fun testSetAndRetrieveCredentialsByHost() {
        val vault = CredentialVault()
        vault.setCredentials("192.168.1.50", CameraCredentials("admin", "SecretPass123"))
        val retrieved = vault.getCredentials("192.168.1.50")
        assertEquals("admin", retrieved.username)
        assertEquals("SecretPass123", retrieved.password)
    }

    @Test
    fun testSetWithMacAndRetrieveWithMacAndHost() {
        val vault = CredentialVault()
        val mac = "AA:BB:CC:DD:EE:FF"
        val ip = "10.0.0.182"
        vault.setCredentials(mac, ip, CameraCredentials("operator", "P@ssw0rd"))

        // Lookup by MAC directly
        val byMac = vault.getCredentials(mac = mac, host = "")
        assertEquals("operator", byMac.username)
        assertEquals("P@ssw0rd", byMac.password)

        // Lookup by Host fallback
        val byHost = vault.getCredentials(mac = null, host = ip)
        assertEquals("operator", byHost.username)
        assertEquals("P@ssw0rd", byHost.password)
    }

    @Test
    fun testDhcpIpChangePreservesCredentialsByMac() {
        val vault = CredentialVault()
        val mac = "00-11-22-33-44-55"
        val oldIp = "192.168.1.100"
        val newIpAfterDhcp = "192.168.1.155"

        // Installer configures camera on initial IP
        vault.setCredentials(mac, oldIp, CameraCredentials("admin", "CameraSecure2026"))

        // Next day DHCP changed IP, but MAC remains identical
        val resolved = vault.getCredentials(mac = mac, host = newIpAfterDhcp)
        assertEquals("CameraSecure2026", resolved.password)
    }

    @Test
    fun testMacNormalizationMatchesVariants() {
        val vault = CredentialVault()
        val dashMac = "00-aa-bb-cc-dd-ee"
        val colonMac = "00:AA:BB:CC:DD:EE"

        vault.setCredentials(dashMac, "10.0.0.1", CameraCredentials("root", "custom"))
        val retrieved = vault.getCredentials(mac = colonMac, host = "10.0.0.1")
        assertEquals("custom", retrieved.password)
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
        vault.setCredentials(mac = "AA:BB:CC:11:22:33", host = "10.0.0.1", credentials = CameraCredentials("admin", "pass"))
        vault.removeCredentials(mac = "AA:BB:CC:11:22:33", host = "10.0.0.1")
        assertEquals("", vault.getCredentials("10.0.0.1").password)
    }
}
