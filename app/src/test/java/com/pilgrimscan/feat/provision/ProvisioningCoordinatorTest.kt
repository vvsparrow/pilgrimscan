package com.pilgrimscan.feat.provision

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.coordinator.ProvisionResult
import com.pilgrimscan.feat.provision.coordinator.ProvisioningCoordinator
import com.pilgrimscan.feat.provision.haptic.HapticController
import com.pilgrimscan.feat.provision.model.RtmpTarget
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProvisioningCoordinatorTest {
    private val sampleTarget =
        RtmpTarget(
            rawUrl = "rtmp://live.pilgrimcloud.ru/live/test_stream",
            scheme = "rtmp",
            host = "live.pilgrimcloud.ru",
            port = 1935,
            app = "live",
            streamKey = "test_stream",
        )

    private class FakeHapticController : HapticController {
        var successCount = 0
        var errorCount = 0

        override fun vibrateSuccess() { successCount++ }

        override fun vibrateError() { errorCount++ }
    }

    private fun buildResp(req: Request, code: Int, mime: String, body: String): Response =
        Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(body.toResponseBody(mime.toMediaType()))
            .build()

    @Test
    fun testHikvisionProvisionSuccessTriggersTactileFeedback() =
        runBlocking {
            val haptic = FakeHapticController()
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        buildResp(chain.request(), 200, "application/xml", "<ResponseStatus><statusCode>1</statusCode><statusString>OK</statusString></ResponseStatus>")
                    }.build()

            val result = ProvisioningCoordinator(client, haptic).provision(
                DiscoveredDevice("AA:BB:CC:DD:EE:FF", "192.168.1.64", vendor = CameraVendor.HIKVISION),
                sampleTarget,
            )

            assertTrue(result is ProvisionResult.Success)
            assertEquals(1, haptic.successCount)
            assertEquals(0, haptic.errorCount)
        }

    @Test
    fun testDahuaProvisionErrorTriggersErrorFeedback() =
        runBlocking {
            val haptic = FakeHapticController()
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        buildResp(chain.request(), 200, "text/plain", "Error: Invalid Parameter")
                    }.build()

            val result = ProvisioningCoordinator(client, haptic).provision(
                DiscoveredDevice("11:22:33:44:55:66", "192.168.1.108", vendor = CameraVendor.DAHUA),
                sampleTarget,
            )

            assertTrue(result is ProvisionResult.Failure)
            assertEquals(0, haptic.successCount)
            assertEquals(1, haptic.errorCount)
        }

    @Test
    fun testHttpFailureTriggersErrorFeedback() =
        runBlocking {
            val haptic = FakeHapticController()
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        buildResp(chain.request(), 401, "text/plain", "Unauthorized")
                    }.build()

            val result = ProvisioningCoordinator(client, haptic).provision(
                DiscoveredDevice("22:33:44:55:66:77", "192.168.1.200", vendor = CameraVendor.UNIVIEW),
                sampleTarget,
            )

            assertTrue(result is ProvisionResult.Failure)
            assertEquals(0, haptic.successCount)
            assertEquals(1, haptic.errorCount)
        }

    @Test
    fun testUniviewDeletesExistingStringSessionWithControlCharAndChecksLapiStatusCode() =
        runBlocking {
            val haptic = FakeHapticController()
            val calls = mutableListOf<String>()
            val ctrlByte = "\u0001"
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val req = chain.request()
                        calls.add("${req.method} ${req.url.encodedPath}")
                        val body =
                            when (req.method) {
                                "GET" -> """{"Response":{"StatusCode":0,"Data":{"Num":1,"StreamingInfoList":[{"ID":"autosendvideoxxx707","Src":{"StreamID":0,"Address":"$ctrlByte"},"TransMode":13,"Dest":{"Address":"rtmp://old"}}]}}}"""
                                "DELETE" -> """{"Response":{"ResponseCode":0,"StatusCode":0}}"""
                                else -> """{"Response":{"ResponseCode":0,"StatusCode":0,"StatusString":"Succeed"}}"""
                            }
                        buildResp(req, 200, "application/json", body)
                    }.build()

            val device = DiscoveredDevice("C4:79:05:03:8D:20", "10.0.0.192", vendor = CameraVendor.UNIVIEW)
            val result = ProvisioningCoordinator(client, haptic).provision(device, sampleTarget)

            assertTrue(result is ProvisionResult.Success)
            assertEquals("GET /LAPI/V1.0/Channels/0/Media/Video/Streams/Streamings", calls[0])
            assertEquals("DELETE /LAPI/V1.0/Channels/0/Media/Video/Streams/0/Streamings/autosendvideoxxx707", calls[1])
            assertEquals("POST /LAPI/V1.0/Channels/0/Media/Video/Streams/0/Streamings", calls[2])
        }

    @Test
    fun testUniviewCommonFailConfirmedViaReadbackReturnsSuccess() =
        runBlocking {
            val haptic = FakeHapticController()
            var getCount = 0
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val req = chain.request()
                        val body =
                            if (req.method == "GET") {
                                getCount++
                                if (getCount == 1) {
                                    """{"Response":{"StatusCode":0,"Data":{"Num":0,"StreamingInfoList":[]}}}"""
                                } else {
                                    """{"Response":{"StatusCode":0,"Data":{"Num":1,"StreamingInfoList":[{"ID":"autosendvideoxxx9","Src":{"StreamID":0,"Address":"\u0001"},"TransMode":13,"Dest":{"Address":"rtmp://live.pilgrimcloud.ru/live/test_stream"}}]}}}"""
                                }
                            } else {
                                """{"Response":{"ResponseCode":1,"StatusCode":1,"StatusString":"Common Fail"}}"""
                            }
                        buildResp(req, 200, "application/json", body)
                    }.build()

            val device = DiscoveredDevice("C4:79:05:03:8D:20", "10.0.0.192", vendor = CameraVendor.UNIVIEW)
            val result = ProvisioningCoordinator(client, haptic).provision(device, sampleTarget)

            assertTrue(result is ProvisionResult.Success)
            assertEquals(1, haptic.successCount)
            assertEquals(0, haptic.errorCount)
        }
}
