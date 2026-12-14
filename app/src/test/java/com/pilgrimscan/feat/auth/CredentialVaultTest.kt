package com.pilgrimscan.feat.auth

import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.model.SiteMasterProfile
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

        val byMac = vault.getCredentials(mac = mac, host = "")
        assertEquals("operator", byMac.username)
        assertEquals("P@ssw0rd", byMac.password)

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

        vault.setCredentials(mac, oldIp, CameraCredentials("admin", "CameraSecure2026"))

        val resolved = vault.getCredentials(mac = mac, host = newIpAfterDhcp)
        assertEquals("CameraSecure2026", resolved.password)
    }

    @Test
    fun testSiteMasterInheritanceForUnconfiguredCameras() {
        val vault = CredentialVault()
        val sitePass = "SiteMasterSuper2026!"
        vault.setSiteMasterProfile(SiteMasterProfile(username = "admin", password = sitePass, isEnabled = true))

        val cameraCreds = vault.getCredentials(mac = "11:22:33:44:55:66", host = "192.168.1.77")
        assertEquals("admin", cameraCreds.username)
        assertEquals(sitePass, cameraCreds.password)
    }

    @Test
    fun testCameraSpecificOverrideTakesPrecedenceOverSiteMaster() {
        val vault = CredentialVault()
        vault.setSiteMasterProfile(SiteMasterProfile(username = "admin", password = "GlobalSitePassword", isEnabled = true))

        val specialMac = "AA:11:22:33:44:55"
        val specialPass = "SpecialVIPCameraPass"
        vault.setCredentials(mac = specialMac, host = "192.168.1.200", credentials = CameraCredentials("admin", specialPass))

        val overridden = vault.getCredentials(mac = specialMac, host = "192.168.1.200")
        assertEquals(specialPass, overridden.password)

        val standardCamera = vault.getCredentials(mac = "BB:22:33:44:55:66", host = "192.168.1.201")
        assertEquals("GlobalSitePassword", standardCamera.password)
    }

    @Test
    fun testDisabledSiteMasterDoesNotApply() {
        val vault = CredentialVault()
        vault.setSiteMasterProfile(SiteMasterProfile(username = "admin", password = "SecretPass", isEnabled = false))

        val creds = vault.getCredentials(mac = "CC:33:44:55:66:77", host = "192.168.1.202")
        assertEquals("", creds.password)
    }

    @Test
    fun testPresetsContainStandardDefaults() {
        val vault = CredentialVault()
        val presets = vault.getPresets()
        assertTrue(presets.any { it.username == "admin" && it.password == "12345" })
    }

    @Test
    fun testRemoveAndClear() {
        val vault = CredentialVault()
        vault.setCredentials(mac = "AA:BB:CC:11:22:33", host = "10.0.0.1", credentials = CameraCredentials("admin", "pass"))
        vault.setSiteMasterProfile(SiteMasterProfile("admin", "sitePass", true))
        vault.clear()

        assertEquals("", vault.getCredentials("10.0.0.1").password)
        assertEquals("", vault.getSiteMasterProfile().password)
    }
}
