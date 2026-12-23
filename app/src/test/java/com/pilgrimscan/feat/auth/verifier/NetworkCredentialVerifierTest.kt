package com.pilgrimscan.feat.auth.verifier

import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkCredentialVerifierTest {
    @Test
    fun givenHttpJpeg200_whenVerify_thenReturnsVerified() =
        runBlocking {
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .header("Content-Type", "image/jpeg")
                            .body(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()).toResponseBody("image/jpeg".toMediaType()))
                            .build()
                    }.build()

            val verifier = NetworkCredentialVerifier(client)
            val device =
                DiscoveredDevice(
                    macAddress = "AA:BB:CC:11:22:33",
                    ipAddress = "127.0.0.1",
                    httpPort = 80,
                    rtspPort = 0,
                    vendor = CameraVendor.HIKVISION,
                )

            val outcome = verifier.verify(device, CameraCredentials("admin", "ValidP@ss99"))
            assertEquals(AuthVerificationOutcome.VERIFIED, outcome)
        }

    @Test
    fun givenHttp401_whenVerify_thenReturnsRejected() =
        runBlocking {
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(401)
                            .message("Unauthorized")
                            .body("".toResponseBody("text/plain".toMediaType()))
                            .build()
                    }.build()

            val verifier = NetworkCredentialVerifier(client)
            val device =
                DiscoveredDevice(
                    macAddress = "AA:BB:CC:11:22:33",
                    ipAddress = "127.0.0.1",
                    httpPort = 80,
                    rtspPort = 0,
                    vendor = CameraVendor.DAHUA,
                )

            val outcome = verifier.verify(device, CameraCredentials("admin", "WrongP@ss99"))
            assertEquals(AuthVerificationOutcome.REJECTED, outcome)
        }

    @Test
    fun givenTpLinkWithoutHttp80_whenVerify_thenUsesRtspDescribeProbe() =
        runBlocking {
            MockRtspServer(expectedUser = "tapo_user", expectedPass = "TapoPass#2026").use { server ->
                val verifier = NetworkCredentialVerifier(OkHttpClient())
                val device =
                    DiscoveredDevice(
                        macAddress = "8C:90:2D:F6:4C:B9",
                        ipAddress = "127.0.0.1",
                        httpPort = 2020,
                        rtspPort = server.port,
                        vendor = CameraVendor.TP_LINK,
                        openPorts = setOf(554, 2020),
                    )

                assertEquals(
                    AuthVerificationOutcome.VERIFIED,
                    verifier.verify(device, CameraCredentials("tapo_user", "TapoPass#2026")),
                )
                assertEquals(
                    AuthVerificationOutcome.REJECTED,
                    verifier.verify(device, CameraCredentials("wrong_user", "TapoPass#2026")),
                )
            }
        }

    @Test
    fun givenHtml200LoginPageOnHttp_whenVerify_thenFallsBackToRtsp() =
        runBlocking {
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .header("Content-Type", "text/html")
                            .body("<html>login</html>".toResponseBody("text/html".toMediaType()))
                            .build()
                    }.build()

            MockRtspServer(expectedUser = "oem_admin", expectedPass = "OemSecure#1", validPath = "/h264Preview_01_sub").use { server ->
                val verifier = NetworkCredentialVerifier(client)
                val device =
                    DiscoveredDevice(
                        macAddress = "11:22:33:44:55:66",
                        ipAddress = "127.0.0.1",
                        httpPort = 80,
                        rtspPort = server.port,
                        vendor = CameraVendor.OEM_FALLBACK,
                    )

                assertEquals(
                    AuthVerificationOutcome.REJECTED,
                    verifier.verify(device, CameraCredentials("oem_admin", "wrong")),
                )
                assertEquals(
                    AuthVerificationOutcome.VERIFIED,
                    verifier.verify(device, CameraCredentials("oem_admin", "OemSecure#1")),
                )
            }
        }
}
