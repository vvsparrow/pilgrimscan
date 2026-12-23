package com.pilgrimscan.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice

@Composable
fun ScannerDeviceList(
    devices: List<DiscoveredDevice>,
    credentialsRevision: Long,
    authStatuses: Map<String, CameraAuthStatus>,
    snapshotUrls: Map<String, String?>,
    authEvaluator: AuthStatusEvaluator,
    imageLoader: ImageLoader,
    onAimingClick: (DiscoveredDevice) -> Unit,
    onAuthClick: (DiscoveredDevice) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        items(devices, key = { it.macAddress }) { device ->
            CameraCard(
                device = device,
                authStatus = authStatuses[device.macAddress] ?: authEvaluator.evaluate(device),
                snapshotUrl = snapshotUrls[device.macAddress],
                imageLoader = imageLoader,
                credentialsRevision = credentialsRevision,
                onAimingClick = { onAimingClick(device) },
                onAuthClick = { onAuthClick(device) },
            )
        }
    }
}
