package com.pilgrimscan.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimStatusGreen
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraActionSheet(
    device: DiscoveredDevice,
    authStatus: CameraAuthStatus,
    onLiveClick: () -> Unit,
    onAuthClick: () -> Unit,
    onProvisionClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PilgrimSurface,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatDeviceHudTitle(device),
                        color = PilgrimTextWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${device.ipAddress}:${device.httpPort}",
                        color = PilgrimTextSec,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = formatMacAddress(device.macAddress),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                CameraAuthBadge(
                    authStatus = authStatus,
                    onClick = {
                        onDismiss()
                        onAuthClick()
                    },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = PilgrimBorder)
            Spacer(modifier = Modifier.height(8.dp))

            SheetActionItem(
                iconRes = R.drawable.ic_scan_play,
                label = stringResource(R.string.live_title),
                accent = CyberCyan,
                onClick = {
                    onDismiss()
                    onLiveClick()
                },
            )
            SheetActionItem(
                iconRes = R.drawable.ic_key,
                label = stringResource(R.string.credentials_title),
                accent = PilgrimTextWhite,
                onClick = {
                    onDismiss()
                    onAuthClick()
                },
            )
            SheetActionItem(
                iconRes = R.drawable.ic_share,
                label = stringResource(R.string.provision_stream),
                accent = PilgrimStatusGreen,
                onClick = {
                    onDismiss()
                    onProvisionClick()
                },
            )
        }
    }
}

@Composable
private fun SheetActionItem(
    iconRes: Int,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = PilgrimTextWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
