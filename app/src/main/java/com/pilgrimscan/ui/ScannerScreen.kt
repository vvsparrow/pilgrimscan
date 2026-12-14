package com.pilgrimscan.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pilgrimscan.R
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.vault.CredentialVault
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
    val state by viewModel.uiState.collectAsState()
    val authEvaluator = remember(credentialVault) { AuthStatusEvaluator(credentialVault) }
    var showFilterModal by remember { mutableStateOf(false) }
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
                key(state.credentialsRevision) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(state.filteredDevices, key = { it.macAddress }) { device ->
                            CameraCard(
                                device = device,
                                authStatus = authEvaluator.evaluate(device),
                                snapshotUrl = snapshotUriResolver.resolvePrimarySnapshotUrl(device),
                                onAimingClick = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForAiming(device)) },
                                onAuthClick = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForAuth(device)) }
                            )
                        }
                    }
                }
            }
        }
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
