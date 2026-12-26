package com.pilgrimscan.ui.components

import androidx.compose.runtime.Composable
import coil3.ImageLoader
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.cloud.qr.QrScannerClient
import com.pilgrimscan.feat.media.rtsp.RtspUriResolver
import com.pilgrimscan.feat.ui.model.CloudAuthUiStep
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import com.pilgrimscan.feat.ui.model.ScannerUiState
import com.pilgrimscan.feat.ui.viewmodel.ScannerViewModel

@Composable
fun ScannerModals(
    state: ScannerUiState,
    viewModel: ScannerViewModel,
    credentialVault: CredentialVault,
    authEvaluator: AuthStatusEvaluator,
    imageLoader: ImageLoader,
    qrScannerClient: QrScannerClient,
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

    if (state.isBatchWizardVisible) {
        BatchWizardModal(
            state = state,
            imageLoader = imageLoader,
            qrScannerClient = qrScannerClient,
            onOpenAuth = { viewModel.handleIntent(ScannerUiIntent.OpenCloudAuth) },
            onLogout = { viewModel.handleIntent(ScannerUiIntent.LogoutCloud) },
            onClaimTokenChange = { viewModel.handleIntent(ScannerUiIntent.UpdateClaimToken(it)) },
            onSelectTab = { viewModel.handleIntent(ScannerUiIntent.SelectBatchTab(it)) },
            onNameChange = { mac, name -> viewModel.handleIntent(ScannerUiIntent.UpdateBatchDeviceName(mac, name)) },
            onLoadSlots = { viewModel.handleIntent(ScannerUiIntent.LoadPendingCloudSlots) },
            onAutoMatch = { viewModel.handleIntent(ScannerUiIntent.AutoMatchCloudSlots) },
            onAssignSlot = { mac, slot -> viewModel.handleIntent(ScannerUiIntent.AssignCloudSlot(mac, slot)) },
            onUnassignSlot = { mac -> viewModel.handleIntent(ScannerUiIntent.UnassignCloudSlot(mac)) },
            onStartAutoSync = { viewModel.handleIntent(ScannerUiIntent.StartAutoSyncBatch) },
            onStartMapped = { viewModel.handleIntent(ScannerUiIntent.StartMappedBatch) },
            onRetryFailed = { viewModel.handleIntent(ScannerUiIntent.RetryFailedBatch) },
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissBatchWizard) },
        )
    }

    if (state.cloudAuthStep != CloudAuthUiStep.IDLE) {
        CloudAuthDialog(
            step = state.cloudAuthStep,
            initialEmail = state.lastCloudEmail,
            mfaChannel = state.cloudMfaChannel,
            errorMessage = state.cloudAuthError,
            isLoading = state.isCloudAuthLoading,
            onLoginSubmit = { email, pass -> viewModel.handleIntent(ScannerUiIntent.SubmitCloudLogin(email, pass)) },
            onMfaSubmit = { code -> viewModel.handleIntent(ScannerUiIntent.SubmitCloudMfa(code)) },
            onPollMfa = { viewModel.handleIntent(ScannerUiIntent.PollCloudMfa) },
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissCloudAuth) },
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
            isCloudReady = state.isCloudAuthenticated || !state.claimToken.isNullOrBlank(),
            qrScannerClient = qrScannerClient,
            onInject = { target -> viewModel.handleIntent(ScannerUiIntent.InjectRtmp(device, target)) },
            onOneTapCloud = { customName -> viewModel.handleIntent(ScannerUiIntent.OneTapCloudProvision(device, customName)) },
            onClaimTokenScanned = { token -> viewModel.handleIntent(ScannerUiIntent.UpdateClaimToken(token)) },
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissProvision) },
        )
    }
}
