package com.pilgrimscan.ui

import com.pilgrimscan.ui.components.formatMacAddress
import com.pilgrimscan.ui.theme.CyberCyan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MacAddressFormattingTest {
    @Test
    fun testMacAddressFormattingPreservesLength() {
        val mac = "AA:BB:CC:DD:11:22"
        val formatted = formatMacAddress(mac)
        assertEquals(mac, formatted.text)
    }

    @Test
    fun testMacAddressFormattingHighlightsLastTwoCompleteOctets() {
        val mac = "AA:BB:CC:DD:EE:FF"
        val formatted = formatMacAddress(mac)
        assertEquals(mac, formatted.text)
        val highlighted = formatted.spanStyles.firstOrNull { it.item.color == CyberCyan }
        assertTrue(highlighted != null)
        assertEquals(mac.length - 5, highlighted?.start)
        assertEquals(mac.length, highlighted?.end)
    }
}
