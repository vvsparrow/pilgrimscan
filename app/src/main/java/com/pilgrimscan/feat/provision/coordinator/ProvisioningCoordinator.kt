package com.pilgrimscan.feat.provision.coordinator

import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.formatter.ProvisionFormatterFactory
import com.pilgrimscan.feat.provision.haptic.HapticController
import com.pilgrimscan.feat.provision.model.RtmpTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class ProvisioningCoordinator(
    private val callFactory: Call.Factory,
    private val hapticController: HapticController,
) {
    suspend fun provision(
        device: DiscoveredDevice,
        target: RtmpTarget,
    ): ProvisionResult =
        withContext(Dispatchers.IO) {
            val formatter = ProvisionFormatterFactory.getFormatter(device.vendor)
            val payload = formatter.format(target)
            val targetUrl = "http://${device.ipAddress}:${device.httpPort}${payload.endpointPath}"

            val requestBuilder = Request.Builder().url(targetUrl)

            when (payload.httpMethod.uppercase()) {
                "PUT" -> {
                    val mediaType = payload.contentType?.toMediaTypeOrNull()
                    val body = (payload.body ?: "").toRequestBody(mediaType)
                    requestBuilder.put(body)
                }

                "POST" -> {
                    val mediaType = payload.contentType?.toMediaTypeOrNull()
                    val body = (payload.body ?: "").toRequestBody(mediaType)
                    requestBuilder.post(body)
                }

                "GET" -> {
                    requestBuilder.get()
                }

                else -> {
                    requestBuilder.get()
                }
            }

            try {
                val response = callFactory.newCall(requestBuilder.build()).execute()
                response.use { resp ->
                    val code = resp.code
                    val responseBody = resp.body?.string().orEmpty()

                    if (resp.isSuccessful) {
                        if (isVendorErrorBody(responseBody)) {
                            hapticController.vibrateError()
                            ProvisionResult.Failure("Vendor rejected config: $responseBody", code)
                        } else {
                            hapticController.vibrateSuccess()
                            ProvisionResult.Success(code, responseBody)
                        }
                    } else {
                        hapticController.vibrateError()
                        ProvisionResult.Failure("HTTP $code: ${resp.message}", code)
                    }
                }
            } catch (e: IOException) {
                hapticController.vibrateError()
                ProvisionResult.Failure(e.message ?: "Network error")
            }
        }

    private fun isVendorErrorBody(body: String): Boolean {
        val lower = body.lowercase()
        return lower.contains("error") || lower.contains("fail") || lower.contains("bad request")
    }
}
