package com.pilgrimscan.feat.auth.verifier

import com.pilgrimscan.feat.auth.model.CameraCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.IOException
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

class RtspCredentialProber(
    private val timeoutMs: Int = 2500,
) {
    private enum class SingleProbeResult {
        VERIFIED,
        REJECTED,
        AUTH_OK_PATH_404,
        NOT_FOUND,
        UNREACHABLE,
    }

    suspend fun probe(
        ip: String,
        port: Int,
        paths: List<String>,
        credentials: CameraCredentials,
    ): AuthVerificationOutcome =
        withContext(Dispatchers.IO) {
            var authPassedOnMissingPath = false
            for (path in paths) {
                when (probeSingleUri(ip, port, "rtsp://$ip:$port$path", credentials)) {
                    SingleProbeResult.VERIFIED -> return@withContext AuthVerificationOutcome.VERIFIED
                    SingleProbeResult.REJECTED -> return@withContext AuthVerificationOutcome.REJECTED
                    SingleProbeResult.AUTH_OK_PATH_404 -> authPassedOnMissingPath = true
                    SingleProbeResult.NOT_FOUND, SingleProbeResult.UNREACHABLE -> continue
                }
            }
            if (authPassedOnMissingPath) AuthVerificationOutcome.VERIFIED else AuthVerificationOutcome.UNREACHABLE
        }

    private fun probeSingleUri(
        ip: String,
        port: Int,
        rtspUri: String,
        credentials: CameraCredentials,
    ): SingleProbeResult {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                socket.soTimeout = timeoutMs
                val input = BufferedInputStream(socket.getInputStream())
                val output = socket.getOutputStream()
                var cseq = 1

                RtspWireCodec.sendRequest(output, "OPTIONS", rtspUri, cseq++, null, acceptSdp = false)
                val optionsResp = RtspWireCodec.readResponse(input) ?: return SingleProbeResult.UNREACHABLE
                if (optionsResp.statusCode == 403) return SingleProbeResult.REJECTED
                if (optionsResp.statusCode == 401) {
                    val auth =
                        RtspWireCodec.buildAuthHeader("OPTIONS", rtspUri, optionsResp.authHeaders, credentials)
                            ?: return SingleProbeResult.REJECTED
                    val optionsSpec = RtspRequestSpec(ip, port, timeoutMs, "OPTIONS", rtspUri, acceptSdp = false)
                    val retryResp =
                        RtspWireCodec.sendWithReconnect(optionsSpec, socket, input, output, cseq++, auth, optionsResp.connectionClose)
                            ?: return SingleProbeResult.UNREACHABLE
                    if (retryResp.statusCode == 401 || retryResp.statusCode == 403) return SingleProbeResult.REJECTED
                    if (retryResp.connectionClose) return probeDescribeFresh(ip, port, rtspUri, credentials)
                } else if (optionsResp.connectionClose) {
                    return probeDescribeFresh(ip, port, rtspUri, credentials)
                }

                RtspWireCodec.sendRequest(output, "DESCRIBE", rtspUri, cseq++, null, acceptSdp = true)
                val describeResp = RtspWireCodec.readResponse(input) ?: return probeDescribeFresh(ip, port, rtspUri, credentials)
                handleDescribe(ip, port, rtspUri, credentials, describeResp, socket, input, output, cseq)
            }
        } catch (_: IOException) {
            SingleProbeResult.UNREACHABLE
        }
    }

    private fun probeDescribeFresh(
        ip: String,
        port: Int,
        rtspUri: String,
        credentials: CameraCredentials,
    ): SingleProbeResult {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                socket.soTimeout = timeoutMs
                val input = BufferedInputStream(socket.getInputStream())
                val output = socket.getOutputStream()
                RtspWireCodec.sendRequest(output, "DESCRIBE", rtspUri, 1, null, acceptSdp = true)
                val resp = RtspWireCodec.readResponse(input) ?: return SingleProbeResult.UNREACHABLE
                handleDescribe(ip, port, rtspUri, credentials, resp, socket, input, output, 2)
            }
        } catch (_: IOException) {
            SingleProbeResult.UNREACHABLE
        }
    }

    private fun handleDescribe(
        ip: String,
        port: Int,
        rtspUri: String,
        credentials: CameraCredentials,
        resp: RtspResponse,
        socket: Socket,
        input: BufferedInputStream,
        output: OutputStream,
        cseq: Int,
    ): SingleProbeResult {
        return when (resp.statusCode) {
            200 -> SingleProbeResult.VERIFIED
            403 -> SingleProbeResult.REJECTED
            404 -> SingleProbeResult.NOT_FOUND
            401 -> {
                val auth =
                    RtspWireCodec.buildAuthHeader("DESCRIBE", rtspUri, resp.authHeaders, credentials)
                        ?: return SingleProbeResult.REJECTED
                val describeSpec = RtspRequestSpec(ip, port, timeoutMs, "DESCRIBE", rtspUri, acceptSdp = true)
                val authed =
                    RtspWireCodec.sendWithReconnect(describeSpec, socket, input, output, cseq, auth, resp.connectionClose)
                        ?: return SingleProbeResult.UNREACHABLE
                when (authed.statusCode) {
                    200 -> SingleProbeResult.VERIFIED
                    401, 403 -> SingleProbeResult.REJECTED
                    404 -> SingleProbeResult.AUTH_OK_PATH_404
                    else -> SingleProbeResult.UNREACHABLE
                }
            }
            else -> SingleProbeResult.UNREACHABLE
        }
    }
}
