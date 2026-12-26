package com.pilgrimscan.feat.provision.coordinator

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.provision.model.RtmpTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.IOException
import java.io.StringReader

sealed interface ReadbackResult {
    data object Verified : ReadbackResult
    data class Mismatch(val reason: String) : ReadbackResult
    data class Unsupported(val reason: String) : ReadbackResult
}

class RtmpReadbackVerifier(
    private val callFactory: Call.Factory,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    suspend fun verify(device: DiscoveredDevice, target: RtmpTarget): ReadbackResult =
        withContext(Dispatchers.IO) {
            val path =
                when (device.vendor) {
                    CameraVendor.HIKVISION -> "/ISAPI/Streaming/channels/1/rtmp"
                    CameraVendor.DAHUA -> "/cgi-bin/configManager.cgi?action=getConfig&name=RTMP"
                    CameraVendor.UNIVIEW -> "/LAPI/V1.0/Channels/0/Media/Video/Streams/Streamings"
                    else -> return@withContext ReadbackResult.Unsupported("No native readback for ${device.vendor.name}")
                }
            val url = "http://${device.ipAddress}:${device.httpPort}$path"
            try {
                callFactory.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext ReadbackResult.Mismatch("Readback HTTP ${resp.code}")
                    }
                    validateBody(device.vendor, body, target)
                }
            } catch (e: IOException) {
                ReadbackResult.Mismatch(e.message ?: "Readback I/O error")
            }
        }

    fun validateBody(vendor: CameraVendor, body: String, target: RtmpTarget): ReadbackResult =
        when (vendor) {
            CameraVendor.HIKVISION -> validateHikvisionXml(body, target)
            CameraVendor.DAHUA -> validateDahuaText(body, target)
            CameraVendor.UNIVIEW -> validateUniviewJson(body, target)
            else -> ReadbackResult.Unsupported("No native readback")
        }

    private fun validateHikvisionXml(xml: String, target: RtmpTarget): ReadbackResult =
        runCatching {
            val parser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(StringReader(xml))
            var enabled = false
            var storedUrl = ""
            while (parser.eventType != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG) {
                    when (parser.name.lowercase()) {
                        "enabled" -> enabled = parser.nextText().trim().equals("true", ignoreCase = true)
                        "url" -> storedUrl = parser.nextText().trim()
                    }
                }
                parser.next()
            }
            if (enabled && storedUrl.contains(target.host) && storedUrl.contains(target.streamKey)) {
                ReadbackResult.Verified
            } else {
                ReadbackResult.Mismatch("Hikvision readback mismatch")
            }
        }.getOrElse { ReadbackResult.Mismatch("Invalid Hikvision XML readback") }

    private fun validateDahuaText(text: String, target: RtmpTarget): ReadbackResult {
        val enabled = text.contains("RTMP.Enable=true", ignoreCase = true)
        val hasTarget = text.contains(target.host) && text.contains(target.app)
        return if (enabled && hasTarget) ReadbackResult.Verified else ReadbackResult.Mismatch("Dahua readback mismatch")
    }

    private fun validateUniviewJson(raw: String, target: RtmpTarget): ReadbackResult =
        runCatching {
            val clean = raw.replace(CONTROL_CHARS_REGEX, "")
            val root = json.parseToJsonElement(clean).jsonObject
            val dataObj = root["Response"]?.jsonObject?.get("Data")?.jsonObject
            if (dataObj != null) {
                val streams = dataObj["StreamingInfoList"]?.jsonArray ?: return@runCatching ReadbackResult.Mismatch("Missing StreamingInfoList")
                val matched =
                    streams.any { elem ->
                        val item = elem.jsonObject
                        val mode = item["TransMode"]?.jsonPrimitive?.intOrNull
                        val addr = item["Dest"]?.jsonObject?.get("Address")?.jsonPrimitive?.content.orEmpty()
                        mode == 13 && addr.contains(target.host) && addr.contains(target.streamKey)
                    }
                if (matched) ReadbackResult.Verified else ReadbackResult.Mismatch("Uniview RTMP stream mismatch")
            } else {
                val enabled = root["Enabled"]?.jsonPrimitive?.intOrNull == 1
                val storedUrl = root["URL"]?.jsonPrimitive?.content.orEmpty()
                if (enabled && storedUrl.contains(target.host) && storedUrl.contains(target.streamKey)) {
                    ReadbackResult.Verified
                } else {
                    ReadbackResult.Mismatch("Uniview readback mismatch")
                }
            }
        }.getOrElse { ReadbackResult.Mismatch("Invalid Uniview JSON readback") }

    companion object {
        private val CONTROL_CHARS_REGEX = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]")
    }
}
