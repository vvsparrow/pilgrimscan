package com.pilgrimscan.feat.auth.verifier

import com.pilgrimscan.feat.auth.digest.DigestAuthenticator
import com.pilgrimscan.feat.auth.digest.DigestChallenge
import com.pilgrimscan.feat.auth.vault.CredentialVault
import okhttp3.Credentials
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class MockRtspServer(
    private val expectedUser: String,
    private val expectedPass: String,
    private val useBasic: Boolean = false,
    private val closeAfter401: Boolean = false,
    private val validPath: String = "/stream2",
) : AutoCloseable {
    private val serverSocket = ServerSocket(0)
    private val running = AtomicBoolean(true)
    private val executor = Executors.newCachedThreadPool()
    private val nonce = "tapo_test_nonce_1234"
    private val realm = "TP-Link IPC"
    val port: Int get() = serverSocket.localPort

    init {
        executor.submit {
            while (running.get()) {
                val client = runCatching { serverSocket.accept() }.getOrNull() ?: break
                executor.submit { handleClient(client) }
            }
        }
    }

    private fun handleClient(socket: Socket) {
        socket.use {
            val reader = BufferedReader(InputStreamReader(it.getInputStream(), Charsets.US_ASCII))
            val output = it.getOutputStream()
            while (running.get() && !it.isClosed) {
                val requestLine = reader.readLine() ?: break
                if (requestLine.isBlank()) continue
                val parts = requestLine.split(" ")
                val method = parts.getOrNull(0) ?: break
                val uri = parts.getOrNull(1) ?: ""
                var cseq = "1"
                var authHeader: String? = null
                while (true) {
                    val header = reader.readLine() ?: break
                    if (header.isEmpty()) break
                    if (header.startsWith("CSeq:", ignoreCase = true)) {
                        cseq = header.substringAfter(":").trim()
                    } else if (header.startsWith("Authorization:", ignoreCase = true)) {
                        authHeader = header.substringAfter(":").trim()
                    }
                }

                val response = buildResponse(method, uri, cseq, authHeader)
                output.write(response.toByteArray(Charsets.US_ASCII))
                output.flush()
                if (closeAfter401 && response.startsWith("RTSP/1.0 401")) {
                    break
                }
            }
        }
    }

    private fun buildResponse(
        method: String,
        uri: String,
        cseq: String,
        authHeader: String?,
    ): String {
        if (method == "OPTIONS") {
            return "RTSP/1.0 200 OK\r\nCSeq: $cseq\r\nPublic: OPTIONS, DESCRIBE, SETUP, PLAY\r\n\r\n"
        }
        if (!isAuthorized(method, uri, authHeader)) {
            val challenge =
                if (useBasic) {
                    "Basic realm=\"$realm\""
                } else {
                    "Digest realm=\"$realm\", nonce=\"$nonce\", qop=\"auth\""
                }
            val connHeader = if (closeAfter401) "Connection: close\r\n" else ""
            return "RTSP/1.0 401 Unauthorized\r\nCSeq: $cseq\r\nWWW-Authenticate: $challenge\r\n$connHeader\r\n"
        }
        if (!uri.endsWith(validPath)) {
            return "RTSP/1.0 404 Not Found\r\nCSeq: $cseq\r\n\r\n"
        }
        val sdp = "v=0\r\nm=video 0 RTP/AVP 96\r\n"
        return "RTSP/1.0 200 OK\r\nCSeq: $cseq\r\nContent-Length: ${sdp.length}\r\n\r\n$sdp"
    }

    private fun isAuthorized(
        method: String,
        uri: String,
        authHeader: String?,
    ): Boolean {
        if (authHeader.isNullOrBlank()) return false
        if (useBasic) {
            return authHeader == Credentials.basic(expectedUser, expectedPass, Charsets.UTF_8)
        }
        val challenge = DigestChallenge(realm = realm, nonce = nonce, qop = "auth")
        val cnonceMatch = Regex("cnonce=\"([^\"]+)\"").find(authHeader)?.groupValues?.get(1) ?: return false
        val ncMatch = Regex("nc=([0-9a-fA-F]+)").find(authHeader)?.groupValues?.get(1) ?: return false
        val respMatch = Regex("response=\"([^\"]+)\"").find(authHeader)?.groupValues?.get(1) ?: return false
        val userMatch = Regex("username=\"([^\"]+)\"").find(authHeader)?.groupValues?.get(1) ?: return false
        if (userMatch != expectedUser) return false

        val helper = DigestAuthenticator(CredentialVault())
        val expectedHeader = helper.calculateDigestHeader(expectedUser, expectedPass, method, uri, challenge)
        val ha1Input = "$expectedUser:$realm:$expectedPass"
        val ha1 = md5(ha1Input)
        val ha2 = md5("$method:$uri")
        val expectedResp = md5("$ha1:$nonce:$ncMatch:$cnonceMatch:auth:$ha2")
        return expectedHeader.isNotEmpty() && respMatch == expectedResp
    }

    private fun md5(input: String): String =
        java.security.MessageDigest.getInstance("MD5")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    override fun close() {
        running.set(false)
        runCatching { serverSocket.close() }
        executor.shutdownNow()
    }
}
