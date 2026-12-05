package com.pilgrimscan.feat.discovery.coordinator

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.discovery.model.DiscoveryMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryCoordinatorTest {
    @Test
    fun testMergeDevicesEnrichesMetadata() {
        val onvifDevice =
            DiscoveredDevice(
                macAddress = "AA:BB:CC:DD:EE:FF",
                ipAddress = "192.168.1.50",
                httpPort = 80,
                vendor = CameraVendor.ONVIF_GENERIC,
                model = "Generic ONVIF",
                onvifServiceUrl = "http://192.168.1.50:80/onvif/device_service",
                discoveryMethods = setOf(DiscoveryMethod.ONVIF),
            )

        val sadpDevice =
            DiscoveredDevice(
                macAddress = "AA:BB:CC:DD:EE:FF",
                ipAddress = "192.168.1.50",
                httpPort = 80,
                vendor = CameraVendor.HIKVISION,
                model = "DS-2CD2043G0-I",
                serialNumber = "DS-2CD2043G0-I20210101AAWR",
                firmwareVersion = "V5.5.80",
                isActivated = false,
                discoveryMethods = setOf(DiscoveryMethod.SADP),
            )

        val merged = onvifDevice.mergeWith(sadpDevice)

        assertEquals("AA:BB:CC:DD:EE:FF", merged.macAddress)
        assertEquals("192.168.1.50", merged.ipAddress)
        assertEquals(CameraVendor.HIKVISION, merged.vendor)
        assertEquals("Generic ONVIF", merged.model)
        assertEquals("DS-2CD2043G0-I20210101AAWR", merged.serialNumber)
        assertEquals("V5.5.80", merged.firmwareVersion)
        assertEquals("http://192.168.1.50:80/onvif/device_service", merged.onvifServiceUrl)
        assertFalse(merged.isActivated)
        assertTrue(merged.discoveryMethods.contains(DiscoveryMethod.ONVIF))
        assertTrue(merged.discoveryMethods.contains(DiscoveryMethod.SADP))
    }

    @Test
    fun testNormalizeMacRemovesDashesAndUppercases() {
        val input = "aa-bb-cc-11-22-33"
        assertEquals("AA:BB:CC:11:22:33", DiscoveredDevice.normalizeMac(input))
    }
}
