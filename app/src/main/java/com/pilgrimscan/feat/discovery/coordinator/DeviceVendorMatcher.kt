package com.pilgrimscan.feat.discovery.coordinator

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice

object DeviceVendorMatcher {
    private val TP_LINK_OUIS = setOf(
        "8C:90:2D",
        "F4:F2:6D",
        "00:31:92",
        "54:AF:97",
        "AC:84:C6",
        "70:4F:57",
        "30:DE:4B",
        "60:A4:4C",
        "CC:32:E5",
        "98:25:4A",
        "D8:47:32",
        "B0:4E:26",
    )

    fun isTpLinkMac(macAddress: String?): Boolean {
        if (macAddress.isNullOrBlank()) return false
        val normalized = DiscoveredDevice.normalizeMac(macAddress)
        return TP_LINK_OUIS.any { normalized.startsWith(it) }
    }

    fun resolveVendor(
        macAddress: String?,
        hardware: String?,
        scopes: List<String> = emptyList(),
    ): CameraVendor {
        val text = (hardware.orEmpty() + " " + scopes.joinToString(" ")).lowercase()

        if (text.contains("tapo") || text.contains("tp-link") || text.contains("tplink") || text.contains("c310")) {
            return CameraVendor.TP_LINK
        }

        if (isTpLinkMac(macAddress)) {
            return CameraVendor.TP_LINK
        }

        return when {
            text.contains("hikvision") || text.contains("ds-2cd") -> CameraVendor.HIKVISION
            text.contains("dahua") || text.contains("ipc-") -> CameraVendor.DAHUA
            text.contains("uniview") || text.contains("univ") -> CameraVendor.UNIVIEW
            else -> CameraVendor.ONVIF_GENERIC
        }
    }
}
