package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pilgrimscan.R
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimDotLive
import com.pilgrimscan.ui.theme.PilgrimHeaderBorder
import com.pilgrimscan.ui.theme.PilgrimInputBg
import com.pilgrimscan.ui.theme.PilgrimStatusAlert
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun HeaderBar(
    isScanning: Boolean,
    isSiteMasterActive: Boolean,
    isCloudActive: Boolean,
    onToggleScan: () -> Unit,
    onBatchCloudClick: () -> Unit,
    onExportClick: () -> Unit,
    onSiteMasterClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(PilgrimVoidBg.copy(alpha = 0.92f))
                .statusBarsPadding(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.logo_pilgrim_scan_white),
                contentDescription = stringResource(R.string.scan_title),
                contentScale = ContentScale.FillHeight,
                modifier = Modifier.height(26.dp),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HeaderActionSquare(
                    iconRes = if (isScanning) R.drawable.ic_scan_stop else R.drawable.ic_scan_play,
                    contentDescription = stringResource(if (isScanning) R.string.scan_stop else R.string.scan_start),
                    iconTint = if (isScanning) PilgrimStatusAlert else PilgrimTextWhite,
                    borderColor = if (isScanning) PilgrimStatusAlert.copy(alpha = 0.55f) else PilgrimHeaderBorder,
                    showIndicatorDot = false,
                    onClick = onToggleScan,
                )

                HeaderActionSquare(
                    iconRes = R.drawable.ic_cloud_upload,
                    contentDescription = stringResource(R.string.batch_cloud_title),
                    iconTint = PilgrimTextWhite,
                    borderColor = if (isCloudActive) PilgrimDotLive.copy(alpha = 0.45f) else PilgrimHeaderBorder,
                    showIndicatorDot = isCloudActive,
                    onClick = onBatchCloudClick,
                )

                HeaderActionSquare(
                    iconRes = R.drawable.ic_share,
                    contentDescription = stringResource(R.string.export_title),
                    iconTint = PilgrimTextWhite,
                    borderColor = PilgrimHeaderBorder,
                    showIndicatorDot = false,
                    onClick = onExportClick,
                )

                HeaderActionSquare(
                    iconRes = R.drawable.ic_key,
                    contentDescription = stringResource(R.string.site_master_title),
                    iconTint = PilgrimTextWhite,
                    borderColor = if (isSiteMasterActive) PilgrimDotLive.copy(alpha = 0.45f) else PilgrimHeaderBorder,
                    showIndicatorDot = isSiteMasterActive,
                    onClick = onSiteMasterClick,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = PilgrimBorder)
    }
}

@Composable
private fun HeaderActionSquare(
    iconRes: Int,
    contentDescription: String,
    iconTint: Color,
    borderColor: Color,
    showIndicatorDot: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier.size(36.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(PilgrimInputBg)
                    .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(9.dp))
                    .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
        }
        if (showIndicatorDot) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 2.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(PilgrimDotLive),
            )
        }
    }
}
