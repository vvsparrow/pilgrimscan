package com.pilgrimscan.feat.media.rtsp

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PlayerState {
    IDLE,
    BUFFERING,
    READY,
    ENDED,
    ERROR,
}

@OptIn(UnstableApi::class)
class LiveRtspPlayerManager(
    private val context: Context,
) {
    private var exoPlayer: ExoPlayer? = null

    private val _playerState = MutableStateFlow(PlayerState.IDLE)
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _isMuted = MutableStateFlow(DEFAULT_MUTED)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _hasRenderedFrame = MutableStateFlow(false)
    val hasRenderedFrame: StateFlow<Boolean> = _hasRenderedFrame.asStateFlow()

    fun getPlayer(): ExoPlayer = exoPlayer ?: createPlayer().also { exoPlayer = it }

    fun play(rtspUri: String) {
        val player = getPlayer()
        _lastError.value = null
        _hasRenderedFrame.value = false
        _playerState.value = PlayerState.BUFFERING
        player.volume = if (_isMuted.value) 0f else 1f

        val mediaSourceFactory =
            RtspMediaSource
                .Factory()
                .setForceUseRtpTcp(true)
                .setSocketFactory(RtspSanitizingSocketFactory())
                .setTimeoutMs(RTSP_TIMEOUT_MS)

        val mediaItem = MediaItem.fromUri(rtspUri)
        val mediaSource = mediaSourceFactory.createMediaSource(mediaItem)

        player.setMediaSource(mediaSource)
        player.prepare()
        player.playWhenReady = true
    }

    fun setMuted(muted: Boolean) {
        _isMuted.value = muted
        exoPlayer?.volume = if (muted) 0f else 1f
    }

    fun toggleMute() {
        setMuted(!_isMuted.value)
    }

    fun stop() {
        exoPlayer?.stop()
        _playerState.value = PlayerState.IDLE
    }

    fun release() {
        exoPlayer?.release()
        exoPlayer = null
        _playerState.value = PlayerState.IDLE
        _hasRenderedFrame.value = false
    }

    private fun createPlayer(): ExoPlayer {
        val loadControl =
            DefaultLoadControl
                .Builder()
                .setBufferDurationsMs(
                    MIN_BUFFER_MS,
                    MAX_BUFFER_MS,
                    BUFFER_FOR_PLAYBACK_MS,
                    BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS,
                ).build()

        return ExoPlayer
            .Builder(context)
            .setLoadControl(loadControl)
            .build()
            .apply {
                volume = if (_isMuted.value) 0f else 1f
                addListener(createPlayerListener())
            }
    }

    private fun createPlayerListener() =
        object : Player.Listener {
            override fun onRenderedFirstFrame() {
                _hasRenderedFrame.value = true
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (_playerState.value == PlayerState.ERROR && state == Player.STATE_IDLE) {
                    return
                }
                if (state == Player.STATE_READY) {
                    _hasRenderedFrame.value = true
                }
                _playerState.value =
                    when (state) {
                        Player.STATE_IDLE -> PlayerState.IDLE
                        Player.STATE_BUFFERING -> PlayerState.BUFFERING
                        Player.STATE_READY -> PlayerState.READY
                        Player.STATE_ENDED -> PlayerState.ENDED
                        else -> PlayerState.IDLE
                    }
            }

            override fun onPlayerError(error: PlaybackException) {
                val causeName = error.cause?.javaClass?.simpleName ?: ""
                val causeMsg = error.cause?.message ?: error.message ?: "Unknown RTSP error"
                _lastError.value = "${error.errorCodeName} [$causeName]: $causeMsg"
                _playerState.value = PlayerState.ERROR
            }
        }

    companion object {
        const val MIN_BUFFER_MS = 200
        const val MAX_BUFFER_MS = 500
        const val BUFFER_FOR_PLAYBACK_MS = 100
        const val BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS = 200
        const val RTSP_TIMEOUT_MS = 4000L
        const val DEFAULT_MUTED = true
    }
}
