package com.pilgrimscan.feat.discovery.model

data class DiscoveredDevice(
    val macAddress: String,
    val ipAddress: String,
    val httpPort: Int = 80,
    val rtspPort: Int = 554,
    val vendor: CameraVendor = CameraVendor.UNKNOWN,
    val model: String = "",
    val serialNumber: String? = null,
    val firmwareVersion: String? = null,
    val isActivated: Boolean = true,
    val onvifServiceUrl: String? = null,
    val discoveryMethods: Set<DiscoveryMethod> = emptySet(),
    val openPorts: Set<Int> = emptySet()
) {
    fun mergeWith(other: DiscoveredDevice): DiscoveredDevice {
        val resolvedVendor = when {
            vendor != CameraVendor.UNKNOWN && vendor != CameraVendor.OEM_FALLBACK && vendor != CameraVendor.ONVIF_GENERIC -> vendor
            other.vendor != CameraVendor.UNKNOWN && other.vendor != CameraVendor.OEM_FALLBACK && other.vendor != CameraVendor.ONVIF_GENERIC -> other.vendor
            vendor != CameraVendor.UNKNOWN -> vendor
            else -> other.vendor
        }

        return DiscoveredDevice(
            macAddress = if (macAddress.isNotBlank()) macAddress else other.macAddress,
            ipAddress = other.ipAddress.ifBlank { ipAddress },
            httpPort = if (httpPort != 80) httpPort else other.httpPort,
            rtspPort = if (rtspPort != 554) rtspPort else other.rtspPort,
            vendor = resolvedVendor,
            model = model.ifBlank { other.model },
            serialNumber = serialNumber ?: other.serialNumber,
            firmwareVersion = firmwareVersion ?: other.firmwareVersion,
            isActivated = isActivated && other.isActivated,
            onvifServiceUrl = onvifServiceUrl ?: other.onvifServiceUrl,
            discoveryMethods = discoveryMethods + other.discoveryMethods,
            openPorts = openPorts + other.openPorts
        )
    }

    companion object {
        fun normalizeMac(mac: String): String {
            return mac.trim().replace("-", ":").uppercase()
        }
    }
}
