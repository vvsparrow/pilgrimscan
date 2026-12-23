package com.pilgrimscan.ui.components

import androidx.compose.runtime.Composable
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.media.rtsp.RtspUriResolver
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import com.pilgrimscan.feat.ui.model.ScannerUiState
import com.pilgrimscan.feat.ui.viewmodel.ScannerViewModel

@Composable
fun ScannerModals(
    state: ScannerUiState,
    viewModel: ScannerViewModel,
    credentialVault: CredentialVault,
    authEvaluator: AuthStatusEvaluator,
    rtspUriResolver: RtspUriResolver,
    showFilterModal: Boolean,
    onDismissFilterModal: () -> Unit,
) {
    if (showFilterModal) {
        VendorFilterModal(
            selectedVendor = state.selectedVendorFilter,
            onSelectVendor = { viewModel.handleIntent(ScannerUiIntent.FilterByVendor(it)) },
            onDismiss = onDismissFilterModal,
        )
    }

    if (state.isSiteMasterDialogVisible) {
        SiteMasterDialog(
            initialProfile = state.siteMasterProfile,
            onSave = { u, p, enabled ->
                viewModel.handleIntent(ScannerUiIntent.SaveSiteMasterProfile(u, p, enabled))
            },
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissSiteMasterDialog) },
        )
    }

    state.selectedDeviceForAiming?.let { device ->
        LivePlayerModal(
            devices = state.filteredDevices,
            initialDevice = device,
            credentialVault = credentialVault,
            rtspUriResolver = rtspUriResolver,
            authStatuses = state.authStatuses,
            authEvaluator = authEvaluator,
            credentialsRevision = state.credentialsRevision,
            pauseHudTimer = state.selectedDeviceForAuth != null || state.selectedDeviceForProvision != null,
            onOpenAuth = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForAuth(it)) },
            onOpenProvision = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForProvision(it)) },
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissAiming) },
        )
    }

    state.selectedDeviceForAuth?.let { device ->
        val creds = credentialVault.getCredentials(device.macAddress, device.ipAddress)
        AuthDialog(
            host = device.ipAddress,
            initialUser = creds.username,
            initialPass = creds.password,
            onSave = { u, p, applyToAll ->
                viewModel.handleIntent(ScannerUiIntent.SaveCredentials(device.macAddress, device.ipAddress, u, p, applyToAll))
            },
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissAuth) },
        )
    }

    state.selectedDeviceForProvision?.let { device ->
        ProvisionDialog(
            device = device,
            isProvisioning = state.isProvisioning,
            onInject = { target -> viewModel.handleIntent(ScannerUiIntent.InjectRtmp(device, target)) },
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissProvision) },
        )
    }
}
