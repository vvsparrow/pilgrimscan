package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.ImageLoader
import com.pilgrimscan.feat.cloud.batch.BatchSummary
import com.pilgrimscan.feat.cloud.model.CloudDevice
import com.pilgrimscan.feat.cloud.qr.QrScannerClient
import com.pilgrimscan.feat.ui.model.BatchOnboardingTab
import com.pilgrimscan.feat.ui.model.ScannerUiState
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimSurface

@Composable
fun BatchWizardModal(
    state: ScannerUiState,
    imageLoader: ImageLoader,
    qrScannerClient: QrScannerClient,
    onOpenAuth: () -> Unit,
    onLogout: () -> Unit,
    onClaimTokenChange: (String?) -> Unit,
    onSelectTab: (BatchOnboardingTab) -> Unit,
    onNameChange: (String, String) -> Unit,
    onLoadSlots: () -> Unit,
    onAutoMatch: () -> Unit,
    onAssignSlot: (String, CloudDevice) -> Unit,
    onUnassignSlot: (String) -> Unit,
    onStartAutoSync: () -> Unit,
    onStartMapped: () -> Unit,
    onRetryFailed: () -> Unit,
    onDismiss: () -> Unit,
) {
    val devices = state.filteredDevices
    val summary = BatchSummary.from(state.batchProgress.values)
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.92f).dp

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = PilgrimSurface),
            border = BorderStroke(1.dp, PilgrimBorder),
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = maxDialogHeight),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "batch_header") {
                    BatchWizardHeader(
                        isCloudAuthenticated = state.isCloudAuthenticated,
                        claimToken = state.claimToken,
                        selectedTab = state.batchTab,
                        qrScannerClient = qrScannerClient,
                        onOpenAuth = onOpenAuth,
                        onLogout = onLogout,
                        onClaimTokenChange = onClaimTokenChange,
                        onSelectTab = onSelectTab,
                    )
                }

                item(key = "batch_toolbar") {
                    if (state.batchTab == BatchOnboardingTab.VISUAL_MAP) {
                        BatchSlotToolbar(
                            slotsCount = state.pendingCloudSlots.size,
                            isLoading = state.isLoadingPendingSlots,
                            errorMessage = state.cloudSlotsError,
                            onLoadSlots = onLoadSlots,
                            onAutoMatch = onAutoMatch,
                        )
                    } else {
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }

                items(devices, key = { it.macAddress }) { device ->
                    BatchCameraRow(
                        device = device,
                        tab = state.batchTab,
                        customName = state.batchCustomNames[device.macAddress].orEmpty(),
                        snapshotUrl = state.snapshotUrls[device.macAddress],
                        credentialsRevision = state.credentialsRevision,
                        imageLoader = imageLoader,
                        progress = state.batchProgress[device.macAddress],
                        assignedSlot = state.slotMappingState.assignments[device.macAddress],
                        availableSlots = state.slotMappingState.availableSlots,
                        onNameChange = { onNameChange(device.macAddress, it) },
                        onAssignSlot = { onAssignSlot(device.macAddress, it) },
                        onUnassignSlot = { onUnassignSlot(device.macAddress) },
                    )
                }

                item(key = "batch_footer") {
                    BatchWizardFooter(
                        summary = summary,
                        tab = state.batchTab,
                        autoCount = devices.size,
                        mappedCount = state.slotMappingState.pairedEntries().size,
                        isRunning = state.isBatchRunning,
                        hasAuthOrClaim = state.isCloudAuthenticated || !state.claimToken.isNullOrBlank(),
                        onStartAutoSync = onStartAutoSync,
                        onStartMapped = onStartMapped,
                        onRetryFailed = onRetryFailed,
                        onDismiss = onDismiss,
                    )
                }
            }
        }
    }
}
