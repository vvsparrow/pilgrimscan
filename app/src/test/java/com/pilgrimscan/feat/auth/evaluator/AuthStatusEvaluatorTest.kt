package com.pilgrimscan.feat.auth.evaluator

import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.model.SiteMasterProfile
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.auth.verifier.AuthVerificationOutcome
import com.pilgrimscan.feat.auth.verifier.AuthVerificationStore
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class AuthStatusEvaluatorTest {
    private lateinit var vault: CredentialVault
    private lateinit var verificationStore: AuthVerificationStore
    private lateinit var evaluator: AuthStatusEvaluator

    @Before
    fun setUp() {
        vault = CredentialVault()
        verificationStore = AuthVerificationStore()
        evaluator = AuthStatusEvaluator(vault, verificationStore)
    }

    @Test
    fun givenUnactivatedDevice_whenEvaluate_thenReturnsFactoryDefaultRisk() {
        val device =
            DiscoveredDevice(
                macAddress = "AA:BB:CC:11:22:33",
                ipAddress = "192.168.1.64",
                isActivated = false,
                vendor = CameraVendor.HIKVISION,
            )
        assertEquals(CameraAuthStatus.FACTORY_DEFAULT, evaluator.evaluate(device))
    }

    @Test
    fun givenDeviceWithNoCredentials_whenEvaluate_thenReturnsUnauthorized() {
        val device =
            DiscoveredDevice(
                macAddress = "AA:BB:CC:11:22:33",
                ipAddress = "192.168.1.64",
                isActivated = true,
                vendor = CameraVendor.HIKVISION,
            )
        assertEquals(CameraAuthStatus.UNAUTHORIZED, evaluator.evaluate(device))
    }

    @Test
    fun givenDeviceWithFactoryDefaultPassword_whenEvaluate_thenReturnsFactoryDefaultRisk() {
        val device =
            DiscoveredDevice(
                macAddress = "AA:BB:CC:11:22:33",
                ipAddress = "192.168.1.64",
                isActivated = true,
                vendor = CameraVendor.DAHUA,
            )

        for (defaultPass in listOf("admin", "12345", "123456", "admin123", "password", "ADMIN")) {
            vault.setCredentials(device.macAddress, device.ipAddress, CameraCredentials("admin", defaultPass))
            assertEquals("Expected FACTORY_DEFAULT for $defaultPass", CameraAuthStatus.FACTORY_DEFAULT, evaluator.evaluate(device))
        }
    }

    @Test
    fun givenUnverifiedCustomPassword_whenEvaluate_thenReturnsSavedUnverified() {
        val device =
            DiscoveredDevice(
                macAddress = "8C:90:2D:11:22:33",
                ipAddress = "10.0.0.182",
                isActivated = true,
                vendor = CameraVendor.TP_LINK,
            )
        vault.setCredentials(device.macAddress, device.ipAddress, CameraCredentials("tapo_admin", "Secur3P@ss!2026"))
        assertEquals(CameraAuthStatus.SAVED_UNVERIFIED, evaluator.evaluate(device))
    }

    @Test
    fun givenNetworkVerificationTransitions_whenEvaluate_thenReflectsOutcomeAndInvalidatesOnChange() {
        val device =
            DiscoveredDevice(
                macAddress = "8C:90:2D:11:22:33",
                ipAddress = "10.0.0.182",
                isActivated = true,
                vendor = CameraVendor.TP_LINK,
            )
        val creds = CameraCredentials("tapo_admin", "Secur3P@ss!2026")
        vault.setCredentials(device.macAddress, device.ipAddress, creds)

        verificationStore.markChecking(device, creds)
        assertEquals(CameraAuthStatus.CHECKING, evaluator.evaluate(device))

        verificationStore.markOutcome(device, creds, AuthVerificationOutcome.VERIFIED)
        assertEquals(CameraAuthStatus.AUTHORIZED, evaluator.evaluate(device))

        val updatedCreds = CameraCredentials("wrong_user", "Secur3P@ss!2026")
        vault.setCredentials(device.macAddress, device.ipAddress, updatedCreds)
        assertEquals(CameraAuthStatus.SAVED_UNVERIFIED, evaluator.evaluate(device))

        verificationStore.markOutcome(device, updatedCreds, AuthVerificationOutcome.REJECTED)
        assertEquals(CameraAuthStatus.UNAUTHORIZED, evaluator.evaluate(device))
    }

    @Test
    fun givenSiteMasterCredentialsFallback_whenEvaluate_thenResolvesFromSiteMaster() {
        val device =
            DiscoveredDevice(
                macAddress = "AA:BB:CC:44:55:66",
                ipAddress = "192.168.1.99",
                isActivated = true,
                vendor = CameraVendor.UNIVIEW,
            )

        vault.setSiteMasterProfile(SiteMasterProfile("admin", "123456", isEnabled = true))
        assertEquals(CameraAuthStatus.FACTORY_DEFAULT, evaluator.evaluate(device))

        val masterCreds = CameraCredentials("admin", "SiteK3y_Enterprise#2026")
        vault.setSiteMasterProfile(SiteMasterProfile(masterCreds.username, masterCreds.password, isEnabled = true))
        assertEquals(CameraAuthStatus.SAVED_UNVERIFIED, evaluator.evaluate(device))

        verificationStore.markOutcome(device, masterCreds, AuthVerificationOutcome.VERIFIED)
        assertEquals(CameraAuthStatus.AUTHORIZED, evaluator.evaluate(device))

        vault.setSiteMasterProfile(SiteMasterProfile(masterCreds.username, masterCreds.password, isEnabled = false))
        assertEquals(CameraAuthStatus.UNAUTHORIZED, evaluator.evaluate(device))
    }
}
