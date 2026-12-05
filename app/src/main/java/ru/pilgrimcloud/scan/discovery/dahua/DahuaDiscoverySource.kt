package ru.pilgrimcloud.scan.discovery.dahua

import com.pilgrimscan.core.network.WifiLockManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import kotlin.coroutines.coroutineContext

data class DahuaDevice(
    val macAddress: String,
    val ipAddress: String,
    val httpPort: Int,
    val deviceType: String,
    val serialNumber: String,
    val softwareVersion: String,
    val isInitialized: Boolean,
)

class DahuaDiscoverySource(
    private val wifiLockManager: WifiLockManager,
) {
    fun discover(timeoutMs: Int = DEFAULT_TIMEOUT_MS): Flow<DahuaDevice> =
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
                val probeBytes = PROBE_PAYLOAD.toByteArray(Charsets.UTF_8)
                val bcastTarget = InetAddress.getByName(BROADCAST_ADDRESS)
                val mcastTarget = InetAddress.getByName(MULTICAST_ADDRESS)

                socket.send(DatagramPacket(probeBytes, probeBytes.size, bcastTarget, DHIP_PORT))
                socket.send(DatagramPacket(probeBytes, probeBytes.size, mcastTarget, DHIP_PORT))

                val buffer = ByteArray(BUFFER_SIZE)
                val packet = DatagramPacket(buffer, buffer.size)
                val startTime = System.currentTimeMillis()
                val seenMacs = mutableSetOf<String>()

                while (coroutineContext.isActive && (System.currentTimeMillis() - startTime) < timeoutMs) {
                    try {
                        socket.receive(packet)
                        val raw = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        parseDahuaResponse(raw)?.let { device ->
                            if (seenMacs.add(device.macAddress)) {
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

    fun parseDahuaResponse(raw: String): DahuaDevice? {
        val jsonStart = raw.indexOf('{')
        val jsonEnd = raw.lastIndexOf('}')
        if (jsonStart == -1 || jsonEnd == -1 || jsonEnd <= jsonStart) return null

        val json = raw.substring(jsonStart, jsonEnd + 1)
        val mac = extractField(json, "mac") ?: extractField(json, "MAC") ?: return null
        val ip =
            extractField(json, "IPv4Address")
                ?: extractField(json, "ip")
                ?: return null

        val port =
            extractField(json, "HttpPort")?.toIntOrNull()
                ?: extractField(json, "port")?.toIntOrNull()
                ?: 80

        val deviceType =
            extractField(json, "DeviceType")
                ?: extractField(json, "deviceType")
                ?: "Dahua-IPC"

        val serialNo =
            extractField(json, "SerialNo")
                ?: extractField(json, "serialNo")
                ?: ""

        val version =
            extractField(json, "Version")
                ?: extractField(json, "version")
                ?: ""

        val initStatus =
            extractField(json, "InitStatus")?.toIntOrNull()
                ?: extractField(json, "Init")?.toIntOrNull()
        val isInit = initStatus == null || initStatus > 0

        return DahuaDevice(
            macAddress = mac.replace("-", ":").uppercase(),
            ipAddress = ip,
            httpPort = port,
            deviceType = deviceType,
            serialNumber = serialNo,
            softwareVersion = version,
            isInitialized = isInit,
        )
    }

    private fun extractField(
        json: String,
        key: String,
    ): String? {
        val pattern = "\"$key\"\\s*:\\s*\"?([^,\"}]+)\"?".toRegex()
        return pattern
            .find(json)
            ?.groupValues
            ?.get(1)
            ?.trim()
    }

    companion object {
        const val DHIP_PORT = 37810
        const val BROADCAST_ADDRESS = "255.255.255.255"
        const val MULTICAST_ADDRESS = "239.255.255.251"
        const val DEFAULT_TIMEOUT_MS = 2500
        private const val BUFFER_SIZE = 4096
        const val PROBE_PAYLOAD = "{\"method\":\"DHDiscover.search\",\"params\":{\"mac\":\"\",\"uni\":1}}\n"
    }
}
