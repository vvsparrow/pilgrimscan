package com.pilgrimscan.feat.ui.model

import com.pilgrimscan.feat.cloud.model.CloudDevice
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.model.RtmpTarget

sealed interface ScannerUiIntent {
    data object StartScan : ScannerUiIntent
    data object StopScan : ScannerUiIntent
    data class UpdateSearchQuery(val query: String) : ScannerUiIntent
    data class FilterByVendor(val vendor: CameraVendor?) : ScannerUiIntent
    data class SelectDeviceForAiming(val device: DiscoveredDevice) : ScannerUiIntent
    data object DismissAiming : ScannerUiIntent
    data class SelectDeviceForAuth(val device: DiscoveredDevice) : ScannerUiIntent
    data object DismissAuth : ScannerUiIntent
    data class SelectDeviceForProvision(val device: DiscoveredDevice) : ScannerUiIntent
    data object DismissProvision : ScannerUiIntent
    data class InjectRtmp(val device: DiscoveredDevice, val target: RtmpTarget) : ScannerUiIntent
    data class OneTapCloudProvision(val device: DiscoveredDevice, val customName: String? = null) : ScannerUiIntent
    data object OpenSiteMasterDialog : ScannerUiIntent
    data object DismissSiteMasterDialog : ScannerUiIntent
    data class SaveSiteMasterProfile(val username: String, val pass: String, val isEnabled: Boolean) : ScannerUiIntent
    data class SaveCredentials(
        val mac: String? = null,
        val host: String,
        val username: String,
        val pass: String,
        val applyToSiteMaster: Boolean = false,
    ) : ScannerUiIntent
    data object OpenBatchWizard : ScannerUiIntent
    data object DismissBatchWizard : ScannerUiIntent
    data class SelectBatchTab(val tab: BatchOnboardingTab) : ScannerUiIntent
    data class UpdateClaimToken(val token: String?) : ScannerUiIntent
    data class UpdateBatchDeviceName(val mac: String, val name: String) : ScannerUiIntent
    data object StartAutoSyncBatch : ScannerUiIntent
    data object LoadPendingCloudSlots : ScannerUiIntent
    data class AssignCloudSlot(val mac: String, val slot: CloudDevice) : ScannerUiIntent
    data class UnassignCloudSlot(val mac: String) : ScannerUiIntent
    data object AutoMatchCloudSlots : ScannerUiIntent
    data object StartMappedBatch : ScannerUiIntent
    data object RetryFailedBatch : ScannerUiIntent
    data object OpenCloudAuth : ScannerUiIntent
    data object DismissCloudAuth : ScannerUiIntent
    data class SubmitCloudLogin(val email: String, val password: String) : ScannerUiIntent
    data class SubmitCloudMfa(val code: String) : ScannerUiIntent
    data object PollCloudMfa : ScannerUiIntent
    data object LogoutCloud : ScannerUiIntent
}
