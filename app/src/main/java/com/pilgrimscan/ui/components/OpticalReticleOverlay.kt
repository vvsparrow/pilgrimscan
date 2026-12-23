package com.pilgrimscan.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun OpticalReticleOverlay(
    modifier: Modifier = Modifier,
    gridColor: Color = Color.White.copy(alpha = 0.28f),
) {
    Canvas(modifier = modifier) {
        val stroke = 1.dp.toPx()
        val width = size.width
        val height = size.height

        val x1 = width / 3f
        val x2 = width * 2f / 3f
        val y1 = height / 3f
        val y2 = height * 2f / 3f

        drawLine(gridColor, Offset(x1, 0f), Offset(x1, height), strokeWidth = stroke)
        drawLine(gridColor, Offset(x2, 0f), Offset(x2, height), strokeWidth = stroke)
        drawLine(gridColor, Offset(0f, y1), Offset(width, y1), strokeWidth = stroke)
        drawLine(gridColor, Offset(0f, y2), Offset(width, y2), strokeWidth = stroke)

        val centerX = width / 2f
        val centerY = height / 2f
        val crosshairSize = 18.dp.toPx()

        drawLine(
            gridColor.copy(alpha = 0.55f),
            Offset(centerX - crosshairSize, centerY),
            Offset(centerX + crosshairSize, centerY),
            strokeWidth = stroke,
        )
        drawLine(
            gridColor.copy(alpha = 0.55f),
            Offset(centerX, centerY - crosshairSize),
            Offset(centerX, centerY + crosshairSize),
            strokeWidth = stroke,
        )
    }
}
