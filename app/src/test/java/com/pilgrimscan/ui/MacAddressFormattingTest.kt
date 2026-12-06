package com.pilgrimscan.ui

import com.pilgrimscan.ui.components.formatMacAddress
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
    fun testMacAddressFormattingHighlightsLastFourChars() {
        val mac = "AA:BB:CC:DD:EE:FF"
        val formatted = formatMacAddress(mac)
        assertTrue(formatted.spanStyles.isNotEmpty())
        assertEquals(mac, formatted.text)
    }
}
