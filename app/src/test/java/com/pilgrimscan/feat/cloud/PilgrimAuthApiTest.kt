package com.pilgrimscan.feat.cloud

import com.pilgrimscan.feat.cloud.client.PilgrimApiClient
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

class PilgrimAuthApiTest {
    private class FakeTokenStorage(
        var token: String? = null,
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
    fun testLoginWithMfaAndVerifyHandlesNullAvailableChannels() =
        runBlocking {
            val storage = FakeTokenStorage()
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val path = chain.request().url.encodedPath
                        val body =
                            when {
                                path.endsWith("/auth/login") ->
                                    """{"access_token":null,"token_type":"bearer","mfa_required":true,"mfa_ticket":"tkt_1","channel":"totp","available_channels":["email","totp"]}"""
                                path.endsWith("/auth/mfa/verify") ->
                                    """{"access_token":"jwt_final_999","token_type":"bearer","mfa_required":false,"mfa_ticket":null,"channel":null,"available_channels":null,"dev_code":null}"""
                                else -> """{"detail":"unexpected"}"""
                            }
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(body.toResponseBody("application/json".toMediaType()))
                            .build()
                    }.build()

            val api = PilgrimApiClient(client, storage)
            val login = api.login("partner@pilgrimcloud.ru", "secret")
            assertTrue(login.isSuccess)
            assertTrue(login.getOrNull()?.mfaRequired == true)
            assertEquals("tkt_1", login.getOrNull()?.mfaTicket)

            val verify = api.verifyMfa("tkt_1", "123456")
            assertTrue(verify.isSuccess)
            assertEquals("jwt_final_999", storage.getAuthToken())
        }

    @Test
    fun testHttpErrorExtractsDetailMessage() =
        runBlocking {
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(401)
                            .message("Unauthorized")
                            .body("""{"detail":"Invalid MFA ticket"}""".toResponseBody("application/json".toMediaType()))
                            .build()
                    }.build()

            val api = PilgrimApiClient(client, FakeTokenStorage())
            val res = api.pollMfa("bad")
            assertTrue(res.isFailure)
            assertTrue(res.exceptionOrNull()?.message?.contains("Invalid MFA ticket") == true)
        }
}
