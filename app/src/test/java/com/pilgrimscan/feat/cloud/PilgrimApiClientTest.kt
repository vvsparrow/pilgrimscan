package com.pilgrimscan.feat.cloud

import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.cloud.model.BridgeCameraInput
import com.pilgrimscan.feat.cloud.model.BridgeSyncRequest
import com.pilgrimscan.feat.cloud.storage.TokenStorage
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PilgrimApiClientTest {
    private class FakeTokenStorage(
        var token: String? = "test_jwt_token",
    ) : TokenStorage {
        override fun getAuthToken(): String? = token
        override fun saveAuthToken(token: String) {
            this.token = token
        }
        override fun clearAuthToken() {
            this.token = null
        }
    }

    @Test
    fun testListPendingSlotsFiltersOnlineDevices() =
        runBlocking {
            val payload =
                """
                [
                  {"id":"1","name":"Gate","stream_path":"live/aaa","is_online":false,"stream_url":"rtmp://media.pilgrimcloud.ru:1935/live/aaa?key=k1"},
                  {"id":"2","name":"Hall","stream_path":"live/bbb","is_online":true,"stream_url":"rtmp://media.pilgrimcloud.ru:1935/live/bbb?key=k2"}
                ]
                """.trimIndent()
            var capturedPath: String? = null
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        capturedPath = chain.request().url.encodedPath
                        jsonResponse(chain, 200, payload)
                    }.build()

            val api = PilgrimApiClient(client, FakeTokenStorage())
            val result = api.listPendingSlots()

            assertTrue(result.isSuccess)
            assertEquals("/api/v1/devices/", capturedPath)
            val pending = result.getOrNull()!!
            assertEquals(1, pending.size)
            assertEquals("Gate", pending.first().name)
            assertFalse(pending.first().isOnline)
        }

    @Test
    fun testSyncBridgeAllowsClaimTokenWithoutBearerHeader() =
        runBlocking {
            var authHeader: String? = "unexpected"
            var capturedBody = ""
            val respJson =
                """
                {
                  "synced_count":1,
                  "devices":[
                    {"id":"d-1","name":"Dock 1","serial_number":"AA:BB:CC:DD:EE:FF","stream_path":"live/dock1","stream_key":"k9","is_online":false,"stream_url":"rtmp://media.pilgrimcloud.ru:1935/live/dock1?key=k9"}
                  ]
                }
                """.trimIndent()
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        authHeader = chain.request().header("Authorization")
                        val buffer = okio.Buffer()
                        chain.request().body?.writeTo(buffer)
                        capturedBody = buffer.readUtf8()
                        jsonResponse(chain, 201, respJson)
                    }.build()

            val api = PilgrimApiClient(client, FakeTokenStorage(token = null))
            val req = BridgeSyncRequest(claimToken = "claim_123", cameras = listOf(BridgeCameraInput("Dock 1", "192.168.1.50")))
            val result = api.syncBridge(req)

            assertTrue(result.isSuccess)
            assertNull(authHeader)
            assertTrue(capturedBody.contains(""""claim_token":"claim_123""""))
            assertEquals("rtmp://media.pilgrimcloud.ru:1935/live/dock1?key=k9", result.getOrNull()?.devices?.first()?.streamUrl)
        }

    @Test
    fun testSyncBridgeFailsLocallyWhenNeitherTokenNorClaimPresent() =
        runBlocking {
            val api = PilgrimApiClient(OkHttpClient(), FakeTokenStorage(token = null))
            val req = BridgeSyncRequest(claimToken = null, cameras = listOf(BridgeCameraInput("Dock 1", "192.168.1.50")))
            val result = api.syncBridge(req)
            assertTrue(result.isFailure)
        }

    @Test
    fun testPollDeviceOnlineTransitionsToTrue() =
        runBlocking {
            var calls = 0
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        calls++
                        val online = calls >= 2
                        val body = """{"id":"d-1","name":"Cam","stream_path":"live/c1","is_online":$online,"stream_url":"rtmp://media.pilgrimcloud.ru:1935/live/c1?key=k"}"""
                        jsonResponse(chain, 200, body)
                    }.build()

            val api = PilgrimApiClient(client, FakeTokenStorage())
            val result = api.pollDeviceOnline("d-1", attempts = 3, delayMs = 1L)

            assertTrue(result.isSuccess)
            assertEquals(true, result.getOrNull())
            assertEquals(2, calls)
        }

    private fun jsonResponse(chain: okhttp3.Interceptor.Chain, code: Int, body: String): Response =
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("OK")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
}
