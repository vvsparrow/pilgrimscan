package com.pilgrimscan.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimDotLive
import com.pilgrimscan.ui.theme.PilgrimDotOffline
import com.pilgrimscan.ui.theme.PilgrimStatusAlert
import com.pilgrimscan.ui.theme.PilgrimStatusWarning

fun chunkDevicesForWall(
    devices: List<DiscoveredDevice>,
    pageSize: Int = 4,
): List<List<DiscoveredDevice>> {
    if (devices.isEmpty() || pageSize <= 0) return emptyList()
    return devices.chunked(pageSize)
}

fun resolvePlayerPageIndex(
    devices: List<DiscoveredDevice>,
    target: DiscoveredDevice,
): Int {
    val index = devices.indexOfFirst { it.macAddress.equals(target.macAddress, ignoreCase = true) }
    return if (index >= 0) index else 0
}

fun formatDeviceHudTitle(device: DiscoveredDevice): String = device.model.ifBlank { device.vendor.displayName }

fun formatMacTail(mac: String): String {
    val clean = mac.trim()
    val tailLen = if (clean.contains(":") && clean.length >= 5) 5 else 4
    return if (clean.length >= tailLen) clean.takeLast(tailLen) else clean
}

fun authDotColor(status: CameraAuthStatus): Color =
    when (status) {
        CameraAuthStatus.AUTHORIZED -> PilgrimDotLive
        CameraAuthStatus.FACTORY_DEFAULT -> PilgrimStatusWarning
        CameraAuthStatus.UNAUTHORIZED -> PilgrimStatusAlert
        CameraAuthStatus.CHECKING -> CyberCyan
        CameraAuthStatus.SAVED_UNVERIFIED -> PilgrimDotOffline
    }

@Composable
fun SystemBarsVisibilityEffect(hideBars: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    DisposableEffect(context, view, hideBars) {
        val window = context.findActivityWindow()
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (controller != null && hideBars) {
            view.post {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (controller != null && hideBars) {
                view.post {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
    }
}

private tailrec fun Context.findActivityWindow(): Window? =
    when (this) {
        is Activity -> window
        is ContextWrapper -> baseContext.findActivityWindow()
        else -> null
    }
