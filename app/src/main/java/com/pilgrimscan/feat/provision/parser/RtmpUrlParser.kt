package com.pilgrimscan.feat.provision.parser

import com.pilgrimscan.feat.provision.model.RtmpTarget

object RtmpUrlParser {
    private val RTMP_REGEX = "^(rtmps?)://([^:/\\s]+)(?::(\\d+))?/([^/\\s]+)/([^\\s]+)$".toRegex()

    fun parse(url: String): RtmpTarget? {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        val match = RTMP_REGEX.find(trimmed) ?: return null

        val scheme = match.groups[1]?.value?.lowercase() ?: return null
        val host = match.groups[2]?.value ?: return null
        val portString = match.groups[3]?.value
        val app = match.groups[4]?.value ?: return null
        val streamKey = match.groups[5]?.value ?: return null

        val port =
            if (portString != null) {
                portString.toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
            } else if (scheme == "rtmps") {
                443
            } else {
                1935
            }

        if (host.isBlank() || app.isBlank() || streamKey.isBlank()) {
            return null
        }

        return RtmpTarget(
            rawUrl = trimmed,
            scheme = scheme,
            host = host,
            port = port,
            app = app,
            streamKey = streamKey,
        )
    }

    fun isValid(url: String): Boolean = parse(url) != null
}
