package com.pilgrimscan.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@Composable
fun CameraSnapshotPlaceholder(
    device: DiscoveredDevice,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PilgrimVoidBg),
        contentAlignment = Alignment.Center,
    ) {
        ReticleOverlay(
            modifier = Modifier.fillMaxSize(),
            color = CyberCyan.copy(alpha = 0.20f),
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = device.vendor.displayName,
                color = PilgrimTextWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.rtsp_live_stream),
                color = CyberCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.tap_to_view_stream),
                color = PilgrimTextSec,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
fun ReticleOverlay(
    modifier: Modifier = Modifier,
    color: Color = CyberCyan,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val reticleSize = 18f

        drawLine(color, Offset(24f, 24f), Offset(24f + reticleSize, 24f), strokeWidth = 2f)
        drawLine(color, Offset(24f, 24f), Offset(24f, 24f + reticleSize), strokeWidth = 2f)

        drawLine(color, Offset(w - 24f, 24f), Offset(w - 24f - reticleSize, 24f), strokeWidth = 2f)
        drawLine(color, Offset(w - 24f, 24f), Offset(w - 24f, 24f + reticleSize), strokeWidth = 2f)

        drawLine(color, Offset(24f, h - 24f), Offset(24f + reticleSize, h - 24f), strokeWidth = 2f)
        drawLine(color, Offset(24f, h - 24f), Offset(24f, h - 24f - reticleSize), strokeWidth = 2f)

        drawLine(color, Offset(w - 24f, h - 24f), Offset(w - 24f - reticleSize, h - 24f), strokeWidth = 2f)
        drawLine(color, Offset(w - 24f, h - 24f), Offset(w - 24f, h - 24f - reticleSize), strokeWidth = 2f)
    }
}

fun formatMacAddress(mac: String) = buildAnnotatedString {
    val highlightLength = if (mac.contains(":") && mac.length >= 5) 5 else 4
    if (mac.length >= highlightLength) {
        withStyle(SpanStyle(color = PilgrimTextSec)) {
            append(mac.dropLast(highlightLength))
        }
        withStyle(SpanStyle(color = CyberCyan, fontWeight = FontWeight.Bold)) {
            append(mac.takeLast(highlightLength))
        }
    } else {
        withStyle(SpanStyle(color = PilgrimTextSec)) {
            append(mac)
        }
    }
}
