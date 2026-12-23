package com.pilgrimscan.feat.cloud.qr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrPayloadParserTest {
    @Test
    fun testParsesCloudRtmpUrlWithQueryKey() {
        val res = QrPayloadParser.parse("  rtmp://media.pilgrimcloud.ru:1935/live/abc123?key=sec_99  ")
        assertTrue(res is QrParsedPayload.RtmpUrl)
        val target = (res as QrParsedPayload.RtmpUrl).target
        assertEquals("media.pilgrimcloud.ru", target.host)
        assertEquals("abc123?key=sec_99", target.streamKey)
    }

    @Test
    fun testParsesCloudClaimUrlAndDeepLink() {
        val web = QrPayloadParser.parse("https://pilgrimcloud.ru/app.html?claim=claim_token_alpha_01")
        assertEquals(QrParsedPayload.ClaimToken("claim_token_alpha_01"), web)

        val deep = QrPayloadParser.parse("pilgrimcloud://claim?claim_token=handover_xyz_987654")
        assertEquals(QrParsedPayload.ClaimToken("handover_xyz_987654"), deep)
    }

    @Test
    fun testParsesJsonAndRawClaimToken() {
        val jsonRtmp = QrPayloadParser.parse("""{"stream_url":"rtmp://media.pilgrimcloud.ru/live/s1?key=k1"}""")
        assertTrue(jsonRtmp is QrParsedPayload.RtmpUrl)

        val jsonClaim = QrPayloadParser.parse("""{"claim_token":"claim_json_123456"}""")
        assertEquals(QrParsedPayload.ClaimToken("claim_json_123456"), jsonClaim)

        val raw = QrPayloadParser.parse("claim_raw_token_2026")
        assertEquals(QrParsedPayload.ClaimToken("claim_raw_token_2026"), raw)
    }

    @Test
    fun testRejectsShortHardwareMacSerialAndInvalidPayloads() {
        assertEquals(QrParsedPayload.Invalid, QrPayloadParser.parse(""))
        assertEquals(QrParsedPayload.Invalid, QrPayloadParser.parse("8C902DF64CB9"))
        assertEquals(QrParsedPayload.Invalid, QrPayloadParser.parse("https://pilgrimcloud.ru/app.html"))
        assertEquals(QrParsedPayload.Invalid, QrPayloadParser.parse("short"))
        assertEquals(QrParsedPayload.Invalid, QrPayloadParser.parse("invalid payload with spaces"))
    }
}
