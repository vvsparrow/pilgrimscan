package com.pilgrimscan.ui

import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.ui.components.PlayerErrorKind
import com.pilgrimscan.ui.components.authDotColor
import com.pilgrimscan.ui.components.chunkDevicesForWall
import com.pilgrimscan.ui.components.formatDeviceHudTitle
import com.pilgrimscan.ui.components.formatMacTail
import com.pilgrimscan.ui.components.resolvePlayerErrorKind
import com.pilgrimscan.ui.components.resolvePlayerPageIndex
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimDotLive
import com.pilgrimscan.ui.theme.PilgrimDotOffline
import com.pilgrimscan.ui.theme.PilgrimStatusAlert
import com.pilgrimscan.ui.theme.PilgrimStatusWarning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraWallLayoutTest {
    @Test
    fun givenDeviceList_whenChunkDevicesForWall_thenGroupsByFourPerPage() {
        assertTrue(chunkDevicesForWall(emptyList()).isEmpty())

        val devices =
            (1..9).map { idx ->
                DiscoveredDevice(macAddress = "AA:BB:CC:DD:EE:0$idx", ipAddress = "10.0.0.$idx")
            }
        val pages = chunkDevicesForWall(devices, 4)

        assertEquals(3, pages.size)
        assertEquals(4, pages[0].size)
        assertEquals(4, pages[1].size)
        assertEquals(1, pages[2].size)
        assertEquals("10.0.0.9", pages[2].first().ipAddress)
    }

    @Test
    fun givenDevices_whenResolvePlayerPageIndex_thenMatchesMacIgnoreCase() {
        val d1 = DiscoveredDevice("8C:90:2D:F6:4C:B9", "10.0.0.182")
        val d2 = DiscoveredDevice("AA:BB:CC:11:22:33", "10.0.0.183")
        val d3 = DiscoveredDevice("11:22:33:44:55:66", "10.0.0.184")
        val targetLower = d2.copy(macAddress = "aa:bb:cc:11:22:33")
        val unknown = DiscoveredDevice("FF:FF:FF:FF:FF:FF", "10.0.0.199")

        assertEquals(1, resolvePlayerPageIndex(listOf(d1, d2, d3), targetLower))
        assertEquals(0, resolvePlayerPageIndex(listOf(d1, d2, d3), unknown))
    }

    @Test
    fun givenMacAndDevice_whenFormatHelpers_thenReturnCompactValues() {
        assertEquals("4C:B9", formatMacTail("8C:90:2D:F6:4C:B9"))
        assertEquals("AB", formatMacTail("AB"))

        val withModel = DiscoveredDevice("AA:01", "10.0.0.1", vendor = CameraVendor.TP_LINK, model = "Tapo C310")
        val withoutModel = DiscoveredDevice("AA:02", "10.0.0.2", vendor = CameraVendor.HIKVISION, model = "")
        assertEquals("Tapo C310", formatDeviceHudTitle(withModel))
        assertEquals("Hikvision / HiWatch", formatDeviceHudTitle(withoutModel))
    }

    @Test
    fun givenAuthStatus_whenAuthDotColor_thenMapsAllFiveStates() {
        assertEquals(PilgrimDotLive, authDotColor(CameraAuthStatus.AUTHORIZED))
        assertEquals(PilgrimStatusWarning, authDotColor(CameraAuthStatus.FACTORY_DEFAULT))
        assertEquals(PilgrimStatusAlert, authDotColor(CameraAuthStatus.UNAUTHORIZED))
        assertEquals(CyberCyan, authDotColor(CameraAuthStatus.CHECKING))
        assertEquals(PilgrimDotOffline, authDotColor(CameraAuthStatus.SAVED_UNVERIFIED))
    }

    @Test
    fun givenLastError_whenResolvePlayerErrorKind_thenMapsReadableCategory() {
        assertEquals(
            PlayerErrorKind.AUTH,
            resolvePlayerErrorKind("ERROR_CODE_IO_UNSPECIFIED [RtspPlaybackException]: 401 Unauthorized"),
        )
        assertEquals(
            PlayerErrorKind.TIMEOUT,
            resolvePlayerErrorKind("ERROR_CODE_TIMEOUT [SocketTimeoutException]: Connection timed out"),
        )
        assertEquals(
            PlayerErrorKind.UNAVAILABLE,
            resolvePlayerErrorKind("ERROR_CODE_IO_NETWORK_CONNECTION_FAILED: No route to host"),
        )
    }
}
