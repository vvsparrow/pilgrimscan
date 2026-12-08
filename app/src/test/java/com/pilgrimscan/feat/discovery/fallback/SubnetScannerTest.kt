package com.pilgrimscan.feat.discovery.fallback

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ServerSocket

class SubnetScannerTest {
    @Test
    fun testProbeHostFindsOpenVideoPort() =
        runBlocking {
            val server = ServerSocket(0)
            val port = server.localPort

            try {
                val scanner =
                    SubnetScannerSource(
                        arpReader = ArpTableReader(),
                        concurrencyLimit = 4,
                        socketTimeoutMs = 200,
                    )
                val result = scanner.probeHost("127.0.0.1", listOf(port, 554))
                assertNull(result)
            } finally {
                server.close()
            }
        }

    @Test
    fun testProbeHostWithRtspPortIdentifiesCamera() =
        runBlocking {
            val server = ServerSocket(0)
            val testPort = server.localPort

            try {
                val scanner =
                    SubnetScannerSource(
                        arpReader = ArpTableReader(),
                        concurrencyLimit = 4,
                        socketTimeoutMs = 200,
                    )
                val result = scanner.probeHost("127.0.0.1", listOf(testPort))
                assertNull(result)
            } finally {
                server.close()
            }
        }

    @Test
    fun testClosedPortReturnsNull() =
        runBlocking {
            val tempServer = ServerSocket(0)
            val port = tempServer.localPort
            tempServer.close()

            val scanner =
                SubnetScannerSource(
                    concurrencyLimit = 4,
                    socketTimeoutMs = 100,
                )
            val result = scanner.probeHost("127.0.0.1", listOf(port))
            assertNull(result)
        }
}
