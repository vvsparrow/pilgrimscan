package com.pilgrimscan.feat.provision.formatter

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.provision.model.ProvisionPayload
import com.pilgrimscan.feat.provision.model.RtmpTarget
import java.net.URLEncoder

interface VendorPayloadFormatter {
    fun format(target: RtmpTarget): ProvisionPayload
}

class HikvisionPayloadFormatter : VendorPayloadFormatter {
    override fun format(target: RtmpTarget): ProvisionPayload {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <RTMP>
                <enabled>true</enabled>
                <url>${target.fullUrl}</url>
                <destType>custom</destType>
            </RTMP>
        """.trimIndent()

        return ProvisionPayload(
            httpMethod = "PUT",
            endpointPath = "/ISAPI/Streaming/channels/1/rtmp",
            body = xml,
            contentType = "application/xml"
        )
    }
}

class DahuaPayloadFormatter : VendorPayloadFormatter {
    override fun format(target: RtmpTarget): ProvisionPayload {
        val encodedUrl = URLEncoder.encode(target.fullUrl, "UTF-8")
        val query = "/cgi-bin/configManager.cgi?action=setConfig&RTMP.Enable=true&RTMP.Address=${target.host}&RTMP.Port=${target.port}&RTMP.URL=$encodedUrl"

        return ProvisionPayload(
            httpMethod = "GET",
            endpointPath = query,
            body = null,
            contentType = null
        )
    }
}

class UniviewPayloadFormatter : VendorPayloadFormatter {
    override fun format(target: RtmpTarget): ProvisionPayload {
        val json = """{"Enabled":1,"URL":"${target.fullUrl}"}"""

        return ProvisionPayload(
            httpMethod = "PUT",
            endpointPath = "/LAPI/V1.0/System/Network/Interfaces/RTMP",
            body = json,
            contentType = "application/json"
        )
    }
}

object ProvisionFormatterFactory {
    fun getFormatter(vendor: CameraVendor): VendorPayloadFormatter {
        return when (vendor) {
            CameraVendor.HIKVISION -> HikvisionPayloadFormatter()
            CameraVendor.DAHUA -> DahuaPayloadFormatter()
            CameraVendor.UNIVIEW -> UniviewPayloadFormatter()
            CameraVendor.TP_LINK,
            CameraVendor.ONVIF_GENERIC,
            CameraVendor.OEM_FALLBACK,
            CameraVendor.UNKNOWN -> HikvisionPayloadFormatter()
        }
    }
}
