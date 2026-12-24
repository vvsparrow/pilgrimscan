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

        override fun vibrateSuccess() {
            successCount++
        }

        override fun vibrateError() {
            errorCount++
        }
    }

    @Test
    fun testHikvisionProvisionSuccessTriggersTactileFeedback() =
        runBlocking {
            val haptic = FakeHapticController()
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body("<ResponseStatus><statusCode>1</statusCode><statusString>OK</statusString></ResponseStatus>".toResponseBody("application/xml".toMediaType()))
                            .build()
                    }.build()

            val coordinator = ProvisioningCoordinator(client, haptic)
            val device = DiscoveredDevice("AA:BB:CC:DD:EE:FF", "192.168.1.64", vendor = CameraVendor.HIKVISION)

            val result = coordinator.provision(device, sampleTarget)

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
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body("Error: Invalid Parameter".toResponseBody("text/plain".toMediaType()))
                            .build()
                    }.build()

            val coordinator = ProvisioningCoordinator(client, haptic)
            val device = DiscoveredDevice("11:22:33:44:55:66", "192.168.1.108", vendor = CameraVendor.DAHUA)

            val result = coordinator.provision(device, sampleTarget)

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
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(401)
                            .message("Unauthorized")
                            .body("Unauthorized".toResponseBody("text/plain".toMediaType()))
                            .build()
                    }.build()

            val coordinator = ProvisioningCoordinator(client, haptic)
            val device = DiscoveredDevice("22:33:44:55:66:77", "192.168.1.200", vendor = CameraVendor.UNIVIEW)

            val result = coordinator.provision(device, sampleTarget)

            assertTrue(result is ProvisionResult.Failure)
            assertEquals(0, haptic.successCount)
            assertEquals(1, haptic.errorCount)
        }

    @Test
    fun testUniviewDeletesExistingStringSessionAndChecksLapiStatusCode() =
        runBlocking {
            val haptic = FakeHapticController()
            val calls = mutableListOf<String>()
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val req = chain.request()
                        calls.add("${req.method} ${req.url.encodedPath}")
                        val body =
                            when {
                                req.method == "GET" ->
                                    """{"Response":{"StatusCode":0,"Data":{"Num":1,"StreamingInfoList":[{"ID":"autosendvideoxxx707","Src":{"StreamID":0},"TransMode":13,"Dest":{"Address":"rtmp://old"}}]}}}"""
                                req.method == "DELETE" ->
                                    """{"Response":{"ResponseCode":0,"StatusCode":0}}"""
                                else ->
                                    """{"Response":{"ResponseCode":0,"StatusCode":0,"StatusString":"Succeed"}}"""
                            }
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(body.toResponseBody("application/json".toMediaType()))
                            .build()
                    }.build()

            val coordinator = ProvisioningCoordinator(client, haptic)
            val device = DiscoveredDevice("C4:79:05:03:8D:20", "10.0.0.192", vendor = CameraVendor.UNIVIEW)
            val result = coordinator.provision(device, sampleTarget)

            assertTrue(result is ProvisionResult.Success)
            assertEquals("GET /LAPI/V1.0/Channels/0/Media/Video/Streams/Streamings", calls[0])
            assertEquals("DELETE /LAPI/V1.0/Channels/0/Media/Video/Streams/0/Streamings/autosendvideoxxx707", calls[1])
            assertEquals("POST /LAPI/V1.0/Channels/0/Media/Video/Streams/0/Streamings", calls[2])
        }
}
