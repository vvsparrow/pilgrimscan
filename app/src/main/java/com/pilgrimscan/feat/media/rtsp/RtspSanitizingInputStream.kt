package com.pilgrimscan.feat.media.rtsp

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.SocketTimeoutException

class RtspSanitizingInputStream(
    private val upstream: InputStream,
) : InputStream() {
    private var pending: ByteArray = ByteArray(0)
    private var pendingPos: Int = 0
    private var binaryPassRemaining: Int = 0
    private var eofReached: Boolean = false
    private val singleByte = ByteArray(1)

    override fun read(): Int {
        val n = read(singleByte, 0, 1)
        return if (n == 1) singleByte[0].toInt() and 0xFF else -1
    }

    override fun read(
        b: ByteArray,
        off: Int,
        len: Int,
    ): Int {
        if (len == 0) return 0
        if (pendingPos < pending.size) {
            return copyFromPending(b, off, len)
        }
        if (binaryPassRemaining > 0) {
            val n = upstream.read(b, off, minOf(len, binaryPassRemaining))
            if (n == -1) {
                eofReached = true
                binaryPassRemaining = 0
                return -1
            }
            binaryPassRemaining -= n
            return n
        }
        if (eofReached || !loadNextFrame()) return -1
        return copyFromPending(b, off, len)
    }

    override fun available(): Int = (pending.size - pendingPos) + upstream.available()

    override fun close() {
        upstream.close()
    }

    private fun copyFromPending(
        dst: ByteArray,
        off: Int,
        len: Int,
    ): Int {
        val count = minOf(len, pending.size - pendingPos)
        System.arraycopy(pending, pendingPos, dst, off, count)
        pendingPos += count
        return count
    }

    private fun loadNextFrame(): Boolean {
        val first = upstream.read()
        if (first == -1) {
            eofReached = true
            return false
        }
        if (first == INTERLEAVED_MARKER) {
            val hdr = ByteArray(4)
            hdr[0] = INTERLEAVED_MARKER.toByte()
            var filled = 1
            while (filled < 4) {
                val n =
                    try {
                        upstream.read(hdr, filled, 4 - filled)
                    } catch (e: SocketTimeoutException) {
                        if (filled == 1) throw e else -1
                    }
                if (n <= 0) {
                    eofReached = true
                    pending = hdr.copyOf(filled)
                    pendingPos = 0
                    return true
                }
                filled += n
            }
            binaryPassRemaining = ((hdr[2].toInt() and 0xFF) shl 8) or (hdr[3].toInt() and 0xFF)
            pending = hdr
            pendingPos = 0
            return true
        }

        val buffer = ByteArrayOutputStream(256)
        buffer.write(first)
        var prev3 = 0
        var prev2 = 0
        var prev1 = first
        while (buffer.size() < MAX_HEADER_BYTES) {
            val next = upstream.read()
            if (next == -1) {
                eofReached = true
                break
            }
            buffer.write(next)
            if (prev3 == CR && prev2 == LF && prev1 == CR && next == LF) break
            if (prev1 == LF && next == LF) break
            prev3 = prev2
            prev2 = prev1
            prev1 = next
        }
        val rawText = buffer.toString(Charsets.ISO_8859_1.name())
        val sanitized = sanitizeRtspHeaders(rawText)
        binaryPassRemaining = extractContentLength(sanitized)
        pending = sanitized.toByteArray(Charsets.ISO_8859_1)
        pendingPos = 0
        return true
    }

    companion object {
        private const val INTERLEAVED_MARKER = 0x24
        private const val CR = 0x0D
        private const val LF = 0x0A
        private const val MAX_HEADER_BYTES = 16384
        private val RANGE_HEADER_REGEX = Regex("(?im)^Range\\s*:[^\\r\\n]*")
        private val NPT_Z_REGEX = Regex("(?i)(npt=[0-9.]+)Z(?=-|\\r|\\n|$)")
        private val CONTENT_LENGTH_REGEX = Regex("(?im)^Content-Length\\s*:\\s*(\\d+)")

        fun sanitizeRtspHeaders(headers: String): String =
            RANGE_HEADER_REGEX.replace(headers) { match ->
                NPT_Z_REGEX.replace(match.value, "$1")
            }

        private fun extractContentLength(headers: String): Int =
            CONTENT_LENGTH_REGEX.find(headers)?.groupValues?.get(1)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
    }
}
