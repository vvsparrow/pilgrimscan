package com.pilgrimscan.feat.ui.viewmodel

import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.cloud.batch.BatchCameraProgress
import com.pilgrimscan.feat.cloud.batch.BatchOnboardingCoordinator
import com.pilgrimscan.feat.cloud.batch.BatchSummary
import com.pilgrimscan.feat.cloud.batch.VisualSlotMappingState
import com.pilgrimscan.feat.cloud.bridge.CloudProvisioningBridge
import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.coordinator.ProvisionResult
import com.pilgrimscan.feat.provision.haptic.HapticController
import com.pilgrimscan.feat.ui.model.ScannerUiEffect
import com.pilgrimscan.feat.ui.model.ScannerUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CloudBatchLauncher(
    private val apiClient: PilgrimApiClient?,
    private val batchCoordinator: BatchOnboardingCoordinator?,
    private val cloudBridge: CloudProvisioningBridge?,
    private val hapticController: HapticController?,
    private val credentialVault: CredentialVault? = null,
) {
    fun oneTapProvision(
        device: DiscoveredDevice,
        customName: String?,
        scope: CoroutineScope,
        uiState: MutableStateFlow<ScannerUiState>,
        uiEffect: Channel<ScannerUiEffect>,
    ) {
        val bridge = cloudBridge ?: return
        val cleanName = customName?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanName != null) {
            credentialVault?.setDeviceName(device.macAddress, cleanName)
        }
        uiState.update {
            it.copy(
                isProvisioning = true,
                batchCustomNames = if (cleanName != null) it.batchCustomNames + (device.macAddress to cleanName) else it.batchCustomNames,
            )
        }
        scope.launch {
            when (val res = bridge.executeOneTapHandover(device, uiState.value.claimToken, cleanName)) {
                is ProvisionResult.Success -> {
                    uiState.update { it.copy(isProvisioning = false, selectedDeviceForProvision = null) }
                    uiEffect.send(ScannerUiEffect.ProvisionSucceeded)
                }
                is ProvisionResult.Failure -> {
                    uiState.update { it.copy(isProvisioning = false) }
                    uiEffect.send(ScannerUiEffect.ProvisionFailed(res.errorMessage))
                }
            }
        }
    }

    fun loadPendingSlots(
        hasToken: Boolean,
        scope: CoroutineScope,
        uiState: MutableStateFlow<ScannerUiState>,
        uiEffect: Channel<ScannerUiEffect>,
    ) {
        val client = apiClient ?: return
        if (!hasToken) {
            uiState.update { it.copy(cloudSlotsError = "Sign in to load slots") }
            return
        }
        uiState.update { it.copy(isLoadingPendingSlots = true, cloudSlotsError = null) }
        scope.launch {
            client.listPendingSlots().fold(
                onSuccess = { slots ->
                    uiState.update { st ->
                        val mapping = VisualSlotMappingState(st.filteredDevices, slots, st.slotMappingState.assignments).autoMatch()
                        val slotNames = mapping.assignments.mapValues { (_, slot) -> slot.name }
                        slotNames.forEach { (mac, name) -> credentialVault?.setDeviceName(mac, name) }
                        st.copy(
                            isLoadingPendingSlots = false,
                            cloudSlotsError = null,
                            pendingCloudSlots = slots,
                            slotMappingState = mapping,
                            batchCustomNames = slotNames + st.batchCustomNames,
                        )
                    }
                },
                onFailure = { err ->
                    val msg = err.message ?: "Failed to load cloud slots"
                    uiState.update { it.copy(isLoadingPendingSlots = false, cloudSlotsError = msg) }
                    uiEffect.send(ScannerUiEffect.ShowToast(msg))
                },
            )
        }
    }

    fun startAutoSyncBatch(scope: CoroutineScope, uiState: MutableStateFlow<ScannerUiState>, uiEffect: Channel<ScannerUiEffect>) {
        val devices = uiState.value.filteredDevices
        if (devices.isEmpty()) return
        launchBatch(scope, uiState, uiEffect) { coordinator, onUpdate ->
            coordinator.runAutoSyncBatch(devices, uiState.value.batchCustomNames, uiState.value.claimToken, onUpdate)
        }
    }

    fun startMappedBatch(scope: CoroutineScope, uiState: MutableStateFlow<ScannerUiState>, uiEffect: Channel<ScannerUiEffect>) {
        val pairs = uiState.value.slotMappingState.pairedEntries()
        if (pairs.isEmpty()) return
        launchBatch(scope, uiState, uiEffect) { coordinator, onUpdate ->
            coordinator.runMappedBatch(pairs, onUpdate)
        }
    }

    fun retryFailedBatch(scope: CoroutineScope, uiState: MutableStateFlow<ScannerUiState>, uiEffect: Channel<ScannerUiEffect>) {
        val byMac = uiState.value.devices.associateBy { it.macAddress }
        launchBatch(scope, uiState, uiEffect) { coordinator, onUpdate ->
            coordinator.retryFailed(uiState.value.batchProgress, byMac, uiState.value.batchCustomNames, uiState.value.claimToken, onUpdate)
        }
    }

    private fun launchBatch(
        scope: CoroutineScope,
        uiState: MutableStateFlow<ScannerUiState>,
        uiEffect: Channel<ScannerUiEffect>,
        block: suspend (BatchOnboardingCoordinator, (Map<String, BatchCameraProgress>) -> Unit) -> Map<String, BatchCameraProgress>,
    ) {
        val coordinator = batchCoordinator ?: return
        if (uiState.value.isBatchRunning) return
        uiState.update { it.copy(isBatchRunning = true) }
        scope.launch {
            val result = block(coordinator) { progress -> uiState.update { it.copy(batchProgress = progress) } }
            val summary = BatchSummary.from(result.values)
            uiState.update { it.copy(isBatchRunning = false) }
            if (summary.failedCount == 0 && summary.onlineCount > 0) {
                hapticController?.vibrateSuccess()
                uiEffect.send(ScannerUiEffect.ProvisionSucceeded)
            } else {
                hapticController?.vibrateError()
            }
        }
    }
}
