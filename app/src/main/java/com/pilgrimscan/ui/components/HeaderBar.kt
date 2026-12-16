package com.pilgrimscan.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.ui.theme.*

@Composable
fun HeaderBar(
    isScanning: Boolean,
    cidr: String?,
    isSiteMasterActive: Boolean,
    onSiteMasterClick: () -> Unit,
    onExportClick: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(36.dp)
            )
            Column {
                Text(
                    text = stringResource(R.string.scan_title),
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                if (cidr != null) {
                    Text(text = cidr, color = CyberCyan, fontSize = 12.sp)
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onExportClick,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(InputBackground)
                    .border(1.dp, CardBorder, RoundedCornerShape(8.dp))
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_share),
                    contentDescription = stringResource(R.string.export_title),
                    tint = CyberCyan,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onSiteMasterClick,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSiteMasterActive) PilgrimEmerald.copy(alpha = 0.15f) else InputBackground)
                    .border(1.dp, if (isSiteMasterActive) PilgrimEmerald else CardBorder, RoundedCornerShape(8.dp))
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_key),
                    contentDescription = stringResource(R.string.site_master_title),
                    tint = if (isSiteMasterActive) PilgrimEmerald else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Button(
                onClick = if (isScanning) onStopScan else onStartScan,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isScanning) ErrorCrimson else PilgrimEmerald
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(44.dp)
            ) {
                Text(
                    text = if (isScanning) stringResource(R.string.scan_stop) else stringResource(R.string.scan_start),
                    fontWeight = FontWeight.Bold,
                    color = ObsidianBackground
                )
            }
        }
    }
}
