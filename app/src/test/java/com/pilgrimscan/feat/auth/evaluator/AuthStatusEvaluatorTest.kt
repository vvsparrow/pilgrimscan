package com.pilgrimscan.feat.auth.evaluator

import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.model.SiteMasterProfile
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class AuthStatusEvaluatorTest {
    private lateinit var vault: CredentialVault
    private lateinit var evaluator: AuthStatusEvaluator

    @Before
    fun setUp() {
        vault = CredentialVault()
        evaluator = AuthStatusEvaluator(vault)
    }

    @Test
    fun givenUnactivatedDevice_whenEvaluate_thenReturnsFactoryDefaultRisk() {
        val device = DiscoveredDevice(
            macAddress = "AA:BB:CC:11:22:33",
            ipAddress = "192.168.1.64",
            isActivated = false,
            vendor = CameraVendor.HIKVISION
        )
        val status = evaluator.evaluate(device)
        assertEquals(CameraAuthStatus.FACTORY_DEFAULT, status)
    }

    @Test
    fun givenDeviceWithNoCredentials_whenEvaluate_thenReturnsUnauthorized() {
        val device = DiscoveredDevice(
            macAddress = "AA:BB:CC:11:22:33",
            ipAddress = "192.168.1.64",
            isActivated = true,
            vendor = CameraVendor.HIKVISION
        )
        val status = evaluator.evaluate(device)
        assertEquals(CameraAuthStatus.UNAUTHORIZED, status)
    }

    @Test
    fun givenDeviceWithFactoryDefaultPassword_whenEvaluate_thenReturnsFactoryDefaultRisk() {
        val device = DiscoveredDevice(
            macAddress = "AA:BB:CC:11:22:33",
            ipAddress = "192.168.1.64",
            isActivated = true,
            vendor = CameraVendor.DAHUA
        )

        for (defaultPass in listOf("admin", "12345", "123456", "admin123", "password", "ADMIN")) {
            vault.setCredentials(device.macAddress, device.ipAddress, CameraCredentials("admin", defaultPass))
            val status = evaluator.evaluate(device)
            assertEquals("Expected FACTORY_DEFAULT for $defaultPass", CameraAuthStatus.FACTORY_DEFAULT, status)
        }
    }

    @Test
    fun givenDeviceWithCustomSecurePassword_whenEvaluate_thenReturnsAuthorized() {
        val device = DiscoveredDevice(
            macAddress = "8C:90:2D:11:22:33",
            ipAddress = "10.0.0.182",
            isActivated = true,
            vendor = CameraVendor.TP_LINK
        )
        vault.setCredentials(device.macAddress, device.ipAddress, CameraCredentials("tapo_admin", "Secur3P@ss!2026"))

        val status = evaluator.evaluate(device)
        assertEquals(CameraAuthStatus.AUTHORIZED, status)
    }

    @Test
    fun givenSiteMasterCredentialsFallback_whenEvaluate_thenResolvesStatusFromSiteMaster() {
        val device = DiscoveredDevice(
            macAddress = "AA:BB:CC:44:55:66",
            ipAddress = "192.168.1.99",
            isActivated = true,
            vendor = CameraVendor.UNIVIEW
        )

        vault.setSiteMasterProfile(SiteMasterProfile("admin", "123456", isEnabled = true))
        assertEquals(CameraAuthStatus.FACTORY_DEFAULT, evaluator.evaluate(device))

        vault.setSiteMasterProfile(SiteMasterProfile("admin", "SiteK3y_Enterprise#2026", isEnabled = true))
        assertEquals(CameraAuthStatus.AUTHORIZED, evaluator.evaluate(device))

        vault.setSiteMasterProfile(SiteMasterProfile("admin", "SiteK3y_Enterprise#2026", isEnabled = false))
        assertEquals(CameraAuthStatus.UNAUTHORIZED, evaluator.evaluate(device))
    }

    @Test
    fun givenDeviceSpecificPasswordOverridesSiteMaster() {
        val device = DiscoveredDevice(
            macAddress = "AA:BB:CC:77:88:99",
            ipAddress = "192.168.1.150",
            isActivated = true,
            vendor = CameraVendor.HIKVISION
        )
        vault.setSiteMasterProfile(SiteMasterProfile("admin", "MasterSecureKey123!", isEnabled = true))
        vault.setCredentials(device.macAddress, device.ipAddress, CameraCredentials("admin", "12345"))
        assertEquals(CameraAuthStatus.FACTORY_DEFAULT, evaluator.evaluate(device))
    }
}
