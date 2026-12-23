package com.pilgrimscan.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.media.rtsp.RtspUriResolver

@Composable
fun PlayerViewportScaffold(
    isLandscape: Boolean,
    hudVisible: Boolean,
    pagerState: PagerState,
    pagerDevices: List<DiscoveredDevice>,
    activeDevice: DiscoveredDevice,
    activeAuthStatus: CameraAuthStatus,
    credentialVault: CredentialVault,
    rtspUriResolver: RtspUriResolver,
    credentialsRevision: Long,
    retryTick: Int,
    isMuted: Boolean,
    showReticle: Boolean,
    isFillMode: Boolean,
    isMenuOpen: Boolean,
    onToggleHud: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleScale: () -> Unit,
    onToggleReticle: () -> Unit,
    onMenuOpenChange: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onOpenAuth: (DiscoveredDevice) -> Unit,
    onOpenProvision: (DiscoveredDevice) -> Unit,
    onDismiss: () -> Unit,
) {
    val tapModifier =
        Modifier.pointerInput(isLandscape) {
            detectTapGestures(
                onTap = { if (isLandscape) onToggleHud() },
                onDoubleTap = { onToggleScale() },
            )
        }

    if (isLandscape) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black).then(tapModifier)) {
            PlayerCarousel(
                pagerState = pagerState,
                pagerDevices = pagerDevices,
                credentialVault = credentialVault,
                rtspUriResolver = rtspUriResolver,
                credentialsRevision = credentialsRevision,
                retryTick = retryTick,
                isMuted = isMuted,
                isFillMode = isFillMode,
                showReticle = showReticle,
                onRetry = onRetry,
                onOpenAuth = { onOpenAuth(activeDevice) },
                modifier = Modifier.fillMaxSize(),
            )

            AnimatedVisibility(visible = hudVisible, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
                PlayerTopBar(
                    device = activeDevice,
                    authStatus = activeAuthStatus,
                    showReticle = showReticle,
                    isFillMode = isFillMode,
                    isMenuOpen = isMenuOpen,
                    onMenuOpenChange = onMenuOpenChange,
                    onToggleReticle = onToggleReticle,
                    onToggleScale = onToggleScale,
                    onOpenAuth = { onOpenAuth(activeDevice) },
                    onOpenProvision = { onOpenProvision(activeDevice) },
                    onDismiss = onDismiss,
                    modifier =
                        Modifier
                            .background(Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent)))
                            .displayCutoutPadding(),
                )
            }

            AnimatedVisibility(
                visible = hudVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomEnd).displayCutoutPadding().padding(end = 12.dp, bottom = 52.dp),
            ) {
                PlayerVideoControls(
                    isMuted = isMuted,
                    isFillMode = isFillMode,
                    onToggleMute = onToggleMute,
                    onToggleScale = onToggleScale,
                )
            }

            AnimatedVisibility(visible = hudVisible, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
                PlayerBottomActionStrip(
                    device = activeDevice,
                    onOpenAuth = { onOpenAuth(activeDevice) },
                    onOpenProvision = { onOpenProvision(activeDevice) },
                    modifier =
                        Modifier
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE0000000))))
                            .displayCutoutPadding(),
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding()) {
            PlayerTopBar(
                device = activeDevice,
                authStatus = activeAuthStatus,
                showReticle = showReticle,
                isFillMode = isFillMode,
                isMenuOpen = isMenuOpen,
                onMenuOpenChange = onMenuOpenChange,
                onToggleReticle = onToggleReticle,
                onToggleScale = onToggleScale,
                onOpenAuth = { onOpenAuth(activeDevice) },
                onOpenProvision = { onOpenProvision(activeDevice) },
                onDismiss = onDismiss,
            )
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).then(tapModifier)) {
                PlayerCarousel(
                    pagerState = pagerState,
                    pagerDevices = pagerDevices,
                    credentialVault = credentialVault,
                    rtspUriResolver = rtspUriResolver,
                    credentialsRevision = credentialsRevision,
                    retryTick = retryTick,
                    isMuted = isMuted,
                    isFillMode = isFillMode,
                    showReticle = showReticle,
                    onRetry = onRetry,
                    onOpenAuth = { onOpenAuth(activeDevice) },
                    modifier = Modifier.fillMaxSize(),
                )
                PlayerVideoControls(
                    isMuted = isMuted,
                    isFillMode = isFillMode,
                    onToggleMute = onToggleMute,
                    onToggleScale = onToggleScale,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                )
            }
            PlayerBottomActionStrip(
                device = activeDevice,
                onOpenAuth = { onOpenAuth(activeDevice) },
                onOpenProvision = { onOpenProvision(activeDevice) },
            )
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
