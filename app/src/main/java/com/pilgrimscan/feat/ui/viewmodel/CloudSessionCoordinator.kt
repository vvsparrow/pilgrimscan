package com.pilgrimscan.feat.ui.viewmodel

import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.cloud.batch.BatchOnboardingCoordinator
import com.pilgrimscan.feat.cloud.batch.VisualSlotMappingState
import com.pilgrimscan.feat.cloud.bridge.CloudProvisioningBridge
import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.cloud.storage.TokenStorage
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.haptic.HapticController
import com.pilgrimscan.feat.ui.model.BatchOnboardingTab
import com.pilgrimscan.feat.ui.model.ScannerUiEffect
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import com.pilgrimscan.feat.ui.model.ScannerUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class CloudSessionCoordinator(
    tokenStorage: TokenStorage?,
    apiClient: PilgrimApiClient?,
    batchCoordinator: BatchOnboardingCoordinator?,
    cloudBridge: CloudProvisioningBridge?,
    hapticController: HapticController?,
    private val credentialVault: CredentialVault? = null,
) {
    private val authHandler = CloudAuthSessionHandler(tokenStorage, apiClient)
    private val batchLauncher = CloudBatchLauncher(apiClient, batchCoordinator, cloudBridge, hapticController, credentialVault)

    fun hasValidToken(): Boolean = authHandler.hasValidToken()

    fun syncSlotDevices(uiState: MutableStateFlow<ScannerUiState>, devices: List<DiscoveredDevice>) {
        if (devices.isEmpty()) return
        uiState.update { st ->
            val keep = st.slotMappingState.assignments.filterKeys { mac -> devices.any { it.macAddress == mac } }
            val persistedNames = credentialVault?.getAllDeviceNames().orEmpty()
            st.copy(
                slotMappingState = VisualSlotMappingState(devices, st.slotMappingState.allSlots, keep),
                batchCustomNames = persistedNames + st.batchCustomNames,
            )
        }
    }

    fun handle(
        intent: ScannerUiIntent,
        scope: CoroutineScope,
        uiState: MutableStateFlow<ScannerUiState>,
        uiEffect: Channel<ScannerUiEffect>,
    ): Boolean {
        if (authHandler.handle(intent, scope, uiState)) return true
        when (intent) {
            is ScannerUiIntent.OpenBatchWizard ->
                uiState.update { st ->
                    val map = VisualSlotMappingState(st.filteredDevices, st.pendingCloudSlots, st.slotMappingState.assignments)
                    st.copy(isBatchWizardVisible = true, slotMappingState = map, isCloudAuthenticated = hasValidToken())
                }
            is ScannerUiIntent.DismissBatchWizard -> uiState.update { it.copy(isBatchWizardVisible = false) }
            is ScannerUiIntent.SelectBatchTab -> {
                uiState.update { it.copy(batchTab = intent.tab) }
                if (intent.tab == BatchOnboardingTab.VISUAL_MAP && uiState.value.pendingCloudSlots.isEmpty()) {
                    batchLauncher.loadPendingSlots(hasValidToken(), scope, uiState, uiEffect)
                }
            }
            is ScannerUiIntent.UpdateClaimToken ->
                uiState.update { it.copy(claimToken = intent.token?.trim()?.takeIf { t -> t.isNotEmpty() }) }
            is ScannerUiIntent.UpdateBatchDeviceName -> {
                credentialVault?.setDeviceName(intent.mac, intent.name)
                uiState.update { it.copy(batchCustomNames = it.batchCustomNames + (intent.mac to intent.name)) }
            }
            is ScannerUiIntent.AssignCloudSlot -> {
                credentialVault?.setDeviceName(intent.mac, intent.slot.name)
                uiState.update {
                    it.copy(
                        slotMappingState = it.slotMappingState.assign(intent.mac, intent.slot),
                        batchCustomNames = it.batchCustomNames + (intent.mac to intent.slot.name),
                    )
                }
            }
            is ScannerUiIntent.UnassignCloudSlot -> {
                credentialVault?.setDeviceName(intent.mac, null)
                uiState.update {
                    it.copy(
                        slotMappingState = it.slotMappingState.unassign(intent.mac),
                        batchCustomNames = it.batchCustomNames - intent.mac,
                    )
                }
            }
            is ScannerUiIntent.AutoMatchCloudSlots ->
                uiState.update {
                    val matched = it.slotMappingState.autoMatch()
                    val matchedNames = matched.assignments.mapValues { (_, slot) -> slot.name }
                    matchedNames.forEach { (mac, name) -> credentialVault?.setDeviceName(mac, name) }
                    it.copy(slotMappingState = matched, batchCustomNames = matchedNames + it.batchCustomNames)
                }
            is ScannerUiIntent.LoadPendingCloudSlots ->
                batchLauncher.loadPendingSlots(hasValidToken(), scope, uiState, uiEffect)
            is ScannerUiIntent.StartAutoSyncBatch -> batchLauncher.startAutoSyncBatch(scope, uiState, uiEffect)
            is ScannerUiIntent.StartMappedBatch -> batchLauncher.startMappedBatch(scope, uiState, uiEffect)
            is ScannerUiIntent.RetryFailedBatch -> batchLauncher.retryFailedBatch(scope, uiState, uiEffect)
            is ScannerUiIntent.OneTapCloudProvision ->
                batchLauncher.oneTapProvision(intent.device, intent.customName, scope, uiState, uiEffect)
            else -> return false
        }
        return true
    }
}
