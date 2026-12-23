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
                            xmlResponse(chain, 200, "<StreamingChannel><Video><videoCodecType>H.265</videoCodecType><maxFrameRate>2500</maxFrameRate></Video></StreamingChannel>")
                        } else {
                            val buf = okio.Buffer()
                            req.body?.writeTo(buf)
                            putBody = buf.readUtf8()
                            xmlResponse(chain, 200, "<ResponseStatus><statusCode>1</statusCode></ResponseStatus>")
                        }
                    }.build()

            val device = DiscoveredDevice("AA:BB:CC:00:11:22", "192.168.1.64", vendor = CameraVendor.HIKVISION)
            val res = HardProfileConfigurator(client).apply(device)

            assertEquals(HardProfileResult.Applied("ISAPI"), res)
            assertTrue(putBody.contains("<videoCodecType>H.264</videoCodecType>"))
            assertTrue(putBody.contains("<maxFrameRate>1500</maxFrameRate>"))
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
                        xmlResponse(chain, 200, body)
                    }.build()

            val device =
                DiscoveredDevice(
                    macAddress = "11:22:33:44:55:66",
                    ipAddress = "192.168.1.90",
                    vendor = CameraVendor.UNIVIEW,
                    onvifServiceUrl = "http://192.168.1.90/onvif/device_service",
                )
            val res = HardProfileConfigurator(client).apply(device)

            assertEquals(HardProfileResult.Applied("ONVIF"), res)
            assertEquals("http://192.168.1.90/onvif/media_service", capturedUrls.first())
            assertTrue(lastSoap.contains("""token="EncToken_7""""))
            assertTrue(lastSoap.contains(">1920<"))
        }

    private fun xmlResponse(chain: okhttp3.Interceptor.Chain, code: Int, body: String): Response =
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(body.toResponseBody("application/xml".toMediaType()))
            .build()
}
