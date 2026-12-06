package com.pilgrimscan.feat.media.rtsp

import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import org.junit.Assert.assertEquals
import org.junit.Test

class RtspUriResolverTest {
    private val resolver = RtspUriResolver()

    @Test
    fun testHikvisionSubStreamUriResolution() {
        val device =
            DiscoveredDevice(
                macAddress = "AA:BB:CC:DD:EE:FF",
                ipAddress = "192.168.1.64",
                rtspPort = 554,
                vendor = CameraVendor.HIKVISION,
            )
        val creds = CameraCredentials("admin", "Pass 123")
        val uri = resolver.resolveSubStreamUri(device, creds)

        assertEquals("rtsp://admin:Pass+123@192.168.1.64:554/Streaming/Channels/102", uri)
    }

    @Test
    fun testDahuaSubStreamUriResolution() {
        val device =
            DiscoveredDevice(
                macAddress = "11:22:33:44:55:66",
                ipAddress = "192.168.1.108",
                rtspPort = 554,
                vendor = CameraVendor.DAHUA,
            )
        val creds = CameraCredentials("admin", "admin")
        val uri = resolver.resolveSubStreamUri(device, creds)

        assertEquals("rtsp://admin:admin@192.168.1.108:554/cam/realmonitor?channel=1&subtype=1", uri)
    }

    @Test
    fun testUniviewSubStreamUriResolution() {
        val device =
            DiscoveredDevice(
                macAddress = "22:33:44:55:66:77",
                ipAddress = "192.168.1.200",
                rtspPort = 554,
                vendor = CameraVendor.UNIVIEW,
            )
        val creds = CameraCredentials("admin", "123456")
        val uri = resolver.resolveSubStreamUri(device, creds)

        assertEquals("rtsp://admin:123456@192.168.1.200:554/unicast/c1/s1/live", uri)
    }

    @Test
    fun testSubStreamWithoutCredentials() {
        val device =
            DiscoveredDevice(
                macAddress = "33:44:55:66:77:88",
                ipAddress = "192.168.1.15",
                rtspPort = 554,
                vendor = CameraVendor.HIKVISION,
            )
        val creds = CameraCredentials("", "")
        val uri = resolver.resolveSubStreamUri(device, creds)

        assertEquals("rtsp://192.168.1.15:554/Streaming/Channels/102", uri)
    }
}
