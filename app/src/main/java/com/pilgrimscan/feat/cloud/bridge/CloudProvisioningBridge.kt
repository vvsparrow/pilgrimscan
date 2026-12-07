package com.pilgrimscan.feat.cloud.bridge

import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.cloud.model.CameraBindRequest
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.coordinator.ProvisionResult
import com.pilgrimscan.feat.provision.coordinator.ProvisioningCoordinator
import com.pilgrimscan.feat.provision.parser.RtmpUrlParser

class CloudProvisioningBridge(
    private val apiClient: PilgrimApiClient,
    private val provisioningCoordinator: ProvisioningCoordinator,
) {
    suspend fun executeOneTapHandover(
        device: DiscoveredDevice,
        slotId: String,
    ): ProvisionResult {
        val bindRequest =
            CameraBindRequest(
                slotId = slotId,
                macAddress = device.macAddress,
                vendor = device.vendor.name,
                model = device.model,
            )

        val bindResult = apiClient.bindCamera(bindRequest)
        val bindResponse =
            bindResult.getOrElse { error ->
                return ProvisionResult.Failure("Cloud registration failed: ${error.message}")
            }

        val target =
            RtmpUrlParser.parse(bindResponse.rtmpStreamUrl)
                ?: return ProvisionResult.Failure("Invalid RTMP URL received from cloud: ${bindResponse.rtmpStreamUrl}")

        return provisioningCoordinator.provision(device, target)
    }
}
