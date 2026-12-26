package com.pilgrimscan.feat.provision.coordinator

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.formatter.ProvisionFormatterFactory
import com.pilgrimscan.feat.provision.haptic.HapticController
import com.pilgrimscan.feat.provision.model.RtmpTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class ProvisioningCoordinator(
    private val callFactory: Call.Factory,
    private val hapticController: HapticController,
) {
    private val json = Json { ignoreUnknownKeys = true }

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

            if (device.vendor == CameraVendor.UNIVIEW) {
                clearUniviewRtmpStreams(device)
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
                            if (device.vendor == CameraVendor.UNIVIEW) {
                                delay(350L)
                                if (confirmUniviewRtmpActive(device, target)) {
                                    if (triggerHaptic) hapticController.vibrateSuccess()
                                    return@withContext ProvisionResult.Success(code, responseBody)
                                }
                            }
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

    private fun clearUniviewRtmpStreams(device: DiscoveredDevice) {
        val base = "http://${device.ipAddress}:${device.httpPort}"
        val listUrl = "$base/LAPI/V1.0/Channels/0/Media/Video/Streams/Streamings"
        runCatching {
            callFactory.newCall(Request.Builder().url(listUrl).get().build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val body = resp.body?.string().orEmpty().replace(CONTROL_CHARS_REGEX, "")
                val root = json.parseToJsonElement(body).jsonObject
                val items = root["Response"]?.jsonObject?.get("Data")?.jsonObject?.get("StreamingInfoList")?.jsonArray ?: return@use
                for (element in items) {
                    val obj = element.jsonObject
                    val transMode = obj["TransMode"]?.jsonPrimitive?.intOrNull
                    val sessionId = obj["ID"]?.jsonPrimitive?.contentOrNull
                    val streamId = obj["Src"]?.jsonObject?.get("StreamID")?.jsonPrimitive?.intOrNull ?: 0
                    if (transMode == 13 && !sessionId.isNullOrBlank()) {
                        val delUrl = "$base/LAPI/V1.0/Channels/0/Media/Video/Streams/$streamId/Streamings/$sessionId"
                        runCatching { callFactory.newCall(Request.Builder().url(delUrl).delete().build()).execute().close() }
                    }
                }
            }
        }
    }

    private fun confirmUniviewRtmpActive(
        device: DiscoveredDevice,
        target: RtmpTarget,
    ): Boolean {
        val listUrl = "http://${device.ipAddress}:${device.httpPort}/LAPI/V1.0/Channels/0/Media/Video/Streams/Streamings"
        return runCatching {
            callFactory.newCall(Request.Builder().url(listUrl).get().build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val body = resp.body?.string().orEmpty().replace(CONTROL_CHARS_REGEX, "")
                val root = json.parseToJsonElement(body).jsonObject
                val items = root["Response"]?.jsonObject?.get("Data")?.jsonObject?.get("StreamingInfoList")?.jsonArray ?: return@use false
                items.any { elem ->
                    val obj = elem.jsonObject
                    val mode = obj["TransMode"]?.jsonPrimitive?.intOrNull
                    val addr = obj["Dest"]?.jsonObject?.get("Address")?.jsonPrimitive?.content.orEmpty()
                    mode == 13 && addr.contains(target.host) && addr.contains(target.streamKey)
                }
            }
        }.getOrDefault(false)
    }

    private fun isVendorErrorBody(body: String): Boolean {
        val lower = body.lowercase()
        if (lower.contains("error") || lower.contains("fail") || lower.contains("bad request") || lower.contains("unsupport")) {
            return true
        }
        return LAPI_NONZERO_CODE.containsMatchIn(body)
    }

    companion object {
        private val CONTROL_CHARS_REGEX = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]")
        private val LAPI_NONZERO_CODE = Regex("\"(?:StatusCode|ResponseCode)\"\\s*:\\s*[1-9]\\d*")

        fun supportsNativeRtmp(vendor: CameraVendor): Boolean =
            vendor == CameraVendor.HIKVISION ||
                vendor == CameraVendor.DAHUA ||
                vendor == CameraVendor.UNIVIEW
    }
}
