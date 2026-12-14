package com.pilgrimscan.ui.components

import androidx.compose.runtime.Composable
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
    rtspUriResolver: RtspUriResolver,
    showFilterModal: Boolean,
    onDismissFilterModal: () -> Unit
) {
    if (showFilterModal) {
        VendorFilterModal(
            selectedVendor = state.selectedVendorFilter,
            onSelectVendor = { viewModel.handleIntent(ScannerUiIntent.FilterByVendor(it)) },
            onDismiss = onDismissFilterModal
        )
    }

    if (state.isSiteMasterDialogVisible) {
        SiteMasterDialog(
            initialProfile = state.siteMasterProfile,
            onSave = { u, p, enabled ->
                viewModel.handleIntent(ScannerUiIntent.SaveSiteMasterProfile(u, p, enabled))
            },
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissSiteMasterDialog) }
        )
    }

    state.selectedDeviceForAiming?.let { device ->
        val creds = credentialVault.getCredentials(device.macAddress, device.ipAddress)
        val rtspUri = rtspUriResolver.resolveSubStreamUri(device, creds)
        LivePlayerModal(
            rtspUri = rtspUri,
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissAiming) }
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
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissAuth) }
        )
    }
}
