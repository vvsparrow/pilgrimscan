package com.pilgrimscan.feat.media.snapshot

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SnapshotUriResolverTest {
    private val resolver = SnapshotUriResolver()

    @Test
    fun testTpLinkReturnsNullPrimarySnapshotUrl() {
        val device =
            DiscoveredDevice(
                macAddress = "8C:90:2D:11:22:33",
                ipAddress = "10.0.0.182",
                httpPort = 2020,
                vendor = CameraVendor.TP_LINK,
            )
        assertNull(resolver.resolvePrimarySnapshotUrl(device))
    }

    @Test
    fun testHikvisionCandidatesAndPrimaryUrl() {
        val device =
            DiscoveredDevice(
                macAddress = "AA:BB:CC:DD:EE:FF",
                ipAddress = "192.168.1.64",
                httpPort = 80,
                vendor = CameraVendor.HIKVISION,
            )
        val uris = resolver.resolveCandidateUris(device)
        assertTrue(uris.isNotEmpty())
        assertEquals("http://192.168.1.64:80/ISAPI/Streaming/channels/101/picture", uris[0])
        assertEquals("http://192.168.1.64:80/ISAPI/Streaming/channels/1/picture", uris[1])
        assertEquals("http://192.168.1.64:80/ISAPI/Streaming/channels/101/picture", resolver.resolvePrimarySnapshotUrl(device))
    }

    @Test
    fun testDahuaCandidatesAndPrimaryUrl() {
        val device =
            DiscoveredDevice(
                macAddress = "11:22:33:44:55:66",
                ipAddress = "192.168.1.108",
                httpPort = 8080,
                vendor = CameraVendor.DAHUA,
            )
        val uris = resolver.resolveCandidateUris(device)
        assertTrue(uris.isNotEmpty())
        assertEquals("http://192.168.1.108:8080/cgi-bin/snapshot.cgi?channel=1", uris[0])
        assertEquals("http://192.168.1.108:8080/cgi-bin/snapshot.cgi?channel=1", resolver.resolvePrimarySnapshotUrl(device))
    }

    @Test
    fun testUniviewCandidatesAndPrimaryUrl() {
        val device =
            DiscoveredDevice(
                macAddress = "C4:79:05:03:8D:20",
                ipAddress = "192.168.1.200",
                httpPort = 80,
                vendor = CameraVendor.UNIVIEW,
            )
        val uris = resolver.resolveCandidateUris(device)
        assertTrue(uris.size >= 3)
        assertEquals("http://192.168.1.200:80/LAPI/V1.0/Channels/0/Media/Video/Streams/0/Snapshot", uris[0])
        assertEquals("http://192.168.1.200:80/LAPI/V1.0/Channels/0/Media/Snapshot", uris[1])
        assertEquals("http://192.168.1.200:80/LAPI/V1.0/Channels/1/Media/Snapshot", uris[2])
        assertEquals(
            "http://192.168.1.200:80/LAPI/V1.0/Channels/0/Media/Video/Streams/0/Snapshot",
            resolver.resolvePrimarySnapshotUrl(device),
        )
    }
}
