package com.pilgrimscan.feat.provision.codec

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HardProfileConfiguratorTest {
    @Test
    fun testHikvisionAppliesViaIsapiReadModifyWrite() =
        runBlocking {
            var putBody = ""
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val req = chain.request()
                        if (req.method == "GET") {
                            response(chain, 200, "application/xml", "<StreamingChannel><Video><videoCodecType>H.265</videoCodecType><maxFrameRate>2500</maxFrameRate></Video></StreamingChannel>")
                        } else {
                            val buf = okio.Buffer()
                            req.body?.writeTo(buf)
                            putBody = buf.readUtf8()
                            response(chain, 200, "application/xml", "<ResponseStatus><statusCode>1</statusCode></ResponseStatus>")
                        }
                    }.build()

            val device = DiscoveredDevice("AA:BB:CC:00:11:22", "192.168.1.64", vendor = CameraVendor.HIKVISION)
            val res = HardProfileConfigurator(client).apply(device)

            assertEquals(HardProfileResult.Applied("ISAPI"), res)
            assertTrue(putBody.contains("<videoCodecType>H.264</videoCodecType>"))
            assertTrue(putBody.contains("<maxFrameRate>1500</maxFrameRate>"))
        }

    @Test
    fun testUniviewAppliesViaLapiDetailInfosAndUnmutesAudio() =
        runBlocking {
            var videoPutBody = ""
            var audioPutBody = ""
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val req = chain.request()
                        val path = req.url.encodedPath
                        if (path.endsWith("Audio/Input")) {
                            if (req.method == "GET") {
                                response(chain, 200, "application/json", """{"Response":{"StatusCode":0,"Data":{"IsMute":1,"EncodeFormat":2,"AudioInputList":[{"ID":1,"Enabled":1,"Mode":1}]}}}""")
                            } else {
                                val buf = okio.Buffer()
                                req.body?.writeTo(buf)
                                audioPutBody = buf.readUtf8()
                                response(chain, 200, "application/json", """{"Response":{"StatusCode":0,"StatusString":"Succeed"}}""")
                            }
                        } else if (req.method == "GET") {
                            response(
                                chain,
                                200,
                                "application/json",
                                """{"Response":{"StatusCode":0,"Data":{"Num":1,"VideoStreamInfos":[{"ID":0,"Enabled":1,"VideoEncodeInfo":{"EncodeFormat":2,"Resolution":{"Width":1920,"Height":1080},"BitRate":2048,"FrameRate":25,"IFrameInterval":50}}]}}}""",
                            )
                        } else {
                            val buf = okio.Buffer()
                            req.body?.writeTo(buf)
                            videoPutBody = buf.readUtf8()
                            response(chain, 200, "application/json", """{"Response":{"StatusCode":0,"StatusString":"Succeed"}}""")
                        }
                    }.build()

            val device = DiscoveredDevice("C4:79:05:03:8D:20", "10.0.0.192", vendor = CameraVendor.UNIVIEW)
            val res = HardProfileConfigurator(client).apply(device)

            assertEquals(HardProfileResult.Applied("LAPI"), res)
            assertTrue(videoPutBody.contains(""""EncodeFormat":1"""))
            assertTrue(videoPutBody.contains(""""FrameRate":15"""))
            assertTrue(audioPutBody.contains(""""IsMute":0"""))
            assertTrue(audioPutBody.contains(""""EncodeFormat":1"""))
        }

    @Test
    fun testOnvifFallbackRunsGetAndSetEncoderConfiguration() =
        runBlocking {
            val capturedUrls = mutableListOf<String>()
            var lastSoap = ""
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val req = chain.request()
                        capturedUrls.add(req.url.toString())
                        val buf = okio.Buffer()
                        req.body?.writeTo(buf)
                        lastSoap = buf.readUtf8()
                        val body =
                            if (lastSoap.contains("GetVideoEncoderConfigurations")) {
                                """<Envelope><Body><GetVideoEncoderConfigurationsResponse><Configurations token="EncToken_7"><Name>Main</Name><UseCount>1</UseCount><Encoding>H264</Encoding><Resolution><Width>2560</Width><Height>1440</Height></Resolution></Configurations></GetVideoEncoderConfigurationsResponse></Body></Envelope>"""
                            } else {
                                """<Envelope><Body><SetVideoEncoderConfigurationResponse/></Body></Envelope>"""
                            }
                        response(chain, 200, "application/xml", body)
                    }.build()

            val device =
                DiscoveredDevice(
                    macAddress = "11:22:33:44:55:66",
                    ipAddress = "192.168.1.90",
                    vendor = CameraVendor.ONVIF_GENERIC,
                    onvifServiceUrl = "http://192.168.1.90/onvif/device_service",
                )
            val res = HardProfileConfigurator(client).apply(device)

            assertEquals(HardProfileResult.Applied("ONVIF"), res)
            assertEquals("http://192.168.1.90/onvif/media_service", capturedUrls.first())
            assertTrue(lastSoap.contains("""token="EncToken_7""""))
            assertTrue(lastSoap.contains(">1920<"))
        }

    private fun response(chain: okhttp3.Interceptor.Chain, code: Int, mime: String, body: String): Response =
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(body.toResponseBody(mime.toMediaType()))
            .build()
}
