package com.pilgrimscan.feat.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pilgrimscan.core.network.NetworkInterfaceResolver
import com.pilgrimscan.core.network.SubnetIpGenerator
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.auth.verifier.AuthVerificationStore
import com.pilgrimscan.feat.auth.verifier.CredentialVerifier
import com.pilgrimscan.feat.cloud.batch.BatchOnboardingCoordinator
import com.pilgrimscan.feat.cloud.bridge.CloudProvisioningBridge
import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.cloud.storage.TokenStorage
import com.pilgrimscan.feat.discovery.coordinator.DiscoveryCoordinator
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.media.snapshot.SnapshotEngine
import com.pilgrimscan.feat.provision.coordinator.ProvisionResult
import com.pilgrimscan.feat.provision.coordinator.ProvisioningCoordinator
import com.pilgrimscan.feat.provision.haptic.HapticController
import com.pilgrimscan.feat.provision.model.RtmpTarget
import com.pilgrimscan.feat.ui.model.ScannerUiEffect
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import com.pilgrimscan.feat.ui.model.ScannerUiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ScannerViewModel(
    private val coordinator: DiscoveryCoordinator,
    private val networkResolver: NetworkInterfaceResolver,
    private val credentialVault: CredentialVault,
    private val verificationStore: AuthVerificationStore = AuthVerificationStore(),
    private val authEvaluator: AuthStatusEvaluator = AuthStatusEvaluator(credentialVault, verificationStore),
    credentialVerifier: CredentialVerifier? = null,
    snapshotEngine: SnapshotEngine? = null,
    private val provisioningCoordinator: ProvisioningCoordinator? = null,
    tokenStorage: TokenStorage? = null,
    apiClient: PilgrimApiClient? = null,
    batchCoordinator: BatchOnboardingCoordinator? = null,
    cloudBridge: CloudProvisioningBridge? = null,
    hapticController: HapticController? = null,
) : ViewModel() {
    private val inspectionCoordinator =
        DeviceInspectionCoordinator(credentialVault, verificationStore, authEvaluator, credentialVerifier, snapshotEngine)
    private val credentialUpdater = ScannerCredentialUpdater(credentialVault, inspectionCoordinator)
    private val cloudCoordinator =
        CloudSessionCoordinator(tokenStorage, apiClient, batchCoordinator, cloudBridge, hapticController, credentialVault)

    private val _uiState =
        MutableStateFlow(
            ScannerUiState(
                siteMasterProfile = credentialVault.getSiteMasterProfile(),
                isCloudAuthenticated = cloudCoordinator.hasValidToken(),
                batchCustomNames = credentialVault.getAllDeviceNames(),
            ),
        )
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()
    private val _uiEffect = Channel<ScannerUiEffect>(Channel.BUFFERED)
    val uiEffect = _uiEffect.receiveAsFlow()

    init {
        observeCoordinator()
        refreshNetworkInfo()
    }

    fun handleIntent(intent: ScannerUiIntent) {
        if (cloudCoordinator.handle(intent, viewModelScope, _uiState, _uiEffect)) return
        when (intent) {
            is ScannerUiIntent.StartScan -> startScan()
            is ScannerUiIntent.StopScan -> coordinator.stopDiscovery()
            is ScannerUiIntent.UpdateSearchQuery -> _uiState.update { it.copy(searchQuery = intent.query) }
            is ScannerUiIntent.FilterByVendor -> _uiState.update { it.copy(selectedVendorFilter = intent.vendor) }
            is ScannerUiIntent.SelectDeviceForAiming -> _uiState.update { it.copy(selectedDeviceForAiming = intent.device) }
            is ScannerUiIntent.DismissAiming -> _uiState.update { it.copy(selectedDeviceForAiming = null) }
            is ScannerUiIntent.SelectDeviceForAuth -> _uiState.update { it.copy(selectedDeviceForAuth = intent.device) }
            is ScannerUiIntent.DismissAuth -> _uiState.update { it.copy(selectedDeviceForAuth = null) }
            is ScannerUiIntent.SelectDeviceForProvision -> _uiState.update { it.copy(selectedDeviceForProvision = intent.device) }
            is ScannerUiIntent.DismissProvision -> _uiState.update { it.copy(selectedDeviceForProvision = null, isProvisioning = false) }
            is ScannerUiIntent.InjectRtmp -> injectRtmp(intent.device, intent.target)
            is ScannerUiIntent.OpenSiteMasterDialog -> _uiState.update { it.copy(isSiteMasterDialogVisible = true) }
            is ScannerUiIntent.DismissSiteMasterDialog -> _uiState.update { it.copy(isSiteMasterDialogVisible = false) }
            is ScannerUiIntent.SaveSiteMasterProfile -> saveSiteMasterProfile(intent.username, intent.pass, intent.isEnabled)
            is ScannerUiIntent.SaveCredentials -> saveCredentials(intent)
            else -> Unit
        }
    }

    private fun startScan() {
        inspectionCoordinator.clear()
        verificationStore.clear()
        _uiState.update { it.copy(authStatuses = emptyMap(), snapshotUrls = emptyMap(), batchProgress = emptyMap()) }
        val subnet = networkResolver.resolveActiveSubnet()
        val targetIps = subnet?.let { SubnetIpGenerator.generateIps(it) } ?: emptyList()
        coordinator.startDiscovery(viewModelScope, targetIps)
    }

    private fun injectRtmp(device: DiscoveredDevice, target: RtmpTarget) {
        val activeProvisioner = provisioningCoordinator ?: return
        _uiState.update { it.copy(isProvisioning = true) }
        viewModelScope.launch {
            when (val result = activeProvisioner.provision(device, target)) {
                is ProvisionResult.Success -> {
                    _uiState.update { it.copy(isProvisioning = false, selectedDeviceForProvision = null) }
                    _uiEffect.send(ScannerUiEffect.ProvisionSucceeded)
                }
                is ProvisionResult.Failure -> {
                    _uiState.update { it.copy(isProvisioning = false) }
                    _uiEffect.send(ScannerUiEffect.ProvisionFailed(result.errorMessage))
                }
            }
        }
    }

    private fun saveCredentials(intent: ScannerUiIntent.SaveCredentials) {
        _uiState.update { it.copy(selectedDeviceForAuth = null, credentialsRevision = it.credentialsRevision + 1) }
        credentialUpdater.applyDeviceCredentials(
            scope = viewModelScope,
            devices = _uiState.value.devices,
            intent = intent,
            onSiteMasterEnabled = { profile -> _uiState.update { it.copy(siteMasterProfile = profile) } },
            onStatusUpdated = { mac, status -> _uiState.update { it.copy(authStatuses = it.authStatuses + (mac to status)) } },
            onSnapshotUpdated = { mac, url -> _uiState.update { it.copy(snapshotUrls = it.snapshotUrls + (mac to url)) } },
        )
        viewModelScope.launch { _uiEffect.send(ScannerUiEffect.TriggerHapticFeedback(true)) }
    }

    private fun saveSiteMasterProfile(user: String, pass: String, isEnabled: Boolean) {
        val profile =
            credentialUpdater.applySiteMasterProfile(
                scope = viewModelScope,
                devices = _uiState.value.devices,
                username = user,
                pass = pass,
                isEnabled = isEnabled,
                onStatusUpdated = { mac, status -> _uiState.update { it.copy(authStatuses = it.authStatuses + (mac to status)) } },
                onSnapshotUpdated = { mac, url -> _uiState.update { it.copy(snapshotUrls = it.snapshotUrls + (mac to url)) } },
            )
        _uiState.update { it.copy(siteMasterProfile = profile, isSiteMasterDialogVisible = false, credentialsRevision = it.credentialsRevision + 1) }
        viewModelScope.launch { _uiEffect.send(ScannerUiEffect.TriggerHapticFeedback(true)) }
    }

    private fun refreshNetworkInfo() {
        val subnet = networkResolver.resolveActiveSubnet()
        val host = subnet?.networkAddress?.hostAddress
        val cidr = if (subnet != null && host != null) "$host/${subnet.prefixLength}" else null
        _uiState.update { it.copy(interfaceName = subnet?.interfaceName, localSubnetCidr = cidr, siteMasterProfile = credentialVault.getSiteMasterProfile()) }
    }

    private fun observeCoordinator() {
        viewModelScope.launch {
            coordinator.devices.collect { deviceList ->
                _uiState.update { it.copy(devices = deviceList) }
                cloudCoordinator.syncSlotDevices(_uiState, deviceList)
                inspectionCoordinator.inspectDevices(
                    scope = viewModelScope,
                    devices = deviceList,
                    forceReverify = false,
                    onStatusUpdated = { mac, status -> _uiState.update { it.copy(authStatuses = it.authStatuses + (mac to status)) } },
                    onSnapshotUpdated = { mac, url -> _uiState.update { it.copy(snapshotUrls = it.snapshotUrls + (mac to url)) } },
                )
            }
        }
        viewModelScope.launch {
            coordinator.isScanning.collect { scanning -> _uiState.update { it.copy(isScanning = scanning) } }
        }
    }

    override fun onCleared() {
        super.onCleared()
        inspectionCoordinator.clear()
    }
}
