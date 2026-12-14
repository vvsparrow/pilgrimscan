package com.pilgrimscan.feat.media.rtsp

import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import org.junit.Assert.assertEquals
import org.junit.Test

class RtspUriResolverTest {
    private val resolver = RtspUriResolver()

    @Test
    fun testTpLinkSubStreamUriResolution() {
        val device =
            DiscoveredDevice(
                macAddress = "8C:90:2D:11:22:33",
                ipAddress = "192.168.1.150",
                rtspPort = 554,
                vendor = CameraVendor.TP_LINK,
            )
        val creds = CameraCredentials("tapo_user", "Secret@123")
        val uri = resolver.resolveSubStreamUri(device, creds)

        assertEquals("rtsp://tapo_user:Secret%40123@192.168.1.150:554/stream2", uri)
    }

    @Test
    fun testTpLinkMainStreamUriResolution() {
        val device =
            DiscoveredDevice(
                macAddress = "F4:F2:6D:AA:BB:CC",
                ipAddress = "192.168.1.150",
                rtspPort = 554,
                vendor = CameraVendor.TP_LINK,
            )
        val creds = CameraCredentials("tapo_user", "Secret:Pass#1")
        val uri = resolver.resolveMainStreamUri(device, creds)

        assertEquals("rtsp://tapo_user:Secret%3APass%231@192.168.1.150:554/stream1", uri)
    }

    @Test
    fun testHikvisionStreamsUriResolution() {
        val device =
            DiscoveredDevice(
                macAddress = "AA:BB:CC:DD:EE:FF",
                ipAddress = "192.168.1.64",
                rtspPort = 554,
                vendor = CameraVendor.HIKVISION,
            )
        val creds = CameraCredentials("admin", "Pass 123")

        assertEquals(
            "rtsp://admin:Pass+123@192.168.1.64:554/Streaming/Channels/102",
            resolver.resolveSubStreamUri(device, creds),
        )
        assertEquals(
            "rtsp://admin:Pass+123@192.168.1.64:554/Streaming/Channels/101",
            resolver.resolveMainStreamUri(device, creds),
        )
    }

    @Test
    fun testDahuaStreamsUriResolution() {
        val device =
            DiscoveredDevice(
                macAddress = "11:22:33:44:55:66",
                ipAddress = "192.168.1.108",
                rtspPort = 554,
                vendor = CameraVendor.DAHUA,
            )
        val creds = CameraCredentials("admin", "admin")

        assertEquals(
            "rtsp://admin:admin@192.168.1.108:554/cam/realmonitor?channel=1&subtype=1",
            resolver.resolveSubStreamUri(device, creds),
        )
        assertEquals(
            "rtsp://admin:admin@192.168.1.108:554/cam/realmonitor?channel=1&subtype=0",
            resolver.resolveMainStreamUri(device, creds),
        )
    }

    @Test
    fun testUniviewStreamsUriResolution() {
        val device =
            DiscoveredDevice(
                macAddress = "22:33:44:55:66:77",
                ipAddress = "192.168.1.200",
                rtspPort = 554,
                vendor = CameraVendor.UNIVIEW,
            )
        val creds = CameraCredentials("admin", "123456")

        assertEquals(
            "rtsp://admin:123456@192.168.1.200:554/unicast/c1/s1/live",
            resolver.resolveSubStreamUri(device, creds),
        )
        assertEquals(
            "rtsp://admin:123456@192.168.1.200:554/unicast/c1/s0/live",
            resolver.resolveMainStreamUri(device, creds),
        )
    }

    @Test
    fun testGenericFallbackStreams() {
        val device =
            DiscoveredDevice(
                macAddress = "99:88:77:66:55:44",
                ipAddress = "192.168.1.250",
                rtspPort = 554,
                vendor = CameraVendor.ONVIF_GENERIC,
            )
        val creds = CameraCredentials("admin", "admin")

        assertEquals(
            "rtsp://admin:admin@192.168.1.250:554/h264Preview_01_sub",
            resolver.resolveSubStreamUri(device, creds),
        )
        assertEquals(
            "rtsp://admin:admin@192.168.1.250:554/h264Preview_01_main",
            resolver.resolveMainStreamUri(device, creds),
        )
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
