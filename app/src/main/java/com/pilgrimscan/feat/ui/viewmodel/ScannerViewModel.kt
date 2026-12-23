package com.pilgrimscan.feat.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pilgrimscan.core.network.NetworkInterfaceResolver
import com.pilgrimscan.core.network.SubnetIpGenerator
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.model.SiteMasterProfile
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.auth.verifier.AuthVerificationStore
import com.pilgrimscan.feat.auth.verifier.CredentialVerifier
import com.pilgrimscan.feat.discovery.coordinator.DiscoveryCoordinator
import com.pilgrimscan.feat.media.snapshot.SnapshotEngine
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
) : ViewModel() {
    private val inspectionCoordinator =
        DeviceInspectionCoordinator(
            vault = credentialVault,
            verificationStore = verificationStore,
            authEvaluator = authEvaluator,
            credentialVerifier = credentialVerifier,
            snapshotEngine = snapshotEngine,
        )

    private val _uiState = MutableStateFlow(ScannerUiState(siteMasterProfile = credentialVault.getSiteMasterProfile()))
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private val _uiEffect = Channel<ScannerUiEffect>(Channel.BUFFERED)
    val uiEffect = _uiEffect.receiveAsFlow()

    init {
        observeCoordinator()
        refreshNetworkInfo()
    }

    fun handleIntent(intent: ScannerUiIntent) {
        when (intent) {
            is ScannerUiIntent.StartScan -> startScan()
            is ScannerUiIntent.StopScan -> coordinator.stopDiscovery()
            is ScannerUiIntent.UpdateSearchQuery -> _uiState.update { it.copy(searchQuery = intent.query) }
            is ScannerUiIntent.FilterByVendor -> _uiState.update { it.copy(selectedVendorFilter = intent.vendor) }
            is ScannerUiIntent.SelectDeviceForAiming -> _uiState.update { it.copy(selectedDeviceForAiming = intent.device) }
            is ScannerUiIntent.DismissAiming -> _uiState.update { it.copy(selectedDeviceForAiming = null) }
            is ScannerUiIntent.SelectDeviceForAuth -> _uiState.update { it.copy(selectedDeviceForAuth = intent.device) }
            is ScannerUiIntent.DismissAuth -> _uiState.update { it.copy(selectedDeviceForAuth = null) }
            is ScannerUiIntent.OpenSiteMasterDialog -> _uiState.update { it.copy(isSiteMasterDialogVisible = true) }
            is ScannerUiIntent.DismissSiteMasterDialog -> _uiState.update { it.copy(isSiteMasterDialogVisible = false) }
            is ScannerUiIntent.SaveSiteMasterProfile -> saveSiteMasterProfile(intent.username, intent.pass, intent.isEnabled)
            is ScannerUiIntent.SaveCredentials -> saveCredentials(intent)
        }
    }

    private fun startScan() {
        inspectionCoordinator.clear()
        verificationStore.clear()
        _uiState.update { it.copy(authStatuses = emptyMap(), snapshotUrls = emptyMap()) }
        val subnet = networkResolver.resolveActiveSubnet()
        val targetIps = subnet?.let { SubnetIpGenerator.generateIps(it) } ?: emptyList()
        coordinator.startDiscovery(viewModelScope, targetIps)
    }

    private fun saveCredentials(intent: ScannerUiIntent.SaveCredentials) {
        credentialVault.setCredentials(intent.mac, intent.host, CameraCredentials(intent.username, intent.pass))
        if (intent.applyToSiteMaster && intent.pass.isNotBlank()) {
            val siteProfile = SiteMasterProfile(intent.username, intent.pass, isEnabled = true)
            credentialVault.setSiteMasterProfile(siteProfile)
            _uiState.update { it.copy(siteMasterProfile = siteProfile) }
        }
        _uiState.update { it.copy(selectedDeviceForAuth = null, credentialsRevision = it.credentialsRevision + 1) }
        inspectionCoordinator.inspectMatching(
            scope = viewModelScope,
            devices = _uiState.value.devices,
            mac = intent.mac,
            host = intent.host,
            applyToAll = intent.applyToSiteMaster,
            onStatusUpdated = { mac, status -> _uiState.update { it.copy(authStatuses = it.authStatuses + (mac to status)) } },
            onSnapshotUpdated = { mac, url -> _uiState.update { it.copy(snapshotUrls = it.snapshotUrls + (mac to url)) } },
        )
        viewModelScope.launch { _uiEffect.send(ScannerUiEffect.TriggerHapticFeedback(true)) }
    }

    private fun saveSiteMasterProfile(
        user: String,
        pass: String,
        isEnabled: Boolean,
    ) {
        val profile = SiteMasterProfile(user, pass, isEnabled)
        credentialVault.setSiteMasterProfile(profile)
        _uiState.update {
            it.copy(
                siteMasterProfile = profile,
                isSiteMasterDialogVisible = false,
                credentialsRevision = it.credentialsRevision + 1,
            )
        }
        inspectionCoordinator.inspectDevices(
            scope = viewModelScope,
            devices = _uiState.value.devices,
            forceReverify = true,
            onStatusUpdated = { mac, status -> _uiState.update { it.copy(authStatuses = it.authStatuses + (mac to status)) } },
            onSnapshotUpdated = { mac, url -> _uiState.update { it.copy(snapshotUrls = it.snapshotUrls + (mac to url)) } },
        )
        viewModelScope.launch { _uiEffect.send(ScannerUiEffect.TriggerHapticFeedback(true)) }
    }

    private fun refreshNetworkInfo() {
        val subnet = networkResolver.resolveActiveSubnet()
        val host = subnet?.networkAddress?.hostAddress
        val cidr = if (subnet != null && host != null) "$host/${subnet.prefixLength}" else null
        _uiState.update {
            it.copy(
                interfaceName = subnet?.interfaceName,
                localSubnetCidr = cidr,
                siteMasterProfile = credentialVault.getSiteMasterProfile(),
            )
        }
    }

    private fun observeCoordinator() {
        viewModelScope.launch {
            coordinator.devices.collect { deviceList ->
                _uiState.update { it.copy(devices = deviceList) }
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
            coordinator.isScanning.collect { scanning ->
                _uiState.update { it.copy(isScanning = scanning) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        inspectionCoordinator.clear()
    }
}
