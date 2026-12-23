package com.pilgrimscan.feat.cloud.batch

import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.auth.verifier.AuthVerificationOutcome
import com.pilgrimscan.feat.auth.verifier.CredentialVerifier
import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.cloud.model.CloudDevice
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.codec.HardProfileConfigurator
import com.pilgrimscan.feat.provision.codec.HardProfileResult
import com.pilgrimscan.feat.provision.coordinator.ProvisionResult
import com.pilgrimscan.feat.provision.coordinator.ProvisioningCoordinator
import com.pilgrimscan.feat.provision.coordinator.ReadbackResult
import com.pilgrimscan.feat.provision.coordinator.RtmpReadbackVerifier
import com.pilgrimscan.feat.provision.parser.RtmpUrlParser

class BatchDeviceRunner(
    private val apiClient: PilgrimApiClient,
    private val credentialVault: CredentialVault,
    private val credentialVerifier: CredentialVerifier,
    private val hardProfileConfigurator: HardProfileConfigurator,
    private val provisioningCoordinator: ProvisioningCoordinator,
    private val readbackVerifier: RtmpReadbackVerifier,
    private val heartbeatAttempts: Int = 5,
    private val heartbeatDelayMs: Long = 1500L,
) {
    suspend fun execute(
        device: DiscoveredDevice,
        cloudDevice: CloudDevice,
        onStep: suspend (BatchCameraStep, String?) -> Unit,
    ) {
        onStep(BatchCameraStep.AUTH_CHECK, null)
        val creds = credentialVault.getCredentials(device.macAddress, device.ipAddress)
        when (credentialVerifier.verify(device, creds)) {
            AuthVerificationOutcome.VERIFIED -> Unit
            AuthVerificationOutcome.REJECTED -> {
                onStep(BatchCameraStep.FAILED_AUTH, "Invalid camera credentials")
                return
            }
            AuthVerificationOutcome.UNREACHABLE -> {
                onStep(BatchCameraStep.FAILED_NETWORK, "Camera unreachable")
                return
            }
        }

        onStep(BatchCameraStep.APPLYING_HARD_PROFILE, null)
        when (val codecRes = hardProfileConfigurator.apply(device)) {
            is HardProfileResult.Applied,
            is HardProfileResult.Skipped -> Unit
            is HardProfileResult.Failed -> {
                onStep(BatchCameraStep.FAILED_CODEC_PROFILE, codecRes.errorMessage)
                return
            }
        }

        val target = RtmpUrlParser.parse(cloudDevice.streamUrl)
        if (target == null) {
            onStep(BatchCameraStep.FAILED_CLOUD_SYNC, "Invalid stream URL from cloud")
            return
        }

        onStep(BatchCameraStep.PUSHING_RTMP, null)
        when (val pushRes = provisioningCoordinator.provision(device, target, triggerHaptic = false)) {
            is ProvisionResult.Success -> Unit
            is ProvisionResult.Failure -> {
                onStep(BatchCameraStep.FAILED_NETWORK, pushRes.errorMessage)
                return
            }
        }

        onStep(BatchCameraStep.READBACK_VERIFY, null)
        when (val readback = readbackVerifier.verify(device, target)) {
            is ReadbackResult.Verified,
            is ReadbackResult.Unsupported -> Unit
            is ReadbackResult.Mismatch -> {
                onStep(BatchCameraStep.FAILED_NETWORK, readback.reason)
                return
            }
        }

        onStep(BatchCameraStep.CLOUD_HEARTBEAT, null)
        val heartbeat = apiClient.pollDeviceOnline(cloudDevice.id, heartbeatAttempts, heartbeatDelayMs)
        heartbeat.fold(
            onSuccess = { online ->
                if (online) {
                    onStep(BatchCameraStep.ONLINE_IN_CLOUD, null)
                } else {
                    onStep(BatchCameraStep.FAILED_STREAM_TIMEOUT, "Stream not yet active in cloud")
                }
            },
            onFailure = { err ->
                onStep(BatchCameraStep.FAILED_STREAM_TIMEOUT, err.message ?: "Heartbeat failed")
            },
        )
    }
}
