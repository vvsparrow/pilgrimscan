package com.pilgrimscan.feat.ui.viewmodel

import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.auth.verifier.AuthVerificationStore
import com.pilgrimscan.feat.auth.verifier.CredentialVerifier
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.media.snapshot.SnapshotEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class DeviceInspectionCoordinator(
    private val vault: CredentialVault,
    private val verificationStore: AuthVerificationStore,
    private val authEvaluator: AuthStatusEvaluator,
    private val credentialVerifier: CredentialVerifier?,
    private val snapshotEngine: SnapshotEngine?,
) {
    private val jobs = ConcurrentHashMap<String, Job>()
    private val inspectedSignatures = ConcurrentHashMap<String, String>()

    fun inspectDevices(
        scope: CoroutineScope,
        devices: List<DiscoveredDevice>,
        forceReverify: Boolean,
        onStatusUpdated: (String, CameraAuthStatus) -> Unit,
        onSnapshotUpdated: (String, String?) -> Unit,
    ) {
        for (device in devices) {
            inspectSingleDevice(scope, device, forceReverify, onStatusUpdated, onSnapshotUpdated)
        }
    }

    fun inspectMatching(
        scope: CoroutineScope,
        devices: List<DiscoveredDevice>,
        mac: String?,
        host: String,
        applyToAll: Boolean,
        onStatusUpdated: (String, CameraAuthStatus) -> Unit,
        onSnapshotUpdated: (String, String?) -> Unit,
    ) {
        val targets =
            if (applyToAll) {
                devices
            } else {
                devices.filter {
                    (!mac.isNullOrBlank() && it.macAddress.equals(mac, ignoreCase = true)) || it.ipAddress == host
                }
            }
        inspectDevices(scope, targets, forceReverify = true, onStatusUpdated, onSnapshotUpdated)
    }

    fun inspectSingleDevice(
        scope: CoroutineScope,
        device: DiscoveredDevice,
        forceReverify: Boolean,
        onStatusUpdated: (String, CameraAuthStatus) -> Unit,
        onSnapshotUpdated: (String, String?) -> Unit,
    ) {
        vault.bindHostToMac(device.ipAddress, device.macAddress)
        val creds = vault.getCredentials(device.macAddress, device.ipAddress)
        val signature = buildSignature(device, creds)
        val macKey = device.macAddress

        if (!forceReverify && inspectedSignatures[macKey] == signature) {
            return
        }

        inspectedSignatures[macKey] = signature
        jobs.remove(macKey)?.cancel()

        jobs[macKey] =
            scope.launch {
                val resolvedStatus = resolveAuthStatus(device, creds, forceReverify, onStatusUpdated)
                if (snapshotEngine != null && resolvedStatus != CameraAuthStatus.UNAUTHORIZED) {
                    val snapshotUrl = snapshotEngine.resolveValidSnapshotUrl(device)
                    onSnapshotUpdated(macKey, snapshotUrl)
                } else {
                    onSnapshotUpdated(macKey, null)
                }
            }
    }

    fun clear() {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        inspectedSignatures.clear()
    }

    private suspend fun resolveAuthStatus(
        device: DiscoveredDevice,
        creds: CameraCredentials,
        forceReverify: Boolean,
        onStatusUpdated: (String, CameraAuthStatus) -> Unit,
    ): CameraAuthStatus {
        val localStatus = authEvaluator.evaluate(device)
        val needsNetworkCheck =
            credentialVerifier != null &&
                device.isActivated &&
                creds.password.isNotBlank() &&
                !authEvaluator.isFactoryDefaultPassword(creds.username, creds.password)

        if (!needsNetworkCheck) {
            onStatusUpdated(device.macAddress, localStatus)
            return localStatus
        }

        val cached = if (forceReverify) null else verificationStore.getStatus(device, creds)
        if (cached != null && cached != CameraAuthStatus.CHECKING) {
            onStatusUpdated(device.macAddress, cached)
            return cached
        }

        verificationStore.markChecking(device, creds)
        onStatusUpdated(device.macAddress, CameraAuthStatus.CHECKING)

        val outcome = credentialVerifier!!.verify(device, creds)
        val finalStatus = verificationStore.markOutcome(device, creds, outcome)
        onStatusUpdated(device.macAddress, finalStatus)
        return finalStatus
    }

    private fun buildSignature(
        device: DiscoveredDevice,
        creds: CameraCredentials,
    ): String =
        "${device.ipAddress}:${device.httpPort}:${device.rtspPort}:${device.vendor}:${device.isActivated}:${device.openPorts.sorted()}:${creds.username}:${creds.password}"
}
