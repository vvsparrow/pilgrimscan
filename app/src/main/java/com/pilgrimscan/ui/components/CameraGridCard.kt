package com.pilgrimscan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.media.rtsp.RtspThumbnailStore
import com.pilgrimscan.ui.theme.PilgrimCardCanvas
import com.pilgrimscan.ui.theme.PilgrimHeaderBorder

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CameraGridCard(
    device: DiscoveredDevice,
    authStatus: CameraAuthStatus,
    snapshotUrl: String?,
    imageLoader: ImageLoader,
    credentialsRevision: Long,
    onLiveClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillContainer: Boolean = false,
) {
    val sizeModifier =
        if (fillContainer) {
            Modifier.fillMaxSize()
        } else {
            Modifier.fillMaxWidth().aspectRatio(16f / 9f)
        }
    val shape = RoundedCornerShape(6.dp)
    val context = LocalContext.current
    val thumbRevision by RtspThumbnailStore.revision.collectAsState()
    val fallbackThumb =
        remember(device.macAddress, snapshotUrl, thumbRevision) {
            if (snapshotUrl.isNullOrBlank()) {
                RtspThumbnailStore.thumbnailFile(context, device.macAddress)
            } else {
                null
            }
        }
    val imageModel: Any? = snapshotUrl?.takeIf { it.isNotBlank() } ?: fallbackThumb
    val cacheKey =
        if (!snapshotUrl.isNullOrBlank()) {
            "$snapshotUrl#$credentialsRevision"
        } else {
            "rtsp_thumb#${device.macAddress}#$thumbRevision"
        }
    var isSnapshotLoaded by remember(imageModel, cacheKey) { mutableStateOf(false) }

    Box(
        modifier =
            modifier
                .then(sizeModifier)
                .clip(shape)
                .background(PilgrimCardCanvas)
                .border(BorderStroke(1.dp, PilgrimHeaderBorder), shape)
                .combinedClickable(onClick = onLiveClick, onLongClick = onMenuClick),
    ) {
        if (!isSnapshotLoaded) {
            CameraSnapshotPlaceholder(device = device, modifier = Modifier.matchParentSize())
        }

        if (imageModel != null) {
            val imageRequest =
                remember(imageModel, cacheKey) {
                    ImageRequest.Builder(context)
                        .data(imageModel)
                        .memoryCacheKey(cacheKey)
                        .build()
                }
            AsyncImage(
                model = imageRequest,
                imageLoader = imageLoader,
                contentDescription = device.model,
                contentScale = ContentScale.Crop,
                onState = { state -> isSnapshotLoaded = state is AsyncImagePainter.State.Success },
                modifier = Modifier.matchParentSize(),
            )
        }

        CameraTopHudOverlay(
            device = device,
            authStatus = authStatus,
            shape = shape,
            onMenuClick = onMenuClick,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        CameraBottomMetadataStrip(
            device = device,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
