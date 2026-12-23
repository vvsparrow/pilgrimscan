package com.pilgrimscan.ui.components

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.media.rtsp.LiveRtspPlayerManager
import com.pilgrimscan.feat.media.rtsp.RtspUriResolver
import kotlinx.coroutines.delay

@Composable
fun LivePlayerModal(
    devices: List<DiscoveredDevice>,
    initialDevice: DiscoveredDevice,
    credentialVault: CredentialVault,
    rtspUriResolver: RtspUriResolver,
    authStatuses: Map<String, CameraAuthStatus>,
    authEvaluator: AuthStatusEvaluator,
    credentialsRevision: Long,
    pauseHudTimer: Boolean,
    onOpenAuth: (DiscoveredDevice) -> Unit,
    onOpenProvision: (DiscoveredDevice) -> Unit,
    onDismiss: () -> Unit,
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val pagerDevices = remember(devices, initialDevice) { if (devices.isNotEmpty()) devices else listOf(initialDevice) }
    val initialPage = remember(initialDevice.macAddress, pagerDevices) { resolvePlayerPageIndex(pagerDevices, initialDevice) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pagerDevices.size })
    val activeDevice = pagerDevices.getOrNull(pagerState.currentPage) ?: initialDevice
    val activeAuthStatus = authStatuses[activeDevice.macAddress] ?: authEvaluator.evaluate(activeDevice)

    var isMuted by remember { mutableStateOf(LiveRtspPlayerManager.DEFAULT_MUTED) }
    var showReticle by remember { mutableStateOf(false) }
    var isFillMode by remember { mutableStateOf(false) }
    var isMenuOpen by remember { mutableStateOf(false) }
    var hudVisible by remember { mutableStateOf(true) }
    var hudResetTick by remember { mutableIntStateOf(0) }
    var retryTick by remember { mutableIntStateOf(0) }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(isLandscape, pagerState.currentPage) {
        hudVisible = true
        hudResetTick++
    }

    LaunchedEffect(isLandscape, hudVisible, hudResetTick, isMenuOpen, pauseHudTimer) {
        if (isLandscape && hudVisible && !isMenuOpen && !pauseHudTimer) {
            delay(3000L)
            hudVisible = false
        }
    }

    SystemBarsVisibilityEffect(hideBars = isLandscape)

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        PlayerViewportScaffold(
            isLandscape = isLandscape,
            hudVisible = hudVisible,
            pagerState = pagerState,
            pagerDevices = pagerDevices,
            activeDevice = activeDevice,
            activeAuthStatus = activeAuthStatus,
            credentialVault = credentialVault,
            rtspUriResolver = rtspUriResolver,
            credentialsRevision = credentialsRevision,
            retryTick = retryTick,
            isMuted = isMuted,
            showReticle = showReticle,
            isFillMode = isFillMode,
            isMenuOpen = isMenuOpen,
            onToggleHud = {
                hudVisible = !hudVisible
                if (hudVisible) hudResetTick++
            },
            onToggleMute = {
                isMuted = !isMuted
                hudResetTick++
            },
            onToggleScale = {
                isFillMode = !isFillMode
                hudResetTick++
            },
            onToggleReticle = {
                showReticle = !showReticle
                hudResetTick++
            },
            onMenuOpenChange = { isMenuOpen = it },
            onRetry = { retryTick++ },
            onOpenAuth = onOpenAuth,
            onOpenProvision = onOpenProvision,
            onDismiss = onDismiss,
        )
    }
}
