package com.pilgrimscan.feat.discovery.model

enum class CameraVendor(
    val displayName: String,
) {
    HIKVISION("Hikvision / HiWatch"),
    DAHUA("Dahua / Imou"),
    UNIVIEW("Uniview"),
    TP_LINK("TP-Link / Tapo"),
    ONVIF_GENERIC("ONVIF Generic"),
    OEM_FALLBACK("OEM IP Camera"),
    UNKNOWN("Unknown"),
}

enum class DiscoveryMethod {
    ONVIF,
    SADP,
    DHIP,
    FALLBACK_SCAN,
}
