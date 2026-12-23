package com.pilgrimscan.feat.cloud.client

import com.pilgrimscan.feat.cloud.model.BridgeSyncRequest
import com.pilgrimscan.feat.cloud.model.BridgeSyncResponse
import com.pilgrimscan.feat.cloud.model.CloudDevice
import com.pilgrimscan.feat.cloud.model.CloudLoginResponse
import com.pilgrimscan.feat.cloud.model.MfaPollRequest
import com.pilgrimscan.feat.cloud.model.MfaPollResponse
import com.pilgrimscan.feat.cloud.model.MfaVerifyRequest
import com.pilgrimscan.feat.cloud.storage.TokenStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class PilgrimApiClient(
    private val callFactory: Call.Factory,
    private val tokenStorage: TokenStorage,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val json: Json =
        Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        },
) {
    suspend fun login(email: String, password: String): Result<CloudLoginResponse> =
        withContext(Dispatchers.IO) {
            val form = FormBody.Builder().add("username", email.trim()).add("password", password).build()
            val request = Request.Builder().url("$baseUrl/auth/login").post(form).build()
            executeRequest(request) { body ->
                json.decodeFromString(CloudLoginResponse.serializer(), body).also { resp ->
                    resp.accessToken?.takeIf { it.isNotBlank() }?.let { tokenStorage.saveAuthToken(it) }
                }
            }
        }

    suspend fun verifyMfa(mfaTicket: String, code: String): Result<CloudLoginResponse> =
        withContext(Dispatchers.IO) {
            val payload = json.encodeToString(MfaVerifyRequest.serializer(), MfaVerifyRequest(mfaTicket, code.trim()))
            val request = Request.Builder().url("$baseUrl/auth/mfa/verify").post(payload.toRequestBody(JSON_MEDIA_TYPE)).build()
            executeRequest(request) { body ->
                json.decodeFromString(CloudLoginResponse.serializer(), body).also { resp ->
                    resp.accessToken?.takeIf { it.isNotBlank() }?.let { tokenStorage.saveAuthToken(it) }
                }
            }
        }

    suspend fun pollMfa(mfaTicket: String): Result<MfaPollResponse> =
        withContext(Dispatchers.IO) {
            val payload = json.encodeToString(MfaPollRequest.serializer(), MfaPollRequest(mfaTicket))
            val request = Request.Builder().url("$baseUrl/auth/mfa/poll").post(payload.toRequestBody(JSON_MEDIA_TYPE)).build()
            executeRequest(request) { body ->
                json.decodeFromString(MfaPollResponse.serializer(), body).also { resp ->
                    resp.accessToken?.takeIf { it.isNotBlank() }?.let { tokenStorage.saveAuthToken(it) }
                }
            }
        }

    suspend fun listDevices(): Result<List<CloudDevice>> =
        withContext(Dispatchers.IO) {
            val token = tokenStorage.getAuthToken() ?: return@withContext Result.failure(IllegalStateException("Unauthorized"))
            val request = Request.Builder().url("$baseUrl/devices/").header("Authorization", "Bearer $token").get().build()
            executeRequest(request) { body -> json.decodeFromString(ListSerializer(CloudDevice.serializer()), body) }
        }

    suspend fun listPendingSlots(): Result<List<CloudDevice>> =
        listDevices().map { devices -> devices.filter { !it.isOnline } }

    suspend fun getDevice(deviceId: String): Result<CloudDevice> =
        withContext(Dispatchers.IO) {
            val token = tokenStorage.getAuthToken() ?: return@withContext Result.failure(IllegalStateException("Unauthorized"))
            val request = Request.Builder().url("$baseUrl/devices/$deviceId").header("Authorization", "Bearer $token").get().build()
            executeRequest(request) { body -> json.decodeFromString(CloudDevice.serializer(), body) }
        }

    suspend fun syncBridge(requestData: BridgeSyncRequest): Result<BridgeSyncResponse> =
        withContext(Dispatchers.IO) {
            val token = tokenStorage.getAuthToken()?.takeIf { it.isNotBlank() }
            val claim = requestData.claimToken?.takeIf { it.isNotBlank() }
            if (token == null && claim == null) {
                return@withContext Result.failure(IllegalStateException("Unauthorized"))
            }
            val payload = json.encodeToString(BridgeSyncRequest.serializer(), requestData)
            val builder = Request.Builder().url("$baseUrl/bridge/sync").post(payload.toRequestBody(JSON_MEDIA_TYPE))
            if (token != null) builder.header("Authorization", "Bearer $token")
            executeRequest(builder.build()) { body -> json.decodeFromString(BridgeSyncResponse.serializer(), body) }
        }

    suspend fun pollDeviceOnline(
        deviceId: String,
        attempts: Int = 5,
        delayMs: Long = 1500L,
    ): Result<Boolean> {
        if (tokenStorage.getAuthToken().isNullOrBlank()) return Result.success(false)
        repeat(attempts.coerceAtLeast(1)) { index ->
            val result = getDevice(deviceId)
            if (result.isFailure) return Result.failure(result.exceptionOrNull() ?: IOException("Heartbeat error"))
            if (result.getOrNull()?.isOnline == true) return Result.success(true)
            if (index < attempts - 1) delay(delayMs)
        }
        return Result.success(false)
    }

    private fun <T> executeRequest(request: Request, parser: (String) -> T): Result<T> =
        try {
            callFactory.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    Result.success(parser(bodyStr))
                } else {
                    val detail = extractErrorDetail(bodyStr) ?: resp.message
                    Result.failure(IOException("HTTP ${resp.code}: $detail"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }

    private fun extractErrorDetail(body: String): String? =
        runCatching {
            json.parseToJsonElement(body).jsonObject["detail"]?.jsonPrimitive?.content
        }.getOrNull()?.takeIf { it.isNotBlank() }

    companion object {
        const val DEFAULT_BASE_URL = "https://pilgrimcloud.ru/api/v1"
        private val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
