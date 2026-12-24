package com.pilgrimscan.feat.discovery.coordinator

import com.pilgrimscan.feat.discovery.model.CameraVendor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceVendorMatcherTest {
    @Test
    fun testIsTpLinkMacMatchesKnownOuis() {
        assertTrue(DeviceVendorMatcher.isTpLinkMac("8C:90:2D:11:22:33"))
        assertTrue(DeviceVendorMatcher.isTpLinkMac("f4-f2-6d-aa-bb-cc"))
        assertTrue(DeviceVendorMatcher.isTpLinkMac("00:31:92:00:11:22"))
        assertTrue(DeviceVendorMatcher.isTpLinkMac("54:af:97:12:34:56"))
    }

    @Test
    fun testIsTpLinkMacRejectsUnknownOrMalformed() {
        assertFalse(DeviceVendorMatcher.isTpLinkMac("AA:BB:CC:DD:EE:FF"))
        assertFalse(DeviceVendorMatcher.isTpLinkMac(""))
        assertFalse(DeviceVendorMatcher.isTpLinkMac(null))
        assertFalse(DeviceVendorMatcher.isTpLinkMac("192.168.1.1"))
    }

    @Test
    fun testResolveVendorIdentifiesTapoFromModelAndScope() {
        val vendorByModel =
            DeviceVendorMatcher.resolveVendor(
                macAddress = "AA:BB:CC:DD:EE:FF",
                hardware = "Tapo C310 1.0",
                scopes = emptyList(),
            )
        assertEquals(CameraVendor.TP_LINK, vendorByModel)

        val vendorByScope =
            DeviceVendorMatcher.resolveVendor(
                macAddress = "AA:BB:CC:DD:EE:FF",
                hardware = null,
                scopes = listOf("onvif://www.onvif.org/name/TP-Link_Camera", "onvif://www.onvif.org/hardware/Tapo"),
            )
        assertEquals(CameraVendor.TP_LINK, vendorByScope)
    }

    @Test
    fun testResolveVendorIdentifiesTapoFromMacWhenScopeIsGeneric() {
        val vendor =
            DeviceVendorMatcher.resolveVendor(
                macAddress = "8c:90:2d:fe:dc:ba",
                hardware = "IP Camera",
                scopes = listOf("onvif://www.onvif.org/type/Network_Video_Transmitter"),
            )
        assertEquals(CameraVendor.TP_LINK, vendor)
    }

    @Test
    fun testResolveVendorIdentifiesUniviewDespiteDipcFirmwareScope() {
        val vendorByScope =
            DeviceVendorMatcher.resolveVendor(
                macAddress = "C4:79:05:03:8D:20",
                hardware = "IPC2122LB-ADF40KM-G",
                scopes =
                    listOf(
                        "onvif://www.onvif.org/manufacturer/UNIVIEW",
                        "onvif://www.onvif.org/version/DIPC-B1216.3.2.220929",
                        "onvif://www.onvif.org/hardware/IPC2122LB-ADF40KM-G",
                    ),
            )
        assertEquals(CameraVendor.UNIVIEW, vendorByScope)

        val vendorByMacOnly =
            DeviceVendorMatcher.resolveVendor(
                macAddress = "C4:79:05:03:8D:20",
                hardware = "IPC2122LB-ADF40KM-G",
                scopes = listOf("onvif://www.onvif.org/version/DIPC-B1216.3.2.220929"),
            )
        assertEquals(CameraVendor.UNIVIEW, vendorByMacOnly)
    }

    @Test
    fun testResolveVendorIdentifiesOtherKnownVendors() {
        assertEquals(
            CameraVendor.HIKVISION,
            DeviceVendorMatcher.resolveVendor(null, "DS-2CD2043G0-I", emptyList()),
        )
        assertEquals(
            CameraVendor.DAHUA,
            DeviceVendorMatcher.resolveVendor(null, "IPC-HFW1230S", emptyList()),
        )
        assertEquals(
            CameraVendor.UNIVIEW,
            DeviceVendorMatcher.resolveVendor(null, "Uniview IPC", emptyList()),
        )
        assertEquals(
            CameraVendor.ONVIF_GENERIC,
            DeviceVendorMatcher.resolveVendor("AA:BB:CC:DD:EE:FF", "Generic Camera", emptyList()),
        )
    }
}
