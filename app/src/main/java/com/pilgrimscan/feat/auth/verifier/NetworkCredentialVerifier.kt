package com.pilgrimscan.feat.auth.verifier

import com.pilgrimscan.feat.auth.digest.DigestAuthenticator
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.media.snapshot.SnapshotUriResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

class NetworkCredentialVerifier(
    private val baseClient: OkHttpClient,
    private val uriResolver: SnapshotUriResolver = SnapshotUriResolver(),
    private val rtspProber: RtspCredentialProber = RtspCredentialProber(),
) : CredentialVerifier {
    override suspend fun verify(
        device: DiscoveredDevice,
        credentials: CameraCredentials,
    ): AuthVerificationOutcome =
        withContext(Dispatchers.IO) {
            if (shouldProbeHttp(device)) {
                val httpOutcome = probeHttp(device, credentials)
                if (httpOutcome != AuthVerificationOutcome.UNREACHABLE) {
                    return@withContext httpOutcome
                }
            }

            if (device.rtspPort > 0) {
                val rtspOutcome =
                    rtspProber.probe(
                        ip = device.ipAddress,
                        port = device.rtspPort,
                        paths = candidateRtspPaths(device),
                        credentials = credentials,
                    )
                if (rtspOutcome != AuthVerificationOutcome.UNREACHABLE) {
                    return@withContext rtspOutcome
                }
            }

            AuthVerificationOutcome.UNREACHABLE
        }

    private fun probeHttp(
        device: DiscoveredDevice,
        credentials: CameraCredentials,
    ): AuthVerificationOutcome {
        val isolatedVault = CredentialVault().apply { setCredentials(device.ipAddress, credentials) }
        val authedClient =
            baseClient.newBuilder()
                .authenticator(DigestAuthenticator(isolatedVault))
                .build()

        for (url in buildHttpProbeUris(device)) {
            val request = Request.Builder().url(url).get().build()
            try {
                authedClient.newCall(request).execute().use { resp ->
                    when (resp.code) {
                        401, 403 -> return AuthVerificationOutcome.REJECTED
                        200 -> {
                            val contentType = resp.header("Content-Type")?.lowercase().orEmpty()
                            if (!contentType.contains("text/html")) {
                                return AuthVerificationOutcome.VERIFIED
                            }
                        }
                    }
                }
            } catch (_: IOException) {
                return AuthVerificationOutcome.UNREACHABLE
            }
        }
        return AuthVerificationOutcome.UNREACHABLE
    }

    private fun shouldProbeHttp(device: DiscoveredDevice): Boolean =
        device.vendor != CameraVendor.TP_LINK || 80 in device.openPorts || 8080 in device.openPorts

    private fun buildHttpProbeUris(device: DiscoveredDevice): List<String> {
        val base = "http://${device.ipAddress}:${device.httpPort}"
        val extra =
            when (device.vendor) {
                CameraVendor.HIKVISION -> listOf("$base/ISAPI/System/deviceInfo")
                CameraVendor.DAHUA -> listOf("$base/cgi-bin/magicBox.cgi?action=getSystemInfo")
                else -> emptyList()
            }
        return (uriResolver.resolveCandidateUris(device) + extra).distinct()
    }

    private fun candidateRtspPaths(device: DiscoveredDevice): List<String> =
        when (device.vendor) {
            CameraVendor.HIKVISION -> listOf("/Streaming/Channels/102", "/Streaming/Channels/101")
            CameraVendor.DAHUA -> listOf("/cam/realmonitor?channel=1&subtype=1", "/cam/realmonitor?channel=1&subtype=0")
            CameraVendor.UNIVIEW -> listOf("/unicast/c1/s1/live", "/unicast/c1/s0/live")
            CameraVendor.TP_LINK -> listOf("/stream2", "/stream1")
            CameraVendor.ONVIF_GENERIC, CameraVendor.OEM_FALLBACK, CameraVendor.UNKNOWN ->
                listOf("/h264Preview_01_sub", "/stream2", "/Streaming/Channels/102", "/live", "/")
        }
}
