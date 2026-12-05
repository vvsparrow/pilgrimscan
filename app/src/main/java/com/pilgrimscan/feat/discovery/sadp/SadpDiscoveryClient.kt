package com.pilgrimscan.feat.discovery.sadp

import com.pilgrimscan.core.network.WifiLockManager
import com.pilgrimscan.feat.discovery.sadp.model.SadpDevice
import com.pilgrimscan.feat.discovery.sadp.parser.SadpProbeMatchesParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.util.UUID
import kotlin.coroutines.coroutineContext

class SadpDiscoveryClient(
    private val wifiLockManager: WifiLockManager,
    private val parser: SadpProbeMatchesParser = SadpProbeMatchesParser(),
) {
    fun discover(timeoutMs: Int = DEFAULT_TIMEOUT_MS): Flow<SadpDevice> =
        flow {
            wifiLockManager.acquire()
            val socket =
                DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 1000
                    bind(null)
                }

            try {
                val probeXml = createProbePayload()
                val probeBytes = probeXml.toByteArray(Charsets.UTF_8)

                val broadcastTarget = InetAddress.getByName(BROADCAST_ADDRESS)
                val multicastTarget = InetAddress.getByName(MULTICAST_ADDRESS)

                socket.send(DatagramPacket(probeBytes, probeBytes.size, broadcastTarget, SADP_PORT))
                socket.send(DatagramPacket(probeBytes, probeBytes.size, multicastTarget, SADP_PORT))

                val buffer = ByteArray(BUFFER_SIZE)
                val receivePacket = DatagramPacket(buffer, buffer.size)
                val startTime = System.currentTimeMillis()
                val discoveredMacs = mutableSetOf<String>()

                while (coroutineContext.isActive && (System.currentTimeMillis() - startTime) < timeoutMs) {
                    try {
                        socket.receive(receivePacket)
                        val rawResponse = String(receivePacket.data, 0, receivePacket.length, Charsets.UTF_8)
                        parser.parse(rawResponse)?.let { device ->
                            if (discoveredMacs.add(device.macAddress)) {
                                emit(device)
                            }
                        }
                    } catch (_: SocketTimeoutException) {
                    }
                }
            } finally {
                runCatching { socket.close() }
                wifiLockManager.release()
            }
        }.flowOn(Dispatchers.IO)

    private fun createProbePayload(): String {
        val uuid = UUID.randomUUID().toString()
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?><Probe><Uuid>$uuid</Uuid><Types>inquiry</Types></Probe>"
    }

    companion object {
        const val SADP_PORT = 37020
        const val BROADCAST_ADDRESS = "255.255.255.255"
        const val MULTICAST_ADDRESS = "239.255.255.250"
        const val DEFAULT_TIMEOUT_MS = 2500
        private const val BUFFER_SIZE = 4096
    }
}
