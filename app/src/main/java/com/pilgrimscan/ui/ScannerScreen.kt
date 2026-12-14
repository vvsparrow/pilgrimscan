package com.pilgrimscan.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.media.rtsp.RtspUriResolver
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import com.pilgrimscan.feat.ui.viewmodel.ScannerViewModel
import com.pilgrimscan.ui.components.AuthDialog
import com.pilgrimscan.ui.components.CameraCard
import com.pilgrimscan.ui.components.HeaderBar
import com.pilgrimscan.ui.components.LivePlayerModal
import com.pilgrimscan.ui.components.ScannerEmptyState
import com.pilgrimscan.ui.components.VendorFilterModal
import com.pilgrimscan.ui.theme.CardBorder
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.InputBackground
import com.pilgrimscan.ui.theme.ObsidianBackground
import com.pilgrimscan.ui.theme.TextPrimary
import com.pilgrimscan.ui.theme.TextSecondary

@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel,
    credentialVault: CredentialVault,
    rtspUriResolver: RtspUriResolver = RtspUriResolver()
) {
    val state by viewModel.uiState.collectAsState()
    var showFilterModal by remember { mutableStateOf(false) }
    var hasScanned by remember { mutableStateOf(false) }

    LaunchedEffect(state.isScanning) {
        if (state.isScanning) {
            hasScanned = true
        }
    }

    Scaffold(
        containerColor = ObsidianBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            HeaderBar(
                isScanning = state.isScanning,
                cidr = state.localSubnetCidr,
                onStartScan = { viewModel.handleIntent(ScannerUiIntent.StartScan) },
                onStopScan = { viewModel.handleIntent(ScannerUiIntent.StopScan) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.handleIntent(ScannerUiIntent.UpdateSearchQuery(it)) },
                placeholder = { Text(stringResource(R.string.search_placeholder), color = TextSecondary, fontSize = 14.sp) },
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
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(state.filteredDevices, key = { it.macAddress }) { device ->
                        CameraCard(
                            device = device,
                            snapshotUrl = "http://${device.ipAddress}:${device.httpPort}/ISAPI/Streaming/channels/101/picture",
                            onAimingClick = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForAiming(device)) },
                            onAuthClick = { viewModel.handleIntent(ScannerUiIntent.SelectDeviceForAuth(device)) }
                        )
                    }
                }
            }
        }
    }

    if (showFilterModal) {
        VendorFilterModal(
            selectedVendor = state.selectedVendorFilter,
            onSelectVendor = { viewModel.handleIntent(ScannerUiIntent.FilterByVendor(it)) },
            onDismiss = { showFilterModal = false }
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
            onSave = { u, p -> viewModel.handleIntent(ScannerUiIntent.SaveCredentials(device.macAddress, device.ipAddress, u, p)) },
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissAuth) }
        )
    }
}
