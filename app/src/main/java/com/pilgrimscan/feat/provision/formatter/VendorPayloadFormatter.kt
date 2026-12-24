package com.pilgrimscan.feat.provision.formatter

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.provision.model.ProvisionPayload
import com.pilgrimscan.feat.provision.model.RtmpTarget
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringWriter
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

interface VendorPayloadFormatter {
    fun format(target: RtmpTarget): ProvisionPayload
}

@Serializable
private data class UniviewStreamSrc(
    @SerialName("StreamID")
    val streamId: Int,
)

@Serializable
private data class UniviewStreamDest(
    @SerialName("Address")
    val address: String,
    @SerialName("Port")
    val port: Int,
)

@Serializable
private data class UniviewRtmpPayload(
    @SerialName("Src")
    val src: UniviewStreamSrc,
    @SerialName("Dest")
    val dest: UniviewStreamDest,
    @SerialName("TransMode")
    val transMode: Int,
    @SerialName("IsReservedAfterReboot")
    val isReservedAfterReboot: Int,
)

class HikvisionPayloadFormatter : VendorPayloadFormatter {
    override fun format(target: RtmpTarget): ProvisionPayload {
        val writer = StringWriter()
        val serializer = XmlPullParserFactory.newInstance().newSerializer()
        serializer.setOutput(writer)
        serializer.startDocument("UTF-8", null)
        serializer.startTag(null, "RTMP")
        writeTextTag(serializer, "enabled", "true")
        writeTextTag(serializer, "url", target.fullUrl)
        writeTextTag(serializer, "destType", "custom")
        serializer.endTag(null, "RTMP")
        serializer.endDocument()

        return ProvisionPayload(
            httpMethod = "PUT",
            endpointPath = "/ISAPI/Streaming/channels/1/rtmp",
            body = writer.toString(),
            contentType = "application/xml",
        )
    }

    private fun writeTextTag(
        serializer: org.xmlpull.v1.XmlSerializer,
        tag: String,
        value: String,
    ) {
        serializer.startTag(null, tag)
        serializer.text(value)
        serializer.endTag(null, tag)
    }
}

class DahuaPayloadFormatter : VendorPayloadFormatter {
    override fun format(target: RtmpTarget): ProvisionPayload {
        val utf8 = StandardCharsets.UTF_8.name()
        val encodedHost = URLEncoder.encode(target.host, utf8)
        val encodedUrl = URLEncoder.encode(target.fullUrl, utf8)
        val query =
            "/cgi-bin/configManager.cgi?action=setConfig" +
                "&RTMP.Enable=true" +
                "&RTMP.Address=$encodedHost" +
                "&RTMP.Port=${target.port}" +
                "&RTMP.URL=$encodedUrl"

        return ProvisionPayload(
            httpMethod = "GET",
            endpointPath = query,
            body = null,
            contentType = null,
        )
    }
}

class UniviewPayloadFormatter : VendorPayloadFormatter {
    override fun format(target: RtmpTarget): ProvisionPayload {
        val payload =
            UniviewRtmpPayload(
                src = UniviewStreamSrc(streamId = 0),
                dest = UniviewStreamDest(address = target.fullUrl, port = target.port),
                transMode = 13,
                isReservedAfterReboot = 1,
            )
        val json = compactJson.encodeToString(UniviewRtmpPayload.serializer(), payload)

        return ProvisionPayload(
            httpMethod = "POST",
            endpointPath = "/LAPI/V1.0/Channels/0/Media/Video/Streams/0/Streamings",
            body = json,
            contentType = "application/json",
        )
    }

    companion object {
        private val compactJson = Json { encodeDefaults = true }
    }
}

object ProvisionFormatterFactory {
    fun getFormatter(vendor: CameraVendor): VendorPayloadFormatter =
        when (vendor) {
            CameraVendor.HIKVISION -> HikvisionPayloadFormatter()
            CameraVendor.DAHUA -> DahuaPayloadFormatter()
            CameraVendor.UNIVIEW -> UniviewPayloadFormatter()
            CameraVendor.TP_LINK,
            CameraVendor.ONVIF_GENERIC,
            CameraVendor.OEM_FALLBACK,
            CameraVendor.UNKNOWN -> HikvisionPayloadFormatter()
        }
}
