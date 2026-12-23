package com.pilgrimscan.feat.provision.coordinator

import com.pilgrimscan.feat.discovery.model.CameraVendor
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
        triggerHaptic: Boolean = true,
    ): ProvisionResult =
        withContext(Dispatchers.IO) {
            if (!supportsNativeRtmp(device.vendor)) {
                if (triggerHaptic) hapticController.vibrateError()
                return@withContext ProvisionResult.Failure("Native RTMP not supported for ${device.vendor.displayName}")
            }

            val formatter = ProvisionFormatterFactory.getFormatter(device.vendor)
            val payload = formatter.format(target)
            val targetUrl = "http://${device.ipAddress}:${device.httpPort}${payload.endpointPath}"
            val requestBuilder = Request.Builder().url(targetUrl)

            when (payload.httpMethod.uppercase()) {
                "PUT" -> {
                    val mediaType = payload.contentType?.toMediaTypeOrNull()
                    requestBuilder.put((payload.body ?: "").toRequestBody(mediaType))
                }
                "POST" -> {
                    val mediaType = payload.contentType?.toMediaTypeOrNull()
                    requestBuilder.post((payload.body ?: "").toRequestBody(mediaType))
                }
                else -> requestBuilder.get()
            }

            try {
                callFactory.newCall(requestBuilder.build()).execute().use { resp ->
                    val code = resp.code
                    val responseBody = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        if (isVendorErrorBody(responseBody)) {
                            if (triggerHaptic) hapticController.vibrateError()
                            ProvisionResult.Failure("Vendor rejected config: $responseBody", code)
                        } else {
                            if (triggerHaptic) hapticController.vibrateSuccess()
                            ProvisionResult.Success(code, responseBody)
                        }
                    } else {
                        if (triggerHaptic) hapticController.vibrateError()
                        ProvisionResult.Failure("HTTP $code: ${resp.message}", code)
                    }
                }
            } catch (e: IOException) {
                if (triggerHaptic) hapticController.vibrateError()
                ProvisionResult.Failure(e.message ?: "Network error")
            }
        }

    private fun isVendorErrorBody(body: String): Boolean {
        val lower = body.lowercase()
        return lower.contains("error") || lower.contains("fail") || lower.contains("bad request")
    }

    companion object {
        fun supportsNativeRtmp(vendor: CameraVendor): Boolean =
            vendor == CameraVendor.HIKVISION ||
                vendor == CameraVendor.DAHUA ||
                vendor == CameraVendor.UNIVIEW
    }
}
