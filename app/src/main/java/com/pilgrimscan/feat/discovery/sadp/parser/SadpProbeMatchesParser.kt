package com.pilgrimscan.feat.discovery.sadp.parser

import com.pilgrimscan.feat.discovery.sadp.model.SadpDevice
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

class SadpProbeMatchesParser {
    private val factory: XmlPullParserFactory =
        XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }

    fun parse(rawPayload: String): SadpDevice? {
        val xmlStartIndex = rawPayload.indexOf("<ProbeMatch>")
        if (xmlStartIndex == -1) return null

        val xmlContent = rawPayload.substring(xmlStartIndex)
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xmlContent))

        var macAddress: String? = null
        var ipAddress: String? = null
        var subnetMask: String? = null
        var gateway: String? = null
        var httpPort = 80
        var commandPort = 8000
        var deviceModel = ""
        var serialNumber = ""
        var softwareVersion = ""
        var isActivated = true

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "MAC" -> macAddress = parser.nextText().trim()
                    "IPv4Address" -> ipAddress = parser.nextText().trim()
                    "IPv4SubnetMask" -> subnetMask = parser.nextText().trim()
                    "IPv4Gateway" -> gateway = parser.nextText().trim()
                    "HttpPort" -> httpPort = parser.nextText().trim().toIntOrNull() ?: 80
                    "CommandPort" -> commandPort = parser.nextText().trim().toIntOrNull() ?: 8000
                    "DeviceDescription" -> deviceModel = parser.nextText().trim()
                    "DeviceSN" -> serialNumber = parser.nextText().trim()
                    "SoftwareVersion" -> softwareVersion = parser.nextText().trim()
                    "Activated" -> isActivated = parser.nextText().trim().toBoolean()
                }
            }
            eventType = parser.next()
        }

        if (macAddress == null || ipAddress == null) return null

        return SadpDevice(
            macAddress = normalizeMac(macAddress),
            ipAddress = ipAddress,
            subnetMask = subnetMask ?: "255.255.255.0",
            gateway = gateway ?: "0.0.0.0",
            httpPort = httpPort,
            commandPort = commandPort,
            deviceModel = deviceModel,
            serialNumber = serialNumber,
            softwareVersion = softwareVersion,
            isActivated = isActivated,
        )
    }

    private fun normalizeMac(mac: String): String = mac.replace("-", ":").uppercase()
}
