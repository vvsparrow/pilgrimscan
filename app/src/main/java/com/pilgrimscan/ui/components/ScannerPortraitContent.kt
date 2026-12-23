package com.pilgrimscan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import coil3.ImageLoader
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.ui.model.ScannerUiState
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun ScannerPortraitContent(
    state: ScannerUiState,
    hasScanned: Boolean,
    authEvaluator: AuthStatusEvaluator,
    imageLoader: ImageLoader,
    onToggleScan: () -> Unit,
    onBatchCloudClick: () -> Unit,
    onExportClick: () -> Unit,
    onSiteMasterClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterClick: () -> Unit,
    onLiveClick: (DiscoveredDevice) -> Unit,
    onMenuClick: (DiscoveredDevice) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(PilgrimVoidBg)) {
        HeaderBar(
            isScanning = state.isScanning,
            isSiteMasterActive =
                state.siteMasterProfile.isEnabled &&
                    state.siteMasterProfile.password.isNotBlank(),
            isCloudActive = state.isCloudAuthenticated || !state.claimToken.isNullOrBlank(),
            onToggleScan = onToggleScan,
            onBatchCloudClick = onBatchCloudClick,
            onExportClick = onExportClick,
            onSiteMasterClick = onSiteMasterClick,
        )

        ScannerSearchBar(
            query = state.searchQuery,
            cidr = state.localSubnetCidr,
            hasActiveFilter = state.selectedVendorFilter != null,
            onQueryChange = onQueryChange,
            onFilterClick = onFilterClick,
        )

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
            PortraitCameraGrid(
                devices = state.filteredDevices,
                credentialsRevision = state.credentialsRevision,
                authStatuses = state.authStatuses,
                snapshotUrls = state.snapshotUrls,
                authEvaluator = authEvaluator,
                imageLoader = imageLoader,
                onLiveClick = onLiveClick,
                onMenuClick = onMenuClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
