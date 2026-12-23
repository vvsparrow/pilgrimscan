package com.pilgrimscan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimCardCanvas
import com.pilgrimscan.ui.theme.PilgrimTextMuted
import com.pilgrimscan.ui.theme.PilgrimTextSec

@Composable
fun CameraSnapshotPlaceholder(
    device: DiscoveredDevice,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(PilgrimCardCanvas),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = device.vendor.displayName,
            color = PilgrimTextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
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
