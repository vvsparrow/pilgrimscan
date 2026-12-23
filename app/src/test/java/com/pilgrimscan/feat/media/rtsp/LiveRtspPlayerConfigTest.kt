package com.pilgrimscan.feat.media.rtsp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveRtspPlayerConfigTest {
    @Test
    fun testSubSecondBufferConstants() {
        assertEquals(100, LiveRtspPlayerManager.BUFFER_FOR_PLAYBACK_MS)
        assertEquals(200, LiveRtspPlayerManager.BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS)
        assertEquals(200, LiveRtspPlayerManager.MIN_BUFFER_MS)
        assertEquals(500, LiveRtspPlayerManager.MAX_BUFFER_MS)
        assertTrue(LiveRtspPlayerManager.BUFFER_FOR_PLAYBACK_MS <= 200)
        assertTrue(LiveRtspPlayerManager.DEFAULT_MUTED)
    }

    @Test
    fun testPlayerStateEnumValues() {
        val states = PlayerState.entries.map { it.name }
        assertTrue(states.contains("IDLE"))
        assertTrue(states.contains("BUFFERING"))
        assertTrue(states.contains("READY"))
        assertTrue(states.contains("ENDED"))
        assertTrue(states.contains("ERROR"))
    }
}
