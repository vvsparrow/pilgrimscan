package com.pilgrimscan.feat.discovery.coordinator

import com.pilgrimscan.feat.discovery.dahua.DahuaDiscoverySource
import com.pilgrimscan.feat.discovery.fallback.ArpTableReader
import com.pilgrimscan.feat.discovery.fallback.SubnetScannerSource
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.discovery.model.DiscoveryMethod
import com.pilgrimscan.feat.discovery.onvif.OnvifDiscoveryClient
import com.pilgrimscan.feat.discovery.sadp.SadpDiscoveryClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class DiscoveryCoordinator(
    private val onvifClient: OnvifDiscoveryClient,
    private val sadpClient: SadpDiscoveryClient,
    private val dahuaSource: DahuaDiscoverySource,
    private val subnetScanner: SubnetScannerSource,
    private val arpReader: ArpTableReader = ArpTableReader(),
) {
    private val _devices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val devices: StateFlow<List<DiscoveredDevice>> = _devices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val deviceMap = mutableMapOf<String, DiscoveredDevice>()
    private var discoveryJob: Job? = null

    @Synchronized
    fun startDiscovery(
        scope: CoroutineScope,
        targetIps: List<String> = emptyList(),
    ) {
        stopDiscovery()
        _isScanning.value = true
        deviceMap.clear()
        _devices.value = emptyList()

        discoveryJob =
            scope.launch {
                try {
                    withTimeoutOrNull(DISCOVERY_TIMEOUT_MS) {
                        coroutineScope {
                            launch { collectOnvif() }
                            launch { collectSadp() }
                            launch { collectDahua() }
                            if (targetIps.isNotEmpty()) {
                                launch { collectFallback(targetIps) }
                            }
                        }
                    }
                } finally {
                    _isScanning.value = false
                }
            }
    }

    @Synchronized
    fun stopDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        _isScanning.value = false
    }

    private suspend fun collectOnvif() {
        onvifClient.discover().collect { onvif ->
            val mac = onvif.macAddress ?: arpReader.findMacForIp(onvif.ipAddress) ?: onvif.ipAddress
            val device =
                DiscoveredDevice(
                    macAddress = DiscoveredDevice.normalizeMac(mac),
                    ipAddress = onvif.ipAddress,
                    httpPort = onvif.port,
                    vendor = resolveOnvifVendor(onvif.hardware, onvif.scopes),
                    model = onvif.hardware ?: onvif.name ?: "ONVIF Camera",
                    onvifServiceUrl = onvif.serviceUrl,
                    discoveryMethods = setOf(DiscoveryMethod.ONVIF),
                )
            updateDevice(device)
        }
    }

    private suspend fun collectSadp() {
        sadpClient.discover().collect { sadp ->
            val device =
                DiscoveredDevice(
                    macAddress = DiscoveredDevice.normalizeMac(sadp.macAddress),
                    ipAddress = sadp.ipAddress,
                    httpPort = sadp.httpPort,
                    vendor = CameraVendor.HIKVISION,
                    model = sadp.deviceModel,
                    serialNumber = sadp.serialNumber,
                    firmwareVersion = sadp.softwareVersion,
                    isActivated = sadp.isActivated,
                    discoveryMethods = setOf(DiscoveryMethod.SADP),
                )
            updateDevice(device)
        }
    }

    private suspend fun collectDahua() {
        dahuaSource.discover().collect { dhip ->
            val device =
                DiscoveredDevice(
                    macAddress = DiscoveredDevice.normalizeMac(dhip.macAddress),
                    ipAddress = dhip.ipAddress,
                    httpPort = dhip.httpPort,
                    vendor = CameraVendor.DAHUA,
                    model = dhip.deviceType,
                    serialNumber = dhip.serialNumber,
                    firmwareVersion = dhip.softwareVersion,
                    isActivated = dhip.isInitialized,
                    discoveryMethods = setOf(DiscoveryMethod.DHIP),
                )
            updateDevice(device)
        }
    }

    private suspend fun collectFallback(ips: List<String>) {
        subnetScanner.scanIps(ips).collect { fallback ->
            val mac = fallback.macAddress ?: fallback.ipAddress
            val httpPort =
                when {
                    fallback.openPorts.contains(2020) -> 2020
                    fallback.openPorts.contains(80) -> 80
                    fallback.openPorts.contains(8080) -> 8080
                    else -> fallback.openPorts.firstOrNull() ?: 80
                }
            val device =
                DiscoveredDevice(
                    macAddress = DiscoveredDevice.normalizeMac(mac),
                    ipAddress = fallback.ipAddress,
                    httpPort = httpPort,
                    rtspPort = 554,
                    vendor = CameraVendor.OEM_FALLBACK,
                    model = "OEM Device",
                    openPorts = fallback.openPorts.toSet(),
                    discoveryMethods = setOf(DiscoveryMethod.FALLBACK_SCAN),
                )
            updateDevice(device)
        }
    }

    @Synchronized
    private fun updateDevice(device: DiscoveredDevice) {
        val key = device.macAddress
        val existing = deviceMap[key]
        val merged = existing?.mergeWith(device) ?: device
        deviceMap[key] = merged
        _devices.value = deviceMap.values.toList()
    }

    private fun resolveOnvifVendor(
        hardware: String?,
        scopes: List<String>,
    ): CameraVendor {
        val text = (hardware.orEmpty() + " " + scopes.joinToString(" ")).lowercase()
        return when {
            text.contains("hikvision") || text.contains("ds-2cd") -> CameraVendor.HIKVISION
            text.contains("dahua") || text.contains("ipc-") -> CameraVendor.DAHUA
            text.contains("uniview") || text.contains("univ") -> CameraVendor.UNIVIEW
            else -> CameraVendor.ONVIF_GENERIC
        }
    }

    companion object {
        private const val DISCOVERY_TIMEOUT_MS = 6000L
    }
}
