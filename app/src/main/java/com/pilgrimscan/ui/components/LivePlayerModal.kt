package com.pilgrimscan.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.pilgrimscan.R
import com.pilgrimscan.feat.media.rtsp.LiveRtspPlayerManager
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.ObsidianBackground
import com.pilgrimscan.ui.theme.TextPrimary

@OptIn(UnstableApi::class)
@Composable
fun LivePlayerModal(
    rtspUri: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val playerManager = remember { LiveRtspPlayerManager(context) }

    LaunchedEffect(rtspUri) {
        playerManager.play(rtspUri)
    }

    DisposableEffect(Unit) {
        onDispose {
            playerManager.release()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBackground)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = playerManager.getPlayer()
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            OpticalGridOverlay(
                modifier = Modifier.fillMaxSize(),
                gridColor = CyberCyan.copy(alpha = 0.45f)
            )

            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(24.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ObsidianBackground.copy(alpha = 0.75f),
                    contentColor = TextPrimary
                )
            ) {
                Text(text = stringResource(R.string.close), fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun OpticalGridOverlay(
    modifier: Modifier = Modifier,
    gridColor: Color = CyberCyan
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val x1 = width / 3f
        val x2 = width * 2f / 3f
        val y1 = height / 3f
        val y2 = height * 2f / 3f

        drawLine(gridColor, Offset(x1, 0f), Offset(x1, height), strokeWidth = 1.5f)
        drawLine(gridColor, Offset(x2, 0f), Offset(x2, height), strokeWidth = 1.5f)
        drawLine(gridColor, Offset(0f, y1), Offset(width, y1), strokeWidth = 1.5f)
        drawLine(gridColor, Offset(0f, y2), Offset(width, y2), strokeWidth = 1.5f)

        val centerX = width / 2f
        val centerY = height / 2f
        val crosshairSize = 30f

        drawLine(gridColor, Offset(centerX - crosshairSize, centerY), Offset(centerX + crosshairSize, centerY), strokeWidth = 2f)
        drawLine(gridColor, Offset(centerX, centerY - crosshairSize), Offset(centerX, centerY + crosshairSize), strokeWidth = 2f)
    }
}
