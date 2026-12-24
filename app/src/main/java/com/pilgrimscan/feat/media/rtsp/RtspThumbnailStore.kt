package com.pilgrimscan.feat.media.rtsp

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors

object RtspThumbnailStore {
    private const val THUMB_DIR = "rtsp_thumbs"
    private const val THUMB_WIDTH = 320
    private const val THUMB_HEIGHT = 180
    private const val JPEG_QUALITY = 82

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _revision = MutableStateFlow(0L)
    val revision: StateFlow<Long> = _revision.asStateFlow()

    fun thumbnailFile(
        context: Context,
        macAddress: String,
    ): File? {
        val file = targetFile(context, macAddress)
        return if (file.exists() && file.length() > 0L) file else null
    }

    @OptIn(UnstableApi::class)
    fun captureFromPlayerView(
        context: Context,
        macAddress: String,
        playerView: PlayerView,
    ) {
        val surfaceView = playerView.videoSurfaceView as? SurfaceView ?: return
        if (!surfaceView.holder.surface.isValid || surfaceView.width <= 0 || surfaceView.height <= 0) {
            return
        }

        val appContext = context.applicationContext
        val bitmap = Bitmap.createBitmap(THUMB_WIDTH, THUMB_HEIGHT, Bitmap.Config.ARGB_8888)
        try {
            PixelCopy.request(
                surfaceView,
                bitmap,
                { result ->
                    if (result == PixelCopy.SUCCESS) {
                        saveBitmapAsync(appContext, macAddress, bitmap)
                    } else {
                        bitmap.recycle()
                    }
                },
                mainHandler,
            )
        } catch (_: IllegalArgumentException) {
            bitmap.recycle()
        }
    }

    private fun saveBitmapAsync(
        context: Context,
        macAddress: String,
        bitmap: Bitmap,
    ) {
        ioExecutor.execute {
            try {
                val target = targetFile(context, macAddress)
                target.parentFile?.mkdirs()
                val tmp = File(target.parentFile, "${target.name}.tmp")
                FileOutputStream(tmp).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                }
                if (tmp.renameTo(target)) {
                    _revision.value = _revision.value + 1L
                } else {
                    tmp.delete()
                }
            } catch (_: Exception) {
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun targetFile(
        context: Context,
        macAddress: String,
    ): File {
        val safeName = macAddress.replace(":", "").replace("-", "").replace(".", "_").uppercase()
        return File(File(context.cacheDir, THUMB_DIR), "$safeName.jpg")
    }
}
