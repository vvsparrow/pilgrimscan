package com.pilgrimscan.feat.discovery.fallback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.StringReader

class ArpTableReaderTest {
    private val sampleArpOutput =
        """
        IP address       HW type     Flags       HW address            Mask     Device
        192.168.1.1      0x1         0x2         00:11:22:33:44:55     *        wlan0
        192.168.1.100    0x1         0x0         00:00:00:00:00:00     *        wlan0
        192.168.1.150    0x1         0x2         aa-bb-cc-dd-ee-ff     *        wlan0
        192.168.1.200    0x1         0x2         11:22:33:44:55:66     *        eth0
        """.trimIndent()

    @Test
    fun testParseArpFiltersIncompleteEntries() {
        val reader = ArpTableReader()
        val table = reader.parseArp(StringReader(sampleArpOutput))

        assertEquals(3, table.size)
        assertEquals("00:11:22:33:44:55", table["192.168.1.1"])
        assertEquals("AA:BB:CC:DD:EE:FF", table["192.168.1.150"])
        assertEquals("11:22:33:44:55:66", table["192.168.1.200"])
        assertNull(table["192.168.1.100"])
    }

    @Test
    fun testEmptyArpInput() {
        val reader = ArpTableReader()
        val table = reader.parseArp(StringReader(""))
        assertEquals(0, table.size)
    }
}
