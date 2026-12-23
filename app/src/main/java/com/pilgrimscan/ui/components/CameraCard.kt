package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.pilgrimscan.R
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimStatusAlert
import com.pilgrimscan.ui.theme.PilgrimStatusGreen
import com.pilgrimscan.ui.theme.PilgrimStatusWarning
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun CameraCard(
    device: DiscoveredDevice,
    authStatus: CameraAuthStatus,
    snapshotUrl: String?,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PilgrimVoidBg),
                contentAlignment = Alignment.Center,
            ) {
                if (!snapshotUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = snapshotUrl,
                        contentDescription = device.model,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                } else {
                    CameraSnapshotPlaceholder(
                        device = device,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                val (statusText, statusColor) = when (authStatus) {
                    CameraAuthStatus.AUTHORIZED ->
                        stringResource(R.string.auth_status_authorized) to PilgrimStatusGreen
                    CameraAuthStatus.FACTORY_DEFAULT ->
                        stringResource(R.string.auth_status_factory_default) to PilgrimStatusWarning
                    CameraAuthStatus.UNAUTHORIZED ->
                        stringResource(R.string.auth_status_unauthorized) to PilgrimStatusAlert
                    CameraAuthStatus.CHECKING ->
                        stringResource(R.string.auth_status_checking) to CyberCyan
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(statusColor.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                        .border(1.dp, statusColor.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onAuthClick)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(statusColor, CircleShape),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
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
