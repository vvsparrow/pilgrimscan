package com.pilgrimscan.feat.media.rtsp

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream

class RtspSanitizingInputStreamTest {
    @Test
    fun testSanitizesNptZeroZWhilePreservingInterleavedBinaryFrames() {
        val playResponse = "RTSP/1.0 200 OK\r\nCSeq: 4\r\nRange: npt=0Z-\r\nSession: 12345\r\n\r\n"
        val binaryPayload = byteArrayOf(0x24, 0x00, 0x00, 0x05, 0x52, 0x61, 0x6E, 0x67, 0x65)
        val stream = RtspSanitizingInputStream(ByteArrayInputStream(playResponse.toByteArray(Charsets.ISO_8859_1) + binaryPayload))

        val output = stream.readBytes()
        val expectedText = "RTSP/1.0 200 OK\r\nCSeq: 4\r\nRange: npt=0-\r\nSession: 12345\r\n\r\n".toByteArray(Charsets.ISO_8859_1)
        assertArrayEquals(expectedText + binaryPayload, output)
    }

    @Test
    fun testSanitizesSingleByteReadsAndPreservesContentLengthBody() {
        val sdp = "v=0\r\no=- 1 1 IN IP4 10.0.0.192\r\n"
        val describe = "RTSP/1.0 200 OK\r\nCSeq: 2\r\nRange: npt=0Z-\r\nContent-Length: ${sdp.length}\r\n\r\n$sdp"
        val stream = RtspSanitizingInputStream(ByteArrayInputStream(describe.toByteArray(Charsets.ISO_8859_1)))

        val bytes = mutableListOf<Byte>()
        while (true) {
            val b = stream.read()
            if (b == -1) break
            bytes.add(b.toByte())
        }
        val actual = String(bytes.toByteArray(), Charsets.ISO_8859_1)
        assertEquals(describe.replace("npt=0Z-", "npt=0-"), actual)
    }
}
