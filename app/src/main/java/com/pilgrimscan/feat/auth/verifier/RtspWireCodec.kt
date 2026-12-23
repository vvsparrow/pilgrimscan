package com.pilgrimscan.feat.auth.verifier

import com.pilgrimscan.feat.auth.digest.DigestAuthenticator
import com.pilgrimscan.feat.auth.digest.DigestChallenge
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.vault.CredentialVault
import okhttp3.Credentials
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

internal data class RtspResponse(
    val statusCode: Int,
    val authHeaders: List<String>,
    val connectionClose: Boolean,
)

internal data class RtspRequestSpec(
    val ip: String,
    val port: Int,
    val timeoutMs: Int,
    val method: String,
    val rtspUri: String,
    val acceptSdp: Boolean,
)

internal object RtspWireCodec {
    private val digestCalculator = DigestAuthenticator(CredentialVault())

    fun buildAuthHeader(
        method: String,
        rtspUri: String,
        authHeaders: List<String>,
        credentials: CameraCredentials,
    ): String? {
        val digestChallenge = authHeaders.firstNotNullOfOrNull { DigestChallenge.parse(it) }
        if (digestChallenge != null) {
            return digestCalculator.calculateDigestHeader(
                username = credentials.username,
                password = credentials.password,
                method = method,
                digestUri = rtspUri,
                challenge = digestChallenge,
            )
        }
        if (authHeaders.any { it.startsWith("Basic", ignoreCase = true) }) {
            return Credentials.basic(credentials.username, credentials.password, Charsets.UTF_8)
        }
        return null
    }

    fun sendWithReconnect(
        spec: RtspRequestSpec,
        socket: Socket,
        input: BufferedInputStream,
        output: OutputStream,
        cseq: Int,
        authHeader: String,
        forceReconnect: Boolean,
    ): RtspResponse? {
        if (!forceReconnect && !socket.isClosed) {
            runCatching {
                sendRequest(output, spec.method, spec.rtspUri, cseq, authHeader, spec.acceptSdp)
                readResponse(input)
            }.getOrNull()?.let { return it }
        }
        return runCatching {
            Socket().use { fresh ->
                fresh.connect(InetSocketAddress(spec.ip, spec.port), spec.timeoutMs)
                fresh.soTimeout = spec.timeoutMs
                val freshIn = BufferedInputStream(fresh.getInputStream())
                val freshOut = fresh.getOutputStream()
                sendRequest(freshOut, spec.method, spec.rtspUri, 1, authHeader, spec.acceptSdp)
                readResponse(freshIn)
            }
        }.getOrNull()
    }

    fun sendRequest(
        output: OutputStream,
        method: String,
        rtspUri: String,
        cseq: Int,
        authHeader: String?,
        acceptSdp: Boolean,
    ) {
        val sb = StringBuilder()
        sb.append("$method $rtspUri RTSP/1.0\r\n")
        sb.append("CSeq: $cseq\r\n")
        sb.append("User-Agent: PilgrimScan/1.0\r\n")
        if (acceptSdp) sb.append("Accept: application/sdp\r\n")
        if (authHeader != null) sb.append("Authorization: $authHeader\r\n")
        sb.append("\r\n")
        output.write(sb.toString().toByteArray(Charsets.US_ASCII))
        output.flush()
    }

    fun readResponse(input: InputStream): RtspResponse? {
        val statusLine = readAsciiLine(input) ?: return null
        val statusCode = statusLine.split(" ").getOrNull(1)?.toIntOrNull() ?: return null
        val authHeaders = mutableListOf<String>()
        var contentLength = 0
        var connectionClose = false

        while (true) {
            val line = readAsciiLine(input) ?: break
            if (line.isEmpty()) break
            val colonIdx = line.indexOf(':')
            if (colonIdx > 0) {
                val name = line.substring(0, colonIdx).trim()
                val value = line.substring(colonIdx + 1).trim()
                when {
                    name.equals("WWW-Authenticate", ignoreCase = true) -> authHeaders.add(value)
                    name.equals("Content-Length", ignoreCase = true) -> contentLength = value.toIntOrNull() ?: 0
                    name.equals("Connection", ignoreCase = true) -> connectionClose = value.contains("close", ignoreCase = true)
                }
            }
        }

        if (contentLength > 0) skipExactBytes(input, contentLength)
        return RtspResponse(statusCode, authHeaders, connectionClose)
    }

    private fun readAsciiLine(input: InputStream): String? {
        val buffer = ByteArrayOutputStream()
        var b = input.read()
        if (b == -1) return null
        while (b != -1 && b != '\n'.code) {
            if (b != '\r'.code) buffer.write(b)
            b = input.read()
        }
        return buffer.toString(Charsets.US_ASCII.name())
    }

    private fun skipExactBytes(
        input: InputStream,
        count: Int,
    ) {
        var remaining = count
        val scratch = ByteArray(minOf(count, 1024))
        while (remaining > 0) {
            val read = input.read(scratch, 0, minOf(remaining, scratch.size))
            if (read <= 0) break
            remaining -= read
        }
    }
}
