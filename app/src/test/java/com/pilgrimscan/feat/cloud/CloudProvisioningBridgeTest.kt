package com.pilgrimscan.feat.cloud

import com.pilgrimscan.feat.cloud.bridge.CloudProvisioningBridge
import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
import com.pilgrimscan.feat.cloud.storage.TokenStorage
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.coordinator.ProvisionResult
import com.pilgrimscan.feat.provision.coordinator.ProvisioningCoordinator
import com.pilgrimscan.feat.provision.haptic.HapticController
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudProvisioningBridgeTest {
    private class FakeTokenStorage : TokenStorage {
        override fun getAuthToken(): String = "token_abc"
        override fun saveAuthToken(token: String) {}
        override fun clearAuthToken() {}
    }

    private class FakeHaptic : HapticController {
        override fun vibrateSuccess() {}
        override fun vibrateError() {}
    }

    @Test
    fun testOneTapHandoverSuccess() =
        runBlocking {
            var injectedEndpoint = ""
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val url = chain.request().url.toString()
                        if (url.contains("/bridge/sync")) {
                            Response.Builder()
                                .request(chain.request())
                                .protocol(Protocol.HTTP_1_1)
                                .code(201)
                                .message("Created")
                                .body(
                                    """
                                    {
                                      "synced_count":1,
                                      "devices":[
                                        {"id":"cam-42","name":"DS-2CD EEFF","stream_path":"live/partner_42","stream_key":"skey_1","is_online":false,"stream_url":"rtmp://media.pilgrimcloud.ru:1935/live/partner_42?key=skey_1"}
                                      ]
                                    }
                                    """.trimIndent().toResponseBody("application/json".toMediaType()),
                                ).build()
                        } else {
                            injectedEndpoint = chain.request().url.encodedPath
                            Response.Builder()
                                .request(chain.request())
                                .protocol(Protocol.HTTP_1_1)
                                .code(200)
                                .message("OK")
                                .body("<ResponseStatus><statusCode>1</statusCode><statusString>OK</statusString></ResponseStatus>".toResponseBody("application/xml".toMediaType()))
                                .build()
                        }
                    }.build()

            val api = PilgrimApiClient(client, FakeTokenStorage())
            val provCoordinator = ProvisioningCoordinator(client, FakeHaptic())
            val bridge = CloudProvisioningBridge(api, provCoordinator)

            val device = DiscoveredDevice("AA:BB:CC:DD:EE:FF", "192.168.1.64", vendor = CameraVendor.HIKVISION)
            val result = bridge.executeOneTapHandover(device)

            assertTrue(result is ProvisionResult.Success)
            assertTrue(injectedEndpoint == "/ISAPI/Streaming/channels/1/rtmp")
        }
}
