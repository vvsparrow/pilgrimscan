package com.pilgrimscan.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PilgrimDarkColorScheme =
    darkColorScheme(
        primary = PilgrimTextWhite,
        onPrimary = PilgrimVoidBg,
        primaryContainer = PilgrimBorder,
        onPrimaryContainer = PilgrimTextWhite,
        secondary = PilgrimBorderHover,
        onSecondary = PilgrimTextWhite,
        background = PilgrimVoidBg,
        onBackground = PilgrimTextWhite,
        surface = PilgrimSurface,
        onSurface = PilgrimTextWhite,
        surfaceVariant = PilgrimBorder,
        onSurfaceVariant = PilgrimTextSec,
        outline = PilgrimBorder,
        outlineVariant = PilgrimBorderHover,
        error = PilgrimStatusAlert,
        onError = Color.White,
    )

@Composable
fun PilgrimScanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PilgrimDarkColorScheme,
        content = content,
    )
}
