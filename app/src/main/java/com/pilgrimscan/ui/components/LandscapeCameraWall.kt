package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.ui.theme.PilgrimHeaderBorder
import com.pilgrimscan.ui.theme.PilgrimTextWhite

@Composable
fun LandscapeCameraWall(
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
    SystemBarsVisibilityEffect(hideBars = true)

    val pages = remember(devices) { chunkDevicesForWall(devices, 4) }
    val pagerState = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black)
                .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { pageIndex ->
            val pageDevices = pages.getOrElse(pageIndex) { emptyList() }
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                for (rowIndex in 0..1) {
                    Row(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        for (colIndex in 0..1) {
                            val slotIndex = rowIndex * 2 + colIndex
                            val device = pageDevices.getOrNull(slotIndex)
                            if (device != null) {
                                CameraGridCard(
                                    device = device,
                                    authStatus = authStatuses[device.macAddress] ?: authEvaluator.evaluate(device),
                                    snapshotUrl = snapshotUrls[device.macAddress],
                                    imageLoader = imageLoader,
                                    credentialsRevision = credentialsRevision,
                                    onLiveClick = { onLiveClick(device) },
                                    onMenuClick = { onMenuClick(device) },
                                    fillContainer = true,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                    }
                }
            }
        }

        if (pages.size > 1) {
            Row(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x80000000))
                        .border(BorderStroke(1.dp, PilgrimHeaderBorder), RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pages.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier =
                            Modifier
                                .size(6.dp)
                                .graphicsLayer(
                                    scaleX = if (active) 1.25f else 1f,
                                    scaleY = if (active) 1.25f else 1f,
                                ).clip(CircleShape)
                                .background(if (active) PilgrimTextWhite else Color(0x59FFFFFF)),
                    )
                }
            }
        }
    }
}
