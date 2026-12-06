package com.pilgrimscan.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.media.rtsp.RtspUriResolver
import com.pilgrimscan.feat.ui.model.ScannerUiIntent
import com.pilgrimscan.feat.ui.viewmodel.ScannerViewModel
import com.pilgrimscan.ui.components.AuthDialog
import com.pilgrimscan.ui.components.CameraCard
import com.pilgrimscan.ui.components.LivePlayerModal
import com.pilgrimscan.ui.theme.CardBorder
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.ErrorCrimson
import com.pilgrimscan.ui.theme.InputBackground
import com.pilgrimscan.ui.theme.ObsidianBackground
import com.pilgrimscan.ui.theme.PilgrimEmerald
import com.pilgrimscan.ui.theme.TextPrimary
import com.pilgrimscan.ui.theme.TextSecondary

@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel,
    credentialVault: CredentialVault,
    rtspUriResolver: RtspUriResolver = RtspUriResolver()
) {
    val state by viewModel.uiState.collectAsState()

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

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.handleIntent(ScannerUiIntent.UpdateSearchQuery(it)) },
                placeholder = { Text(stringResource(R.string.search_placeholder), color = TextSecondary) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = CyberCyan,
                    unfocusedBorderColor = CardBorder,
                    focusedContainerColor = InputBackground,
                    unfocusedContainerColor = InputBackground
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            VendorFilterRow(
                selectedVendor = state.selectedVendorFilter,
                onSelectVendor = { viewModel.handleIntent(ScannerUiIntent.FilterByVendor(it)) }
            )

            Spacer(modifier = Modifier.height(12.dp))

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

    state.selectedDeviceForAiming?.let { device ->
        val creds = credentialVault.getCredentials(device.ipAddress)
        val rtspUri = rtspUriResolver.resolveSubStreamUri(device, creds)
        LivePlayerModal(
            rtspUri = rtspUri,
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissAiming) }
        )
    }

    state.selectedDeviceForAuth?.let { device ->
        val creds = credentialVault.getCredentials(device.ipAddress)
        AuthDialog(
            host = device.ipAddress,
            initialUser = creds.username,
            initialPass = creds.password,
            onSave = { u, p -> viewModel.handleIntent(ScannerUiIntent.SaveCredentials(device.ipAddress, u, p)) },
            onDismiss = { viewModel.handleIntent(ScannerUiIntent.DismissAuth) }
        )
    }
}

@Composable
private fun HeaderBar(
    isScanning: Boolean,
    cidr: String?,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = stringResource(R.string.scan_title),
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            if (cidr != null) {
                Text(text = cidr, color = CyberCyan, fontSize = 12.sp)
            }
        }

        Button(
            onClick = if (isScanning) onStopScan else onStartScan,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isScanning) ErrorCrimson else PilgrimEmerald
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = if (isScanning) stringResource(R.string.scan_stop) else stringResource(R.string.scan_start),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun VendorFilterRow(
    selectedVendor: CameraVendor?,
    onSelectVendor: (CameraVendor?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = selectedVendor == null,
                onClick = { onSelectVendor(null) },
                label = { Text(stringResource(R.string.filter_all)) },
                colors = filterChipColors()
            )
        }
        items(CameraVendor.entries) { vendor ->
            if (vendor != CameraVendor.UNKNOWN) {
                FilterChip(
                    selected = selectedVendor == vendor,
                    onClick = { onSelectVendor(if (selectedVendor == vendor) null else vendor) },
                    label = { Text(vendor.displayName) },
                    colors = filterChipColors()
                )
            }
        }
    }
}

@Composable
private fun filterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = CyberCyan.copy(alpha = 0.2f),
    selectedLabelColor = CyberCyan,
    containerColor = InputBackground,
    labelColor = TextSecondary
)
