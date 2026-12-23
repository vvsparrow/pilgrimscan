package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import com.pilgrimscan.R
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun CameraCard(
    device: DiscoveredDevice,
    authStatus: CameraAuthStatus,
    snapshotUrl: String?,
    imageLoader: ImageLoader,
    credentialsRevision: Long,
    onAimingClick: () -> Unit,
    onAuthClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PilgrimSurface),
        border = BorderStroke(1.dp, PilgrimBorder),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PilgrimVoidBg),
                contentAlignment = Alignment.Center,
            ) {
                var isSnapshotLoaded by remember(snapshotUrl, credentialsRevision) {
                    mutableStateOf(false)
                }

                if (!isSnapshotLoaded) {
                    CameraSnapshotPlaceholder(
                        device = device,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                if (!snapshotUrl.isNullOrBlank()) {
                    val context = LocalContext.current
                    val imageRequest =
                        remember(snapshotUrl, credentialsRevision) {
                            ImageRequest.Builder(context)
                                .data(snapshotUrl)
                                .memoryCacheKey("$snapshotUrl#$credentialsRevision")
                                .build()
                        }
                    AsyncImage(
                        model = imageRequest,
                        imageLoader = imageLoader,
                        contentDescription = device.model,
                        contentScale = ContentScale.Crop,
                        onState = { state ->
                            isSnapshotLoaded = state is AsyncImagePainter.State.Success
                        },
                        modifier = Modifier.matchParentSize(),
                    )
                }

                CameraAuthBadge(
                    authStatus = authStatus,
                    onClick = onAuthClick,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = device.model.ifBlank { device.vendor.displayName },
                    color = PilgrimTextWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${device.ipAddress}:${device.httpPort}",
                    color = CyberCyan,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = formatMacAddress(device.macAddress),
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = onAuthClick,
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PilgrimTextWhite),
                    border = BorderStroke(1.dp, PilgrimBorder),
                ) {
                    Text(text = stringResource(R.string.credentials_title), fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedButton(
                    onClick = onAimingClick,
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan),
                    border = BorderStroke(1.dp, CyberCyan),
                ) {
                    Text(text = stringResource(R.string.live_aiming_title), fontSize = 13.sp)
                }
            }
        }
    }
}
