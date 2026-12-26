package com.pilgrimscan.ui

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import coil3.ImageLoader
import com.pilgrimscan.R
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.cloud.qr.GmsQrScannerClient
import com.pilgrimscan.feat.cloud.qr.QrScannerClient
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.export.builder.CommissioningReportBuilder
import com.pilgrimscan.feat.export.provider.ContextReportStringProvider
import com.pilgrimscan.feat.export.share.ReportShareManager
import com.pilgrimscan.feat.media.rtsp.RtspUriResolver
import com.pilgrimscan.feat.ui.model.ScannerUiEffect
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import com.pilgrimscan.feat.ui.viewmodel.ScannerViewModel
import com.pilgrimscan.ui.components.CameraActionSheet
import com.pilgrimscan.ui.components.LandscapeCameraWall
import com.pilgrimscan.ui.components.ScannerExportHost
import com.pilgrimscan.ui.components.ScannerModals
import com.pilgrimscan.ui.components.ScannerPortraitContent
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel,
    credentialVault: CredentialVault,
    authEvaluator: AuthStatusEvaluator,
    imageLoader: ImageLoader,
    rtspUriResolver: RtspUriResolver = RtspUriResolver(),
    qrScannerClient: QrScannerClient? = null,
) {
    val context = LocalContext.current
    val activeQrScanner = qrScannerClient ?: remember(context) { GmsQrScannerClient(context) }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val state by viewModel.uiState.collectAsState()
    val stringProvider = remember(context) { ContextReportStringProvider(context) }
    val reportBuilder = remember(authEvaluator) { CommissioningReportBuilder(authEvaluator) }
    val shareManager = remember(context, stringProvider) { ReportShareManager(context, stringProvider) }

    var showFilterModal by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var hasScanned by remember { mutableStateOf(false) }
    var actionSheetDevice by remember { mutableStateOf<DiscoveredDevice?>(null) }

    LaunchedEffect(state.isScanning) {
        if (state.isScanning) hasScanned = true
    }

    LaunchedEffect(viewModel) {
        viewModel.uiEffect.collect { effect ->
            when (effect) {
                is ScannerUiEffect.ShowToast ->
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                is ScannerUiEffect.ProvisionSucceeded ->
                    Toast.makeText(context, context.getString(R.string.provision_success), Toast.LENGTH_SHORT).show()
                is ScannerUiEffect.ProvisionFailed ->
                    Toast.makeText(context, context.getString(R.string.provision_failed, effect.reason), Toast.LENGTH_LONG).show()
                is ScannerUiEffect.TriggerHapticFeedback -> Unit
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(PilgrimVoidBg)) {
        if (isLandscape && state.filteredDevices.isNotEmpty()) {
            LandscapeCameraWall(
                devices = state.filteredDevices,
                credentialsRevision = state.credentialsRevision,
                authStatuses = state.authStatuses,
                snapshotUrls = state.snapshotUrls,
                authEvaluator = authEvaluator,
                imageLoader = imageLoader,
                onLiveClick = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForAiming(it)) },
                onMenuClick = { actionSheetDevice = it },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            ScannerPortraitContent(
                state = state,
                hasScanned = hasScanned,
                authEvaluator = authEvaluator,
                imageLoader = imageLoader,
                onToggleScan = {
                    val intent = if (state.isScanning) ScannerUiIntent.StopScan else ScannerUiIntent.StartScan
                    viewModel.handleIntent(intent)
                },
                onBatchCloudClick = { viewModel.handleIntent(ScannerUiIntent.OpenBatchWizard) },
                onExportClick = {
                    if (state.filteredDevices.isEmpty()) {
                        Toast.makeText(context, context.getString(R.string.export_no_devices), Toast.LENGTH_SHORT).show()
                    } else {
                        showExportDialog = true
                    }
                },
                onSiteMasterClick = { viewModel.handleIntent(ScannerUiIntent.OpenSiteMasterDialog) },
                onQueryChange = { viewModel.handleIntent(ScannerUiIntent.UpdateSearchQuery(it)) },
                onFilterClick = { showFilterModal = true },
                onLiveClick = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForAiming(it)) },
                onMenuClick = { actionSheetDevice = it },
            )
        }

        actionSheetDevice?.let { device ->
            CameraActionSheet(
                device = device,
                authStatus = state.authStatuses[device.macAddress] ?: authEvaluator.evaluate(device),
                onLiveClick = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForAiming(device)) },
                onAuthClick = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForAuth(device)) },
                onProvisionClick = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForProvision(device)) },
                onDismiss = { actionSheetDevice = null },
            )
        }

        val exportCustomNames =
            buildMap {
                putAll(credentialVault.getAllDeviceNames())
                state.slotMappingState.assignments.forEach { (mac, slot) ->
                    val name = slot.name.trim()
                    if (name.isNotEmpty()) put(mac, name)
                }
                state.batchCustomNames.forEach { (mac, raw) ->
                    val name = raw.trim()
                    if (name.isNotEmpty()) put(mac, name)
                }
            }

        ScannerExportHost(
            visible = showExportDialog,
            devices = state.filteredDevices,
            subnetCidr = state.localSubnetCidr,
            customNames = exportCustomNames,
            reportBuilder = reportBuilder,
            stringProvider = stringProvider,
            shareManager = shareManager,
            onDismiss = { showExportDialog = false },
        )

        ScannerModals(
            state = state,
            viewModel = viewModel,
            credentialVault = credentialVault,
            authEvaluator = authEvaluator,
            imageLoader = imageLoader,
            qrScannerClient = activeQrScanner,
            rtspUriResolver = rtspUriResolver,
            showFilterModal = showFilterModal,
            onDismissFilterModal = { showFilterModal = false },
        )
    }
}
