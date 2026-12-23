package com.pilgrimscan.feat.provision

import com.pilgrimscan.feat.provision.parser.RtmpUrlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RtmpUrlParserTest {
    @Test
    fun testParseStandardRtmpUrl() {
        val url = "rtmp://live.pilgrimcloud.ru:1935/live/secret_stream_key_123"
        val target = RtmpUrlParser.parse(url)

        assertNotNull(target)
        assertEquals("rtmp", target?.scheme)
        assertEquals("live.pilgrimcloud.ru", target?.host)
        assertEquals(1935, target?.port)
        assertEquals("live", target?.app)
        assertEquals("secret_stream_key_123", target?.streamKey)
    }

    @Test
    fun testParsePilgrimCloudQueryKeyUrl() {
        val url = "rtmp://193.233.217.37:1935/live/cam_gate_01?key=tok_abc_123&mode=push"
        val target = RtmpUrlParser.parse(url)

        assertNotNull(target)
        assertEquals("193.233.217.37", target?.host)
        assertEquals(1935, target?.port)
        assertEquals("live", target?.app)
        assertEquals("cam_gate_01?key=tok_abc_123&mode=push", target?.streamKey)
        assertEquals("rtmp://193.233.217.37/live/cam_gate_01?key=tok_abc_123&mode=push", target?.fullUrl)
    }

    @Test
    fun testParseYouTubeLiveUrlWithoutExplicitPort() {
        val url = "rtmp://a.rtmp.youtube.com/live2/abcd-1234-efgh-5678"
        val target = RtmpUrlParser.parse(url)

        assertNotNull(target)
        assertEquals("a.rtmp.youtube.com", target?.host)
        assertEquals(1935, target?.port)
        assertEquals("live2", target?.app)
        assertEquals("abcd-1234-efgh-5678", target?.streamKey)
    }

    @Test
    fun testParseSecureRtmpsUrlDefaultsToPort443() {
        val url = "rtmps://live-api-s.facebook.com:443/rtmp/FB-123456789"
        val target = RtmpUrlParser.parse(url)

        assertNotNull(target)
        assertEquals("rtmps", target?.scheme)
        assertEquals(443, target?.port)
        assertEquals("rtmps://live-api-s.facebook.com/rtmp/FB-123456789", target?.fullUrl)
    }

    @Test
    fun testInvalidUrlsReturnNull() {
        assertNull(RtmpUrlParser.parse("http://not-an-rtmp-stream.com"))
        assertNull(RtmpUrlParser.parse("rtmp://host-only.com"))
        assertNull(RtmpUrlParser.parse("rtmp://host.com/no-stream-key"))
        assertNull(RtmpUrlParser.parse("rtmp://host.com:99999/live/key"))
        assertNull(RtmpUrlParser.parse("rtmp://host.com/live/key with space"))
        assertNull(RtmpUrlParser.parse(""))
    }
}
