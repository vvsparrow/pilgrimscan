package com.pilgrimscan.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilgrimscan.R
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimBorder
import com.pilgrimscan.ui.theme.PilgrimTextSec
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.sin

@Composable
fun ScannerEmptyState(
    isScanning: Boolean,
    cidr: String?,
    modifier: Modifier = Modifier,
) {
    val targetSubnet = cidr ?: stringResource(R.string.default_subnet_label)
    val title = if (isScanning) {
        stringResource(R.string.empty_scanning_title)
    } else {
        stringResource(R.string.empty_no_cameras_title)
    }
    val subtitle = if (isScanning) {
        stringResource(R.string.empty_scanning_subtitle, targetSubnet)
    } else {
        stringResource(R.string.empty_no_cameras_subtitle, targetSubnet)
    }

    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isScanning) {
        if (isScanning) {
            val startTime = System.currentTimeMillis()
            while (isActive) {
                val elapsed = System.currentTimeMillis() - startTime
                progress = (elapsed % 1800L) / 1800f
                delay(16L)
            }
        } else {
            progress = 0f
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(160.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(160.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.minDimension / 2f

                drawCircle(
                    color = PilgrimBorder,
                    radius = maxRadius * 0.35f,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = PilgrimBorder,
                    radius = maxRadius * 0.7f,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = PilgrimBorder,
                    radius = maxRadius,
                    style = Stroke(width = 1.dp.toPx()),
                )

                drawLine(
                    color = PilgrimBorder.copy(alpha = 0.4f),
                    start = Offset(center.x - maxRadius, center.y),
                    end = Offset(center.x + maxRadius, center.y),
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    color = PilgrimBorder.copy(alpha = 0.4f),
                    start = Offset(center.x, center.y - maxRadius),
                    end = Offset(center.x, center.y + maxRadius),
                    strokeWidth = 1.dp.toPx(),
                )

                if (isScanning) {
                    val p1 = progress
                    val radius1 = maxRadius * (0.15f + 0.85f * p1)
                    val alpha1 = (1f - p1).coerceIn(0f, 1f) * 0.85f
                    drawCircle(
                        color = CyberCyan.copy(alpha = alpha1),
                        radius = radius1,
                        style = Stroke(width = 2.5.dp.toPx()),
                    )

                    val p2 = (progress + 0.5f) % 1f
                    val radius2 = maxRadius * (0.15f + 0.85f * p2)
                    val alpha2 = (1f - p2).coerceIn(0f, 1f) * 0.85f
                    drawCircle(
                        color = CyberCyan.copy(alpha = alpha2),
                        radius = radius2,
                        style = Stroke(width = 2.5.dp.toPx()),
                    )

                    val pulseFactor = ((sin(progress * 2.0 * Math.PI) + 1.0) / 2.0).toFloat()
                    val centerRadius = (5.dp + 2.5.dp * pulseFactor).toPx()
                    drawCircle(
                        color = CyberCyan.copy(alpha = 0.25f * pulseFactor),
                        radius = centerRadius * 2.2f,
                    )
                    drawCircle(
                        color = CyberCyan,
                        radius = centerRadius,
                    )
                } else {
                    drawCircle(
                        color = PilgrimTextSec.copy(alpha = 0.5f),
                        radius = 5.dp.toPx(),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = title,
            color = PilgrimTextWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = subtitle,
            color = PilgrimTextSec,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp,
        )
    }
}
