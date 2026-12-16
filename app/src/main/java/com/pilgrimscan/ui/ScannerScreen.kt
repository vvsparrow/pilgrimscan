package com.pilgrimscan.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.pilgrimscan.ui.components.*
import com.pilgrimscan.ui.theme.*

@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel,
    credentialVault: CredentialVault,
    rtspUriResolver: RtspUriResolver = RtspUriResolver(),
    snapshotUriResolver: SnapshotUriResolver = remember { SnapshotUriResolver() }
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

    Scaffold(containerColor = ObsidianBackground) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            HeaderBar(
                isScanning = state.isScanning,
                cidr = state.localSubnetCidr,
                isSiteMasterActive = state.siteMasterProfile.isEnabled && state.siteMasterProfile.password.isNotEmpty(),
                onSiteMasterClick = { viewModel.handleIntent(ScannerUiIntent.OpenSiteMasterDialog) },
                onExportClick = {
                    if (state.filteredDevices.isEmpty()) {
                        Toast.makeText(context, context.getString(R.string.export_no_devices), Toast.LENGTH_SHORT).show()
                    } else {
                        showExportDialog = true
                    }
                },
                onStartScan = { viewModel.handleIntent(ScannerUiIntent.StartScan) },
                onStopScan = { viewModel.handleIntent(ScannerUiIntent.StopScan) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.handleIntent(ScannerUiIntent.UpdateSearchQuery(it)) },
                placeholder = { Text(stringResource(R.string.search_placeholder), color = TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = { showFilterModal = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_filter),
                            contentDescription = null,
                            tint = if (state.selectedVendorFilter != null) CyberCyan else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = CardBorder,
                    focusedContainerColor = InputBackground,
                    unfocusedContainerColor = InputBackground
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (state.filteredDevices.isEmpty()) {
                if (hasScanned) {
                    ScannerEmptyState(
                        isScanning = state.isScanning,
                        cidr = state.localSubnetCidr,
                        modifier = Modifier.weight(1f)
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
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showExportDialog) {
        ExportReportDialog(
            totalDevices = state.filteredDevices.size,
            onExportPdf = { inputSiteName ->
                showExportDialog = false
                val report = reportBuilder.build(
                    devices = state.filteredDevices,
                    subnetCidr = state.localSubnetCidr,
                    siteName = inputSiteName,
                    defaultSiteName = stringProvider.defaultSiteName
                )
                shareManager.sharePdf(report)
            },
            onExportCsv = { inputSiteName ->
                showExportDialog = false
                val report = reportBuilder.build(
                    devices = state.filteredDevices,
                    subnetCidr = state.localSubnetCidr,
                    siteName = inputSiteName,
                    defaultSiteName = stringProvider.defaultSiteName
                )
                shareManager.shareCsv(report)
            },
            onDismiss = { showExportDialog = false }
        )
    }

    ScannerModals(
        state = state,
        viewModel = viewModel,
        credentialVault = credentialVault,
        rtspUriResolver = rtspUriResolver,
        showFilterModal = showFilterModal,
        onDismissFilterModal = { showFilterModal = false }
    )
}
