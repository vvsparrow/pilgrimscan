package com.pilgrimscan.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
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
import com.pilgrimscan.feat.media.rtsp.PlayerState
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimStatusAlert
import com.pilgrimscan.ui.theme.PilgrimSurface
import com.pilgrimscan.ui.theme.PilgrimTextWhite
import com.pilgrimscan.ui.theme.PilgrimVoidBg

@OptIn(UnstableApi::class)
@Composable
fun LivePlayerModal(
    rtspUri: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val playerManager = remember { LiveRtspPlayerManager(context) }
    val playerState by playerManager.playerState.collectAsState()
    val lastError by playerManager.lastError.collectAsState()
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
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PilgrimVoidBg)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { isFillMode = !isFillMode },
                    )
                },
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
                            ViewGroup.LayoutParams.MATCH_PARENT,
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
                modifier = Modifier.fillMaxSize(),
            )

            OpticalGridOverlay(
                modifier = Modifier.fillMaxSize(),
                gridColor = CyberCyan.copy(alpha = 0.45f),
            )

            if (playerState == PlayerState.BUFFERING) {
                CircularProgressIndicator(
                    color = CyberCyan,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            if (playerState == PlayerState.ERROR && !lastError.isNullOrBlank()) {
                Text(
                    text = lastError.orEmpty(),
                    color = PilgrimStatusAlert,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .background(PilgrimSurface.copy(alpha = 0.9f), RoundedCornerShape(8.dp))
                        .border(BorderStroke(1.dp, PilgrimStatusAlert), RoundedCornerShape(8.dp))
                        .padding(12.dp),
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { isFillMode = !isFillMode },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PilgrimVoidBg.copy(alpha = 0.75f),
                        contentColor = CyberCyan,
                    ),
                ) {
                    Text(
                        text = stringResource(
                            if (isFillMode) R.string.player_mode_fit else R.string.player_mode_fill,
                        ),
                        fontSize = 13.sp,
                    )
                }

                OutlinedButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PilgrimVoidBg.copy(alpha = 0.75f),
                        contentColor = PilgrimTextWhite,
                    ),
                ) {
                    Text(text = stringResource(R.string.close), fontSize = 13.sp)
                }
            }
        }
    }
}
