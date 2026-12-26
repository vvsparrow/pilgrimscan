package com.pilgrimscan.feat.cloud.bridge

import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.cloud.model.BridgeCameraInput
import com.pilgrimscan.feat.cloud.model.BridgeSyncRequest
import com.pilgrimscan.feat.cloud.model.BridgeSyncResponse
import com.pilgrimscan.feat.cloud.model.CloudDevice
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.codec.HardProfileConfigurator
import com.pilgrimscan.feat.provision.codec.HardProfileResult
import com.pilgrimscan.feat.provision.coordinator.ProvisionResult
import com.pilgrimscan.feat.provision.coordinator.ProvisioningCoordinator
import com.pilgrimscan.feat.provision.parser.RtmpUrlParser

class CloudProvisioningBridge(
    private val apiClient: PilgrimApiClient,
    private val provisioningCoordinator: ProvisioningCoordinator,
    private val hardProfileConfigurator: HardProfileConfigurator? = null,
) {
    suspend fun syncBatch(
        devices: List<DiscoveredDevice>,
        customNames: Map<String, String> = emptyMap(),
        claimToken: String? = null,
    ): Result<BridgeSyncResponse> {
        val inputs =
            devices.map { device ->
                val customName = customNames[device.macAddress]?.trim()?.takeIf { it.isNotEmpty() }
                val fallbackName = buildDefaultName(device)
                BridgeCameraInput(
                    name = (customName ?: fallbackName).take(100),
                    ip = device.ipAddress,
                    vendor = device.vendor.name,
                    model = device.model.ifBlank { null },
                    serialNumber = device.serialNumber?.takeIf { it.isNotBlank() } ?: device.macAddress,
                    onvifXaddr = device.onvifServiceUrl,
                )
            }
        return apiClient.syncBridge(BridgeSyncRequest(claimToken = claimToken?.trim()?.ifBlank { null }, cameras = inputs))
    }

    suspend fun provisionExistingSlot(
        device: DiscoveredDevice,
        cloudDevice: CloudDevice,
    ): ProvisionResult {
        val target =
            RtmpUrlParser.parse(cloudDevice.streamUrl)
                ?: return ProvisionResult.Failure("Invalid RTMP URL received from cloud: ${cloudDevice.streamUrl}")
        if (hardProfileConfigurator != null) {
            when (val codecRes = hardProfileConfigurator.apply(device)) {
                is HardProfileResult.Applied,
                is HardProfileResult.Skipped -> Unit
                is HardProfileResult.Failed -> return ProvisionResult.Failure(codecRes.errorMessage)
            }
        }
        return provisioningCoordinator.provision(device, target)
    }

    suspend fun executeOneTapHandover(
        device: DiscoveredDevice,
        claimToken: String? = null,
        customName: String? = null,
    ): ProvisionResult {
        val customMap = if (customName.isNullOrBlank()) emptyMap() else mapOf(device.macAddress to customName)
        val syncResponse =
            syncBatch(listOf(device), customMap, claimToken).getOrElse { error ->
                return ProvisionResult.Failure("Cloud sync failed: ${error.message}")
            }
        val cloudDevice =
            syncResponse.devices.firstOrNull()
                ?: return ProvisionResult.Failure("Cloud sync returned empty device list")
        return provisionExistingSlot(device, cloudDevice)
    }

    private fun buildDefaultName(device: DiscoveredDevice): String {
        val tail = device.macAddress.replace(":", "").takeLast(4).uppercase()
        val label = device.model.ifBlank { device.vendor.displayName }
        return if (tail.isNotEmpty()) "$label $tail" else label
    }
}
