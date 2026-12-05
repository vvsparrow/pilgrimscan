package ru.pilgrimcloud.scan.discovery.dahua

import com.pilgrimscan.core.network.WifiLockManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DahuaDiscoverySourceTest {
    private val sampleDahuaJson =
        """
        {
           "method" : "client.notifyDeviceFind",
           "params" : {
              "DeviceType" : "IPC-HFW2431S-S-S2",
              "HttpPort" : 80,
              "IPv4Address" : "192.168.1.108",
              "InitStatus" : 1,
              "SerialNo" : "6G031EFPAG12345",
              "Version" : "2.820.0000000.12.R",
              "mac" : "3c:ef:8c:11:22:33"
           }
        }
        """.trimIndent()

    @Test
    fun testParseDahuaResponseExtractsFields() {
        val source =
            DahuaDiscoverySource(
                wifiLockManager =
                    WifiLockManager {
                        object : com.pilgrimscan.core.network.MulticastLockDelegate {
                            override val isHeld = false

                            override fun acquire() {}

                            override fun release() {}
                        }
                    },
            )
        val device = source.parseDahuaResponse(sampleDahuaJson)
        assertNotNull(device)
        assertEquals("3C:EF:8C:11:22:33", device?.macAddress)
        assertEquals("192.168.1.108", device?.ipAddress)
        assertEquals(80, device?.httpPort)
        assertEquals("IPC-HFW2431S-S-S2", device?.deviceType)
        assertEquals("6G031EFPAG12345", device?.serialNumber)
        assertTrue(device?.isInitialized == true)
    }
}
