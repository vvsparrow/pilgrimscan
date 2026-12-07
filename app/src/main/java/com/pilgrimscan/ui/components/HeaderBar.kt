package com.pilgrimscan.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.ErrorCrimson
import com.pilgrimscan.ui.theme.PilgrimEmerald
import com.pilgrimscan.ui.theme.TextPrimary

@Composable
fun HeaderBar(
    isScanning: Boolean,
    cidr: String?,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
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

        Button(
            onClick = if (isScanning) onStopScan else onStartScan,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isScanning) ErrorCrimson else PilgrimEmerald
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = if (isScanning) stringResource(R.string.scan_stop) else stringResource(R.string.scan_start),
                fontWeight = FontWeight.Bold
            )
        }
    }
}
