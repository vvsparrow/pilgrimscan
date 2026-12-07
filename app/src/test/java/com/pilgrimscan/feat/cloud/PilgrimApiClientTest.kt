package com.pilgrimscan.feat.cloud

import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.cloud.model.CameraBindRequest
import com.pilgrimscan.feat.cloud.storage.TokenStorage
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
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
    fun testGetAvailableSlotsSuccess() =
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
                            .body(
                                """[{"slotId":"slot-1","clientName":"Client Alpha","isOccupied":false}]""".toResponseBody(
                                    "application/json".toMediaType(),
                                ),
                            ).build()
                    }.build()

            val api = PilgrimApiClient(client, FakeTokenStorage())
            val result = api.getAvailableSlots()

            assertTrue(result.isSuccess)
            val slots = result.getOrNull()!!
            assertEquals(1, slots.size)
            assertEquals("slot-1", slots.first().slotId)
        }

    @Test
    fun testBindCameraReturnsRtmpTarget() =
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
                            .body(
                                """{"status":"ok","rtmpStreamUrl":"rtmp://live.pilgrimcloud.ru/live/test_stream","referralFeePercent":30.0}"""
                                    .toResponseBody(
                                        "application/json".toMediaType(),
                                    ),
                            ).build()
                    }.build()

            val api = PilgrimApiClient(client, FakeTokenStorage())
            val req = CameraBindRequest("slot-1", "AA:BB:CC:DD:EE:FF", "HIKVISION", "DS-2CD")
            val result = api.bindCamera(req)

            assertTrue(result.isSuccess)
            assertEquals("rtmp://live.pilgrimcloud.ru/live/test_stream", result.getOrNull()?.rtmpStreamUrl)
            assertEquals(30.0, result.getOrNull()?.referralFeePercent)
        }
}
