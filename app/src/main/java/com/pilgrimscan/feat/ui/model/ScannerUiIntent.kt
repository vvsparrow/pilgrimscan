package com.pilgrimscan.feat.ui.model

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice

sealed interface ScannerUiIntent {
    data object StartScan : ScannerUiIntent

    data object StopScan : ScannerUiIntent

    data class UpdateSearchQuery(
        val query: String,
    ) : ScannerUiIntent

    data class FilterByVendor(
        val vendor: CameraVendor?,
    ) : ScannerUiIntent

    data class SelectDeviceForAiming(
        val device: DiscoveredDevice,
    ) : ScannerUiIntent

    data object DismissAiming : ScannerUiIntent

    data class SelectDeviceForAuth(
        val device: DiscoveredDevice,
    ) : ScannerUiIntent

    data object DismissAuth : ScannerUiIntent

    data class SaveCredentials(
        val mac: String? = null,
        val host: String,
        val username: String,
        val pass: String,
    ) : ScannerUiIntent
}
