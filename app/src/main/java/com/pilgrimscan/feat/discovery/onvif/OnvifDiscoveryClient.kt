package com.pilgrimscan.feat.discovery.onvif

import com.pilgrimscan.core.network.NetworkInterfaceResolver
import com.pilgrimscan.core.network.WifiLockManager
import com.pilgrimscan.feat.discovery.onvif.model.OnvifDevice
import com.pilgrimscan.feat.discovery.onvif.parser.OnvifProbeMatchesParser
import com.pilgrimscan.feat.discovery.onvif.probe.OnvifProbeMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.net.DatagramPacket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import kotlin.coroutines.coroutineContext

class OnvifDiscoveryClient(
    private val wifiLockManager: WifiLockManager,
    private val networkResolver: NetworkInterfaceResolver,
    private val parser: OnvifProbeMatchesParser = OnvifProbeMatchesParser(),
) {
    fun discover(timeoutMs: Int = DEFAULT_TIMEOUT_MS): Flow<OnvifDevice> =
        flow {
            wifiLockManager.acquire()
            val socket =
                MulticastSocket(null).apply {
                    reuseAddress = true
                    soTimeout = 1000
                }

            try {
                val subnet = networkResolver.resolveActiveSubnet()
                val netIf = subnet?.let { NetworkInterface.getByName(it.interfaceName) }

                socket.bind(InetSocketAddress(0))
                val group = InetAddress.getByName(MULTICAST_ADDRESS)
                if (netIf != null) {
                    socket.joinGroup(InetSocketAddress(group, MULTICAST_PORT), netIf)
                }

                val probeXml = OnvifProbeMessage.create()
                val probeBytes = probeXml.toByteArray(Charsets.UTF_8)
                val sendPacket = DatagramPacket(probeBytes, probeBytes.size, group, MULTICAST_PORT)
                socket.send(sendPacket)

                val buffer = ByteArray(BUFFER_SIZE)
                val receivePacket = DatagramPacket(buffer, buffer.size)
                val startTime = System.currentTimeMillis()
                val emittedEndpoints = mutableSetOf<String>()

                while (coroutineContext.isActive && (System.currentTimeMillis() - startTime) < timeoutMs) {
                    try {
                        socket.receive(receivePacket)
                        val responseXml = String(receivePacket.data, 0, receivePacket.length, Charsets.UTF_8)
                        val discovered = parser.parse(responseXml)
                        for (device in discovered) {
                            if (emittedEndpoints.add(device.endpointReference)) {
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

    companion object {
        const val MULTICAST_ADDRESS = "239.255.255.250"
        const val MULTICAST_PORT = 3702
        const val DEFAULT_TIMEOUT_MS = 3000
        private const val BUFFER_SIZE = 8192
    }
}
