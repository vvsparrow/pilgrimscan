package com.pilgrimscan.feat.discovery.onvif.parser

import com.pilgrimscan.feat.discovery.onvif.model.OnvifDevice
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.URI
import java.net.URLDecoder

class OnvifProbeMatchesParser {
    private val factory: XmlPullParserFactory =
        XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = true
        }

    fun parse(xml: String): List<OnvifDevice> {
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        val devices = mutableListOf<OnvifDevice>()
        var eventType = parser.eventType

        var currentEndpoint: String? = null
        var currentTypes: List<String> = emptyList()
        var currentScopes: List<String> = emptyList()
        var currentXAddrs: String? = null

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "Address" -> {
                            currentEndpoint = parser.nextText().trim()
                        }

                        "Types" -> {
                            currentTypes =
                                parser
                                    .nextText()
                                    .trim()
                                    .split("\\s+".toRegex())
                                    .filter { it.isNotBlank() }
                        }

                        "Scopes" -> {
                            currentScopes =
                                parser
                                    .nextText()
                                    .trim()
                                    .split("\\s+".toRegex())
                                    .filter { it.isNotBlank() }
                        }

                        "XAddrs" -> {
                            currentXAddrs = parser.nextText().trim()
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    if (parser.name == "ProbeMatch") {
                        val serviceUrl = currentXAddrs?.split("\\s+".toRegex())?.firstOrNull()
                        if (serviceUrl != null && currentEndpoint != null) {
                            createDevice(currentEndpoint, serviceUrl, currentTypes, currentScopes)?.let {
                                devices.add(it)
                            }
                        }
                        currentEndpoint = null
                        currentTypes = emptyList()
                        currentScopes = emptyList()
                        currentXAddrs = null
                    }
                }
            }
            eventType = parser.next()
        }

        return devices
    }

    private fun createDevice(
        endpoint: String,
        serviceUrl: String,
        types: List<String>,
        scopes: List<String>,
    ): OnvifDevice? {
        if (!isVideoTransmitter(serviceUrl, types, scopes)) return null

        val uri = runCatching { URI(serviceUrl) }.getOrNull() ?: return null
        val host = uri.host ?: return null
        val port = if (uri.port != -1) uri.port else 80

        val rawHardware = scopes.firstOrNull { it.contains("/hardware/", ignoreCase = true) }?.substringAfter("/hardware/")
        val hardware = rawHardware?.let { decodeUrlComponent(it) }

        val rawName = scopes.firstOrNull { it.contains("/name/", ignoreCase = true) }?.substringAfter("/name/")
        val name = rawName?.let { decodeUrlComponent(it) }?.replace('_', ' ')

        val mac = extractMac(scopes, endpoint)

        return OnvifDevice(
            endpointReference = endpoint,
            serviceUrl = serviceUrl,
            ipAddress = host,
            port = port,
            types = types,
            scopes = scopes,
            hardware = hardware,
            name = name,
            macAddress = mac,
        )
    }

    private fun isVideoTransmitter(
        serviceUrl: String,
        types: List<String>,
        scopes: List<String>,
    ): Boolean {
        val hasOnvifUrl = serviceUrl.contains("/onvif", ignoreCase = true) ||
            serviceUrl.contains("device_service", ignoreCase = true)
        val hasVideoType = types.any {
            it.contains("NetworkVideoTransmitter", ignoreCase = true) ||
                it.contains("Network_Video_Transmitter", ignoreCase = true)
        }
        val hasOnvifScope = scopes.any {
            it.contains("onvif://", ignoreCase = true) ||
                it.contains("video_encoder", ignoreCase = true) ||
                it.contains("Streaming", ignoreCase = true)
        }
        return hasOnvifUrl && (hasVideoType || hasOnvifScope || types.isEmpty())
    }

    private fun extractMac(scopes: List<String>, endpoint: String): String? {
        val macScope = scopes.firstOrNull {
            it.contains("/mac/", ignoreCase = true) || it.contains("/MAC/", ignoreCase = true)
        }
        if (macScope != null) {
            val raw = macScope.substringAfterLast('/')
            if (raw.isNotBlank()) return raw
        }

        val cleanUuid = endpoint.substringAfter("uuid:").replace("-", "")
        if (cleanUuid.length >= 12) {
            val candidate = cleanUuid.takeLast(12)
            if (candidate.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                return candidate.chunked(2).joinToString(":")
            }
        }
        return null
    }

    private fun decodeUrlComponent(value: String): String =
        runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
}
