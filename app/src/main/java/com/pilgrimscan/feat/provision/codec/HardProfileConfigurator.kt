package com.pilgrimscan.feat.provision.codec

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class HardProfileConfigurator(
    private val callFactory: Call.Factory,
    private val spec: HardProfileSpec = HardProfileSpec(),
) {
    suspend fun apply(device: DiscoveredDevice): HardProfileResult =
        withContext(Dispatchers.IO) {
            when (device.vendor) {
                CameraVendor.HIKVISION -> {
                    val isapi = tryHikvisionIsapi(device)
                    if (isapi is HardProfileResult.Applied) return@withContext isapi
                    tryOnvifMedia(device) ?: isapi
                }
                CameraVendor.DAHUA -> {
                    val cgi = tryDahuaCgi(device)
                    if (cgi is HardProfileResult.Applied) return@withContext cgi
                    tryOnvifMedia(device) ?: cgi
                }
                CameraVendor.UNIVIEW -> {
                    val lapi = tryUniviewLapi(device)
                    if (lapi is HardProfileResult.Applied) {
                        unmuteUniviewAudio(device)
                        return@withContext lapi
                    }
                    tryOnvifMedia(device) ?: lapi ?: HardProfileResult.Skipped("No media configuration endpoint")
                }
                else -> tryOnvifMedia(device) ?: HardProfileResult.Skipped("No media configuration endpoint")
            }
        }

    private fun tryHikvisionIsapi(device: DiscoveredDevice): HardProfileResult {
        val url = "http://${device.ipAddress}:${device.httpPort}/ISAPI/Streaming/channels/101"
        return try {
            val getResp = callFactory.newCall(Request.Builder().url(url).get().build()).execute()
            val rawXml = getResp.use { if (it.isSuccessful) it.body?.string().orEmpty() else return HardProfileResult.Failed("ISAPI GET HTTP ${it.code}") }
            val updatedXml = VendorCodecMutator.rewriteHikvisionChannelXml(rawXml, spec)
                ?: return HardProfileResult.Skipped("Unsupported ISAPI channel schema")
            val putReq = Request.Builder().url(url).put(updatedXml.toRequestBody(XML_MEDIA)).build()
            callFactory.newCall(putReq).execute().use { putResp ->
                if (putResp.isSuccessful) HardProfileResult.Applied("ISAPI") else HardProfileResult.Failed("ISAPI PUT HTTP ${putResp.code}")
            }
        } catch (e: IOException) {
            HardProfileResult.Failed(e.message ?: "ISAPI I/O error")
        }
    }

    private fun tryDahuaCgi(device: DiscoveredDevice): HardProfileResult {
        val path = VendorCodecMutator.buildDahuaEncodeSetPath(spec)
        val url = "http://${device.ipAddress}:${device.httpPort}$path"
        return try {
            callFactory.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful && !body.lowercase().contains("error")) {
                    HardProfileResult.Applied("CGI")
                } else {
                    HardProfileResult.Failed("CGI HTTP ${resp.code}")
                }
            }
        } catch (e: IOException) {
            HardProfileResult.Failed(e.message ?: "CGI I/O error")
        }
    }

    private fun tryUniviewLapi(device: DiscoveredDevice): HardProfileResult? {
        val url = "http://${device.ipAddress}:${device.httpPort}/LAPI/V1.0/Channel/0/Media/Video/Streams/DetailInfos"
        return try {
            val getResp = callFactory.newCall(Request.Builder().url(url).get().build()).execute()
            val rawJson = getResp.use { if (it.isSuccessful) it.body?.string().orEmpty() else return null }
            val updatedJson = VendorCodecMutator.rewriteUniviewDetailInfosJson(rawJson, spec) ?: return null
            val putReq = Request.Builder().url(url).put(updatedJson.toRequestBody(JSON_MEDIA)).build()
            callFactory.newCall(putReq).execute().use { putResp ->
                val putBody = putResp.body?.string().orEmpty()
                if (putResp.isSuccessful && !putBody.contains("UnSupport") && !Regex("\"StatusCode\"\\s*:\\s*[1-9]").containsMatchIn(putBody)) {
                    HardProfileResult.Applied("LAPI")
                } else {
                    HardProfileResult.Failed("LAPI PUT HTTP ${putResp.code}")
                }
            }
        } catch (_: IOException) {
            null
        }
    }

    private fun unmuteUniviewAudio(device: DiscoveredDevice) {
        val url = "http://${device.ipAddress}:${device.httpPort}/LAPI/V1.0/Media/Audio/Input"
        runCatching {
            val getResp = callFactory.newCall(Request.Builder().url(url).get().build()).execute()
            val rawJson = getResp.use { if (it.isSuccessful) it.body?.string().orEmpty() else return }
            val updatedJson = VendorCodecMutator.rewriteUniviewAudioInputJson(rawJson) ?: return
            callFactory.newCall(Request.Builder().url(url).put(updatedJson.toRequestBody(JSON_MEDIA)).build()).execute().close()
        }
    }

    private fun tryOnvifMedia(device: DiscoveredDevice): HardProfileResult? {
        val urls = resolveMediaUrls(device)
        if (urls.isEmpty()) return null
        var lastError: String? = null
        for (mediaUrl in urls) {
            val result = executeOnvifFlow(mediaUrl)
            if (result is HardProfileResult.Applied) return result
            if (result is HardProfileResult.Failed) lastError = result.errorMessage
        }
        return HardProfileResult.Failed(lastError ?: "ONVIF media rejected")
    }

    private fun executeOnvifFlow(mediaUrl: String): HardProfileResult =
        try {
            val getReq =
                Request.Builder()
                    .url(mediaUrl)
                    .post(OnvifMediaProfileCodec.buildGetConfigurationsSoap().toRequestBody(SOAP_GET_MEDIA))
                    .build()
            val existing =
                callFactory.newCall(getReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        OnvifMediaProfileCodec.parseFirstVideoEncoderConfig(resp.body?.string().orEmpty())
                    } else {
                        null
                    }
                }
            val setBody = OnvifMediaProfileCodec.buildSetConfigurationSoap(existing, spec)
            val setReq = Request.Builder().url(mediaUrl).post(setBody.toRequestBody(SOAP_SET_MEDIA)).build()
            callFactory.newCall(setReq).execute().use { resp ->
                if (resp.isSuccessful) HardProfileResult.Applied("ONVIF") else HardProfileResult.Failed("ONVIF HTTP ${resp.code}")
            }
        } catch (e: IOException) {
            HardProfileResult.Failed(e.message ?: "ONVIF I/O error")
        }

    private fun resolveMediaUrls(device: DiscoveredDevice): List<String> {
        val base = device.onvifServiceUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return emptyList()
        val mediaVariant = if (base.contains("device_service")) base.replace("device_service", "media_service") else null
        return listOfNotNull(mediaVariant, base).distinct()
    }

    companion object {
        private val XML_MEDIA = "application/xml".toMediaType()
        private val JSON_MEDIA = "application/json".toMediaType()
        private val SOAP_GET_MEDIA =
            "application/soap+xml; charset=utf-8; action=\"http://www.onvif.org/ver10/media/wsdl/GetVideoEncoderConfigurations\"".toMediaType()
        private val SOAP_SET_MEDIA =
            "application/soap+xml; charset=utf-8; action=\"http://www.onvif.org/ver10/media/wsdl/SetVideoEncoderConfiguration\"".toMediaType()
    }
}
