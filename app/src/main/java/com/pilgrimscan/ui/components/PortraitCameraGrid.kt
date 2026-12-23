package com.pilgrimscan.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice

@Composable
fun PortraitCameraGrid(
    devices: List<DiscoveredDevice>,
    credentialsRevision: Long,
    authStatuses: Map<String, CameraAuthStatus>,
    snapshotUrls: Map<String, String?>,
    authEvaluator: AuthStatusEvaluator,
    imageLoader: ImageLoader,
    onLiveClick: (DiscoveredDevice) -> Unit,
    onMenuClick: (DiscoveredDevice) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.navigationBarsPadding(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(start = 2.dp, end = 2.dp, bottom = 16.dp),
    ) {
        items(devices, key = { it.macAddress }) { device ->
            CameraGridCard(
                device = device,
                authStatus = authStatuses[device.macAddress] ?: authEvaluator.evaluate(device),
                snapshotUrl = snapshotUrls[device.macAddress],
                imageLoader = imageLoader,
                credentialsRevision = credentialsRevision,
                onLiveClick = { onLiveClick(device) },
                onMenuClick = { onMenuClick(device) },
            )
        }
    }
}
