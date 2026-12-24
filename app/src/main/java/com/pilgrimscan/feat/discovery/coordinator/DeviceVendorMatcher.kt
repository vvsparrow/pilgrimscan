package com.pilgrimscan.feat.discovery.coordinator

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice

object DeviceVendorMatcher {
    private val TP_LINK_OUIS =
        setOf(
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

    private val UNIVIEW_OUIS =
        setOf(
            "C4:79:05",
            "48:EA:63",
            "6C:F1:7E",
        )

    private val DAHUA_MODEL_REGEX = Regex("(^|[^a-z])ipc-")

    fun isTpLinkMac(macAddress: String?): Boolean {
        if (macAddress.isNullOrBlank()) return false
        val normalized = DiscoveredDevice.normalizeMac(macAddress)
        return TP_LINK_OUIS.any { normalized.startsWith(it) }
    }

    fun isUniviewMac(macAddress: String?): Boolean {
        if (macAddress.isNullOrBlank()) return false
        val normalized = DiscoveredDevice.normalizeMac(macAddress)
        return UNIVIEW_OUIS.any { normalized.startsWith(it) }
    }

    fun resolveVendor(
        macAddress: String?,
        hardware: String?,
        scopes: List<String> = emptyList(),
    ): CameraVendor {
        val text = (hardware.orEmpty() + " " + scopes.joinToString(" ")).lowercase()

        if (text.contains("tapo") || text.contains("tp-link") || text.contains("tplink") || text.contains("tp_link") || text.contains("c310")) {
            return CameraVendor.TP_LINK
        }

        if (isTpLinkMac(macAddress)) {
            return CameraVendor.TP_LINK
        }

        return when {
            text.contains("hikvision") -> CameraVendor.HIKVISION
            text.contains("uniview") || text.contains("univ") -> CameraVendor.UNIVIEW
            text.contains("dahua") || text.contains("imou") -> CameraVendor.DAHUA
            isUniviewMac(macAddress) -> CameraVendor.UNIVIEW
            text.contains("ds-2cd") -> CameraVendor.HIKVISION
            DAHUA_MODEL_REGEX.containsMatchIn(text) -> CameraVendor.DAHUA
            else -> CameraVendor.ONVIF_GENERIC
        }
    }
}
