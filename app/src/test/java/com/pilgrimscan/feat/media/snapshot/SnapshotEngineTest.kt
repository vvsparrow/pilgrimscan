package com.pilgrimscan.feat.media.snapshot

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SnapshotEngineTest {
    private val jpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())

    @Test
    fun testFetchSnapshotReturnsBytesOnSuccess() =
        runBlocking {
            val client =
                OkHttpClient
                    .Builder()
                    .addInterceptor { chain ->
                        Response
                            .Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .header("Content-Type", "image/jpeg")
                            .body(jpegBytes.toResponseBody("image/jpeg".toMediaType()))
                            .build()
                    }.build()

            val engine = SnapshotEngine(client)
            val device =
                DiscoveredDevice(
                    macAddress = "AA:BB:CC:DD:EE:FF",
                    ipAddress = "192.168.1.64",
                    vendor = CameraVendor.HIKVISION,
                )

            val bytes = engine.fetchSnapshot(device)
            assertNotNull(bytes)
            assertArrayEquals(jpegBytes, bytes)
        }

    @Test
    fun testFetchSnapshotFallsBackOn404() =
        runBlocking {
            val client =
                OkHttpClient
                    .Builder()
                    .addInterceptor { chain ->
                        val url = chain.request().url.toString()
                        if (url.contains("101/picture")) {
                            Response
                                .Builder()
                                .request(chain.request())
                                .protocol(Protocol.HTTP_1_1)
                                .code(404)
                                .message("Not Found")
                                .body("".toResponseBody("text/plain".toMediaType()))
                                .build()
                        } else {
                            Response
                                .Builder()
                                .request(chain.request())
                                .protocol(Protocol.HTTP_1_1)
                                .code(200)
                                .message("OK")
                                .header("Content-Type", "image/jpeg")
                                .body(jpegBytes.toResponseBody("image/jpeg".toMediaType()))
                                .build()
                        }
                    }.build()

            val engine = SnapshotEngine(client)
            val device =
                DiscoveredDevice(
                    macAddress = "AA:BB:CC:DD:EE:FF",
                    ipAddress = "192.168.1.64",
                    vendor = CameraVendor.HIKVISION,
                )

            val resolvedUrl = engine.resolveValidSnapshotUrl(device)
            assertEquals("http://192.168.1.64:80/ISAPI/Streaming/channels/1/picture", resolvedUrl)
        }

    @Test
    fun testFetchSnapshotReturnsNullWhenAllFail() =
        runBlocking {
            val client =
                OkHttpClient
                    .Builder()
                    .addInterceptor { chain ->
                        Response
                            .Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(500)
                            .message("Internal Error")
                            .body("".toResponseBody("text/plain".toMediaType()))
                            .build()
                    }.build()

            val engine = SnapshotEngine(client)
            val device =
                DiscoveredDevice(
                    macAddress = "AA:BB:CC:DD:EE:FF",
                    ipAddress = "192.168.1.64",
                    vendor = CameraVendor.HIKVISION,
                )

            val bytes = engine.fetchSnapshot(device)
            assertNull(bytes)
        }
}
