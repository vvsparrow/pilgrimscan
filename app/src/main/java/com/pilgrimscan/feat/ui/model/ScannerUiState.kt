package com.pilgrimscan.feat.ui.model

import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.auth.model.SiteMasterProfile
import com.pilgrimscan.feat.cloud.batch.BatchCameraProgress
import com.pilgrimscan.feat.cloud.batch.VisualSlotMappingState
import com.pilgrimscan.feat.cloud.model.CloudDevice
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice

enum class CloudAuthUiStep {
    IDLE,
    LOGIN,
    MFA,
}

enum class BatchOnboardingTab {
    AUTO_SYNC,
    VISUAL_MAP,
}

data class ScannerUiState(
    val isScanning: Boolean = false,
    val devices: List<DiscoveredDevice> = emptyList(),
    val searchQuery: String = "",
    val selectedVendorFilter: CameraVendor? = null,
    val selectedDeviceForAiming: DiscoveredDevice? = null,
    val selectedDeviceForAuth: DiscoveredDevice? = null,
    val selectedDeviceForProvision: DiscoveredDevice? = null,
    val isProvisioning: Boolean = false,
    val isSiteMasterDialogVisible: Boolean = false,
    val siteMasterProfile: SiteMasterProfile = SiteMasterProfile(),
    val interfaceName: String? = null,
    val localSubnetCidr: String? = null,
    val credentialsRevision: Long = 0L,
    val authStatuses: Map<String, CameraAuthStatus> = emptyMap(),
    val snapshotUrls: Map<String, String?> = emptyMap(),
    val isCloudAuthenticated: Boolean = false,
    val lastCloudEmail: String = "",
    val cloudAuthStep: CloudAuthUiStep = CloudAuthUiStep.IDLE,
    val cloudMfaTicket: String? = null,
    val cloudMfaChannel: String? = null,
    val cloudAuthError: String? = null,
    val isCloudAuthLoading: Boolean = false,
    val claimToken: String? = null,
    val isBatchWizardVisible: Boolean = false,
    val batchTab: BatchOnboardingTab = BatchOnboardingTab.AUTO_SYNC,
    val batchCustomNames: Map<String, String> = emptyMap(),
    val batchProgress: Map<String, BatchCameraProgress> = emptyMap(),
    val isBatchRunning: Boolean = false,
    val pendingCloudSlots: List<CloudDevice> = emptyList(),
    val isLoadingPendingSlots: Boolean = false,
    val cloudSlotsError: String? = null,
    val slotMappingState: VisualSlotMappingState = VisualSlotMappingState(),
) {
    val filteredDevices: List<DiscoveredDevice>
        get() =
            devices.filter { device ->
                val matchesVendor = selectedVendorFilter == null || device.vendor == selectedVendorFilter
                val matchesQuery =
                    if (searchQuery.isBlank()) {
                        true
                    } else {
                        val q = searchQuery.trim().lowercase()
                        device.ipAddress.contains(q) ||
                            device.macAddress.lowercase().contains(q) ||
                            device.model.lowercase().contains(q) ||
                            (device.serialNumber?.lowercase()?.contains(q) == true)
                    }
                matchesVendor && matchesQuery
            }
}
