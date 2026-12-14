package com.pilgrimscan.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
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
    var isFillMode by remember { mutableStateOf(false) }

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
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBackground)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { isFillMode = !isFillMode }
                    )
                }
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = playerManager.getPlayer()
                        resizeMode = if (isFillMode) {
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        } else {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { playerView ->
                    playerView.resizeMode = if (isFillMode) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            OpticalGridOverlay(
                modifier = Modifier.fillMaxSize(),
                gridColor = CyberCyan.copy(alpha = 0.45f)
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { isFillMode = !isFillMode },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground.copy(alpha = 0.75f),
                        contentColor = CyberCyan
                    )
                ) {
                    Text(
                        text = stringResource(
                            if (isFillMode) R.string.player_mode_fit else R.string.player_mode_fill
                        ),
                        fontSize = 13.sp
                    )
                }

                OutlinedButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianBackground.copy(alpha = 0.75f),
                        contentColor = TextPrimary
                    )
                ) {
                    Text(text = stringResource(R.string.close), fontSize = 13.sp)
                }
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

        drawLine(gridColor, Offset(centerX - crosshairSize, centerY), Offset(centerX + crosshairSize, centerY), strokeWidth = 1.5f)
        drawLine(gridColor, Offset(centerX, centerY - crosshairSize), Offset(centerX, centerY + crosshairSize), strokeWidth = 1.5f)
    }
}
