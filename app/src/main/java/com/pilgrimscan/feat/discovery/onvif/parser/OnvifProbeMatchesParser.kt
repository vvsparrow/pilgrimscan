package com.pilgrimscan.feat.discovery.onvif.parser

import com.pilgrimscan.feat.discovery.onvif.model.OnvifDevice
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.URI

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
        if (!isVideoTransmitter(types, scopes)) return null

        val uri = runCatching { URI(serviceUrl) }.getOrNull() ?: return null
        val host = uri.host ?: return null
        val port = if (uri.port != -1) uri.port else 80

        val hardware = scopes.firstOrNull { it.contains("/hardware/") }?.substringAfter("/hardware/")
        val name = scopes.firstOrNull { it.contains("/name/") }?.substringAfter("/name/")?.replace('_', ' ')

        return OnvifDevice(
            endpointReference = endpoint,
            serviceUrl = serviceUrl,
            ipAddress = host,
            port = port,
            types = types,
            scopes = scopes,
            hardware = hardware,
            name = name,
        )
    }

    private fun isVideoTransmitter(
        types: List<String>,
        scopes: List<String>,
    ): Boolean {
        val hasVideoType = types.any { it.contains("NetworkVideoTransmitter", ignoreCase = true) }
        val hasOnvifScope =
            scopes.any {
                it.contains("onvif://", ignoreCase = true) ||
                    it.contains("video_encoder", ignoreCase = true) ||
                    it.contains("/hardware/", ignoreCase = true)
            }
        return hasVideoType || hasOnvifScope
    }
}
