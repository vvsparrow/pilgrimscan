package com.pilgrimscan.feat.cloud.client

import com.pilgrimscan.feat.cloud.model.CameraBindRequest
import com.pilgrimscan.feat.cloud.model.CameraBindResponse
import com.pilgrimscan.feat.cloud.model.ClientSlot
import com.pilgrimscan.feat.cloud.storage.TokenStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class PilgrimApiClient(
    private val callFactory: Call.Factory,
    private val tokenStorage: TokenStorage,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    suspend fun getAvailableSlots(): Result<List<ClientSlot>> =
        withContext(Dispatchers.IO) {
            val token = tokenStorage.getAuthToken() ?: return@withContext Result.failure(IllegalStateException("Unauthorized"))
            val request =
                Request
                    .Builder()
                    .url("$baseUrl/partner/slots")
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()

            executeRequest(request) { body ->
                json.decodeFromString<List<ClientSlot>>(body)
            }
        }

    suspend fun bindCamera(requestData: CameraBindRequest): Result<CameraBindResponse> =
        withContext(Dispatchers.IO) {
            val token = tokenStorage.getAuthToken() ?: return@withContext Result.failure(IllegalStateException("Unauthorized"))
            val payload = json.encodeToString(CameraBindRequest.serializer(), requestData)
            val body = payload.toRequestBody("application/json".toMediaType())

            val request =
                Request
                    .Builder()
                    .url("$baseUrl/cameras/bind")
                    .header("Authorization", "Bearer $token")
                    .post(body)
                    .build()

            executeRequest(request) { respBody ->
                json.decodeFromString<CameraBindResponse>(respBody)
            }
        }

    private fun <T> executeRequest(
        request: Request,
        parser: (String) -> T,
    ): Result<T> =
        try {
            val response = callFactory.newCall(request).execute()
            response.use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    Result.success(parser(bodyStr))
                } else {
                    Result.failure(IOException("HTTP ${resp.code}: ${resp.message}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }

    companion object {
        const val DEFAULT_BASE_URL = "https://pilgrimcloud.ru/api/v1"
    }
}
