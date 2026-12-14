package com.pilgrimscan.feat.discovery.fallback

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.InetSocketAddress
import java.net.Socket

data class FallbackDevice(
    val ipAddress: String,
    val openPorts: List<Int>,
    val macAddress: String?,
)

class SubnetScannerSource(
    private val arpReader: ArpTableReader = ArpTableReader(),
    concurrencyLimit: Int = 32,
    private val socketTimeoutMs: Int = 250,
) {
    private val semaphore = Semaphore(concurrencyLimit)

    fun scanIps(
        ips: List<String>,
        ports: List<Int> = CAMERA_PORTS,
    ): Flow<FallbackDevice> =
        flow {
            coroutineScope {
                val tasks =
                    ips.map { ip ->
                        async(Dispatchers.IO) {
                            probeHost(ip, ports)
                        }
                    }
                tasks.forEach { deferred ->
                    val result = deferred.await()
                    if (result != null) {
                        emit(result)
                    }
                }
            }
        }.flowOn(Dispatchers.IO)

    suspend fun probeHost(
        ip: String,
        ports: List<Int>,
    ): FallbackDevice? {
        val openPorts = mutableListOf<Int>()
        for (port in ports) {
            val isOpen =
                semaphore.withPermit {
                    isPortOpen(ip, port)
                }
            if (isOpen) {
                openPorts.add(port)
            }
        }
        if (openPorts.isEmpty()) return null

        val hasVideoOrCameraService =
            openPorts.any {
                it == 554 || it == 2020 || it == 8000 || it == 8899 || it == 34567 || it == 37777
            }
        if (!hasVideoOrCameraService) return null

        val mac = arpReader.findMacForIp(ip)
        return FallbackDevice(
            ipAddress = ip,
            openPorts = openPorts,
            macAddress = mac,
        )
    }

    private fun isPortOpen(
        ip: String,
        port: Int,
    ): Boolean =
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), socketTimeoutMs)
                true
            }
        }.getOrDefault(false)

    companion object {
        val CAMERA_PORTS = listOf(80, 554, 2020, 8000, 8080, 8899, 34567, 37777)
    }
}
