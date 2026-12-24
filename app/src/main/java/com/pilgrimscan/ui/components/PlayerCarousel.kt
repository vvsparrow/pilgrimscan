package com.pilgrimscan.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.media.rtsp.LiveRtspPlayerManager
import com.pilgrimscan.feat.media.rtsp.PlayerState
import com.pilgrimscan.feat.media.rtsp.RtspThumbnailStore
import com.pilgrimscan.feat.media.rtsp.RtspUriResolver
import kotlinx.coroutines.delay

@Composable
fun PlayerCarousel(
    pagerState: PagerState,
    pagerDevices: List<DiscoveredDevice>,
    credentialVault: CredentialVault,
    rtspUriResolver: RtspUriResolver,
    credentialsRevision: Long,
    retryTick: Int,
    isMuted: Boolean,
    isFillMode: Boolean,
    showReticle: Boolean,
    onRetry: () -> Unit,
    onOpenAuth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HorizontalPager(
        state = pagerState,
        modifier = modifier.background(Color.Black),
    ) { pageIndex ->
        val pageDevice = pagerDevices[pageIndex]
        if (pageIndex == pagerState.settledPage) {
            val creds =
                remember(pageDevice.macAddress, pageDevice.ipAddress, credentialsRevision) {
                    credentialVault.getCredentials(pageDevice.macAddress, pageDevice.ipAddress)
                }
            val rtspUri =
                remember(pageDevice, creds) {
                    rtspUriResolver.resolveSubStreamUri(pageDevice, creds)
                }
            ActiveRtspPage(
                macAddress = pageDevice.macAddress,
                rtspUri = rtspUri,
                retryTick = retryTick,
                isMuted = isMuted,
                isFillMode = isFillMode,
                showReticle = showReticle,
                onRetry = onRetry,
                onOpenAuth = onOpenAuth,
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black))
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ActiveRtspPage(
    macAddress: String,
    rtspUri: String,
    retryTick: Int,
    isMuted: Boolean,
    isFillMode: Boolean,
    showReticle: Boolean,
    onRetry: () -> Unit,
    onOpenAuth: () -> Unit,
) {
    val context = LocalContext.current
    val playerManager = remember { LiveRtspPlayerManager(context) }
    val playerState by playerManager.playerState.collectAsState()
    val lastError by playerManager.lastError.collectAsState()
    val hasRenderedFrame by playerManager.hasRenderedFrame.collectAsState()
    var showBufferingPill by remember { mutableStateOf(true) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    LaunchedEffect(rtspUri, retryTick) {
        playerManager.play(rtspUri)
    }

    LaunchedEffect(isMuted) {
        playerManager.setMuted(isMuted)
    }

    LaunchedEffect(rtspUri, hasRenderedFrame, playerViewRef) {
        val view = playerViewRef
        if (hasRenderedFrame && view != null) {
            delay(300L)
            RtspThumbnailStore.captureFromPlayerView(context, macAddress, view)
        }
    }

    LaunchedEffect(playerState, hasRenderedFrame) {
        if (playerState == PlayerState.BUFFERING) {
            if (!hasRenderedFrame) {
                showBufferingPill = true
            } else {
                delay(2000L)
                showBufferingPill = true
            }
        } else {
            showBufferingPill = false
        }
    }

    DisposableEffect(Unit) {
        onDispose { playerManager.release() }
    }

    val effectivePillState =
        when {
            playerState == PlayerState.ERROR -> PlayerState.ERROR
            showBufferingPill && playerState == PlayerState.BUFFERING -> PlayerState.BUFFERING
            else -> PlayerState.READY
        }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = playerManager.getPlayer()
                    resizeMode =
                        if (isFillMode) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams =
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                }.also { playerViewRef = it }
            },
            update = { playerView ->
                playerViewRef = playerView
                playerView.resizeMode =
                    if (isFillMode) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (showReticle) {
            OpticalReticleOverlay(modifier = Modifier.fillMaxSize())
        }

        PlayerStatusPill(
            playerState = effectivePillState,
            lastError = lastError,
            onRetry = onRetry,
            onOpenAuth = onOpenAuth,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
