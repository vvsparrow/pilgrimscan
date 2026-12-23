package com.pilgrimscan.feat.cloud.batch

import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.auth.vault.CredentialVault
import com.pilgrimscan.feat.auth.verifier.AuthVerificationOutcome
import com.pilgrimscan.feat.auth.verifier.CredentialVerifier
import com.pilgrimscan.feat.cloud.bridge.CloudProvisioningBridge
import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.cloud.storage.TokenStorage
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.codec.HardProfileConfigurator
import com.pilgrimscan.feat.provision.coordinator.ProvisioningCoordinator
import com.pilgrimscan.feat.provision.coordinator.RtmpReadbackVerifier
import com.pilgrimscan.feat.provision.haptic.HapticController
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class BatchOnboardingFsmTest {
    private class FakeTokens : TokenStorage {
        override fun getAuthToken(): String = "jwt_ok"
        override fun saveAuthToken(token: String) {}
        override fun clearAuthToken() {}
    }

    private class FakeHaptic : HapticController {
        val calls = AtomicInteger(0)
        override fun vibrateSuccess() {
            calls.incrementAndGet()
        }
        override fun vibrateError() {
            calls.incrementAndGet()
        }
    }

    @Test
    fun testTwentyPlusBatchHandlesPartialFailuresAndRetryOnlyTouchesFailed() =
        runBlocking {
            val devices =
                (1..20).map { idx ->
                    val vendor = if (idx == 20) CameraVendor.TP_LINK else CameraVendor.HIKVISION
                    DiscoveredDevice(
                        macAddress = "AA:BB:CC:00:00:%02X".format(idx),
                        ipAddress = "192.168.1.${100 + idx}",
                        vendor = vendor,
                        serialNumber = "SN-$idx",
                    )
                }

            val syncCallCount = AtomicInteger(0)
            val rtmpPushHosts = mutableSetOf<String>()
            var rejectBadCreds = true
            var timeoutCam19 = true

            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val req = chain.request()
                        val path = req.url.encodedPath
                        val host = req.url.host
                        when {
                            path.endsWith("/bridge/sync") -> {
                                syncCallCount.incrementAndGet()
                                val buf = okio.Buffer()
                                req.body?.writeTo(buf)
                                val parsed = Json.parseToJsonElement(buf.readUtf8()).jsonObject
                                val cams = parsed["cameras"]!!.jsonArray
                                val devJson =
                                    cams.mapIndexed { i, el ->
                                        val sn = el.jsonObject["serial_number"]!!.jsonPrimitive.content
                                        """{"id":"id-$sn","name":"Cam $i","serial_number":"$sn","stream_path":"live/$sn","stream_key":"k","is_online":false,"stream_url":"rtmp://media.pilgrimcloud.ru:1935/live/$sn?key=k"}"""
                                    }.joinToString(",")
                                okResponse(chain, 201, "application/json", """{"synced_count":${cams.size},"devices":[$devJson]}""")
                            }
                            path.contains("/ISAPI/Streaming/channels/101") && req.method == "GET" ->
                                okResponse(chain, 200, "application/xml", "<StreamingChannel><Video><videoCodecType>H.265</videoCodecType></Video></StreamingChannel>")
                            path.contains("/ISAPI/Streaming/channels/101") && req.method == "PUT" ->
                                okResponse(chain, 200, "application/xml", "<ResponseStatus><statusCode>1</statusCode></ResponseStatus>")
                            path.endsWith("/ISAPI/Streaming/channels/1/rtmp") && req.method == "PUT" -> {
                                synchronized(rtmpPushHosts) { rtmpPushHosts.add(host) }
                                okResponse(chain, 200, "application/xml", "<ResponseStatus><statusCode>1</statusCode></ResponseStatus>")
                            }
                            path.endsWith("/ISAPI/Streaming/channels/1/rtmp") && req.method == "GET" -> {
                                val idx = host.substringAfterLast('.').toInt() - 100
                                okResponse(chain, 200, "application/xml", "<RTMP><enabled>true</enabled><url>rtmp://media.pilgrimcloud.ru/live/SN-$idx?key=k</url></RTMP>")
                            }
                            path.contains("/devices/id-") -> {
                                val isOnline = !(timeoutCam19 && path.endsWith("id-SN-19"))
                                val sn = path.substringAfter("/devices/id-")
                                okResponse(chain, 200, "application/json", """{"id":"id-$sn","name":"Cam","stream_path":"live/$sn","is_online":$isOnline,"stream_url":"rtmp://media.pilgrimcloud.ru/live/$sn?key=k"}""")
                            }
                            else -> okResponse(chain, 404, "text/plain", "Not found")
                        }
                    }.build()

            val verifier =
                object : CredentialVerifier {
                    override suspend fun verify(device: DiscoveredDevice, credentials: CameraCredentials): AuthVerificationOutcome =
                        if (rejectBadCreds && device.ipAddress == "192.168.1.118") {
                            AuthVerificationOutcome.REJECTED
                        } else {
                            AuthVerificationOutcome.VERIFIED
                        }
                }

            val haptic = FakeHaptic()
            val api = PilgrimApiClient(client, FakeTokens())
            val prov = ProvisioningCoordinator(client, haptic)
            val runner =
                BatchDeviceRunner(
                    apiClient = api,
                    credentialVault = CredentialVault(),
                    credentialVerifier = verifier,
                    hardProfileConfigurator = HardProfileConfigurator(client),
                    provisioningCoordinator = prov,
                    readbackVerifier = RtmpReadbackVerifier(client),
                    heartbeatAttempts = 2,
                    heartbeatDelayMs = 1L,
                )
            val coordinator = BatchOnboardingCoordinator(CloudProvisioningBridge(api, prov), runner, concurrencyLimit = 5)

            val firstResult = coordinator.runAutoSyncBatch(devices) {}
            val firstSummary = BatchSummary.from(firstResult.values)

            assertEquals(1, syncCallCount.get())
            assertEquals(0, haptic.calls.get())
            assertEquals(20, firstSummary.totalCount)
            assertEquals(17, firstSummary.onlineCount)
            assertEquals(3, firstSummary.failedCount)
            assertEquals(BatchCameraStep.FAILED_AUTH, firstResult[devices[17].macAddress]?.step)
            assertEquals(BatchCameraStep.FAILED_STREAM_TIMEOUT, firstResult[devices[18].macAddress]?.step)
            assertEquals(BatchCameraStep.FAILED_UNSUPPORTED_VENDOR, firstResult[devices[19].macAddress]?.step)

            rtmpPushHosts.clear()
            rejectBadCreds = false
            timeoutCam19 = false

            val retryResult = coordinator.retryFailed(firstResult, devices.associateBy { it.macAddress }) {}
            val retrySummary = BatchSummary.from(retryResult.values)

            assertEquals(1, syncCallCount.get())
            assertEquals(setOf("192.168.1.118", "192.168.1.119"), rtmpPushHosts)
            assertEquals(19, retrySummary.onlineCount)
            assertEquals(1, retrySummary.failedCount)
            assertTrue(retryResult[devices[17].macAddress]?.step == BatchCameraStep.ONLINE_IN_CLOUD)
            assertTrue(retryResult[devices[18].macAddress]?.step == BatchCameraStep.ONLINE_IN_CLOUD)
        }

    private fun okResponse(chain: okhttp3.Interceptor.Chain, code: Int, mime: String, body: String): Response =
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(body.toResponseBody(mime.toMediaType()))
            .build()
}
