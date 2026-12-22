package com.pilgrimscan.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pilgrimscan.R
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.export.builder.CommissioningReportBuilder
import com.pilgrimscan.feat.export.provider.ContextReportStringProvider
import com.pilgrimscan.feat.export.share.ReportShareManager
import com.pilgrimscan.feat.media.rtsp.RtspUriResolver
import com.pilgrimscan.feat.media.snapshot.SnapshotUriResolver
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import com.pilgrimscan.feat.ui.viewmodel.ScannerViewModel
import com.pilgrimscan.ui.components.ExportReportDialog
import com.pilgrimscan.ui.components.HeaderBar
import com.pilgrimscan.ui.components.NetworkContextStrip
import com.pilgrimscan.ui.components.ScannerBottomBar
import com.pilgrimscan.ui.components.ScannerDeviceList
import com.pilgrimscan.ui.components.ScannerEmptyState
import com.pilgrimscan.ui.components.ScannerModals
import com.pilgrimscan.ui.components.ScannerSearchBar
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel,
    credentialVault: CredentialVault,
    rtspUriResolver: RtspUriResolver = RtspUriResolver(),
    snapshotUriResolver: SnapshotUriResolver = remember { SnapshotUriResolver() },
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val stringProvider = remember(context) { ContextReportStringProvider(context) }
    val authEvaluator = remember(credentialVault) { AuthStatusEvaluator(credentialVault) }
    val reportBuilder = remember(authEvaluator) { CommissioningReportBuilder(authEvaluator) }
    val shareManager = remember(context, stringProvider) { ReportShareManager(context, stringProvider) }

    var showFilterModal by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var hasScanned by remember { mutableStateOf(false) }

    LaunchedEffect(state.isScanning) {
        if (state.isScanning) hasScanned = true
    }

    Scaffold(
        containerColor = PilgrimVoidBg,
        bottomBar = {
            ScannerBottomBar(
                isScanning = state.isScanning,
                onStartScan = { viewModel.handleIntent(ScannerUiIntent.StartScan) },
                onStopScan = { viewModel.handleIntent(ScannerUiIntent.StopScan) },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            HeaderBar(
                isSiteMasterActive =
                    state.siteMasterProfile.isEnabled &&
                        state.siteMasterProfile.password.isNotBlank(),
                onSiteMasterClick = { viewModel.handleIntent(ScannerUiIntent.OpenSiteMasterDialog) },
                onExportClick = {
                    if (state.filteredDevices.isEmpty()) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.export_no_devices),
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        showExportDialog = true
                    }
                },
            )

            NetworkContextStrip(
                interfaceName = state.interfaceName,
                cidr = state.localSubnetCidr,
            )

            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                ScannerSearchBar(
                    query = state.searchQuery,
                    hasActiveFilter = state.selectedVendorFilter != null,
                    onQueryChange = { viewModel.handleIntent(ScannerUiIntent.UpdateSearchQuery(it)) },
                    onFilterClick = { showFilterModal = true },
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (state.filteredDevices.isEmpty()) {
                    if (hasScanned) {
                        ScannerEmptyState(
                            isScanning = state.isScanning,
                            cidr = state.localSubnetCidr,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                } else {
                    ScannerDeviceList(
                        devices = state.filteredDevices,
                        credentialsRevision = state.credentialsRevision,
                        authEvaluator = authEvaluator,
                        snapshotUriResolver = snapshotUriResolver,
                        onAimingClick = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForAiming(it)) },
                        onAuthClick = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForAuth(it)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showExportDialog) {
        ExportReportDialog(
            totalDevices = state.filteredDevices.size,
            onExportPdf = { inputSiteName ->
                showExportDialog = false
                val report =
                    reportBuilder.build(
                        devices = state.filteredDevices,
                        subnetCidr = state.localSubnetCidr,
                        siteName = inputSiteName,
                        defaultSiteName = stringProvider.defaultSiteName,
                    )
                shareManager.sharePdf(report)
            },
            onExportCsv = { inputSiteName ->
                showExportDialog = false
                val report =
                    reportBuilder.build(
                        devices = state.filteredDevices,
                        subnetCidr = state.localSubnetCidr,
                        siteName = inputSiteName,
                        defaultSiteName = stringProvider.defaultSiteName,
                    )
                shareManager.shareCsv(report)
            },
            onDismiss = { showExportDialog = false },
        )
    }

    ScannerModals(
        state = state,
        viewModel = viewModel,
        credentialVault = credentialVault,
        rtspUriResolver = rtspUriResolver,
        showFilterModal = showFilterModal,
        onDismissFilterModal = { showFilterModal = false },
    )
}
