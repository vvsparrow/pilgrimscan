package com.pilgrimscan.feat.export.builder

import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

class CommissioningReportBuilderTest {
    private lateinit var vault: CredentialVault
    private lateinit var authEvaluator: AuthStatusEvaluator
    private lateinit var builder: CommissioningReportBuilder

    @Before
    fun setUp() {
        vault = CredentialVault()
        authEvaluator = AuthStatusEvaluator(vault)
        builder = CommissioningReportBuilder(authEvaluator)
    }

    @Test
    fun givenDiscoveredDevices_whenBuildReport_thenComputesFields() {
        val devices =
            listOf(
                DiscoveredDevice(
                    macAddress = "00:11:22:33:44:55",
                    ipAddress = "192.168.1.100",
                    httpPort = 80,
                    vendor = CameraVendor.HIKVISION,
                    model = "DS-2CD2043G2-I",
                    serialNumber = "DS-12345",
                ),
                DiscoveredDevice(
                    macAddress = "AA:BB:CC:DD:EE:FF",
                    ipAddress = "192.168.1.101",
                    httpPort = 80,
                    vendor = CameraVendor.DAHUA,
                    model = "IPC-HFW2431S",
                ),
            )

        val report =
            builder.build(
                devices = devices,
                subnetCidr = "192.168.1.0/24",
                siteName = "Facility North",
                customNames = mapOf("00:11:22:33:44:55" to "Main Gate"),
            )

        assertEquals(2, report.totalDevices)
        assertEquals("Facility North", report.siteName)
        assertEquals("192.168.1.0/24", report.subnetCidr)
        assertEquals(1, report.devices[0].index)
        assertEquals(2, report.devices[1].index)
        assertEquals("Main Gate", report.devices[0].customName)
        assertEquals("", report.devices[1].customName)
        assertEquals("DS-2CD2043G2-I", report.devices[0].model)
        assertEquals(CameraVendor.HIKVISION.displayName, report.devices[0].vendor)
        assertEquals(CameraAuthStatus.UNAUTHORIZED, report.devices[0].authStatus)
        assertFalse(report.devices[0].rtspUrl.contains("@"))
    }
}
