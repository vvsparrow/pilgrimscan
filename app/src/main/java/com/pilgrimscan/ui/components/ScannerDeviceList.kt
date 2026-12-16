package com.pilgrimscan.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.media.snapshot.SnapshotUriResolver

@Composable
fun ScannerDeviceList(
    devices: List<DiscoveredDevice>,
    credentialsRevision: Long,
    authEvaluator: AuthStatusEvaluator,
    snapshotUriResolver: SnapshotUriResolver,
    onAimingClick: (DiscoveredDevice) -> Unit,
    onAuthClick: (DiscoveredDevice) -> Unit,
    modifier: Modifier = Modifier
) {
    key(credentialsRevision) {
        LazyColumn(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(devices, key = { it.macAddress }) { device ->
                CameraCard(
                    device = device,
                    authStatus = authEvaluator.evaluate(device),
                    snapshotUrl = snapshotUriResolver.resolvePrimarySnapshotUrl(device),
                    onAimingClick = { onAimingClick(device) },
                    onAuthClick = { onAuthClick(device) }
                )
            }
        }
    }
}
