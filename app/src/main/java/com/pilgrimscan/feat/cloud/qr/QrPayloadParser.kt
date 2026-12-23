package com.pilgrimscan.feat.cloud.qr

import com.pilgrimscan.feat.provision.model.RtmpTarget
import com.pilgrimscan.feat.provision.parser.RtmpUrlParser
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

sealed interface QrParsedPayload {
    data class RtmpUrl(val target: RtmpTarget) : QrParsedPayload
    data class ClaimToken(val token: String) : QrParsedPayload
    data object Invalid : QrParsedPayload
}

object QrPayloadParser {
    private val CLAIM_TOKEN_REGEX = "^[A-Za-z0-9_\\-]{12,128}$".toRegex()
    private val BARE_TOKEN_REGEX = "^[A-Za-z0-9_\\-]{20,128}$".toRegex()
    private val CLAIM_KEYS = setOf("claim", "claim_token", "token")

    fun parse(raw: String): QrParsedPayload {
        val text = raw.trim()
        if (text.isEmpty()) return QrParsedPayload.Invalid

        RtmpUrlParser.parse(text)?.let { return QrParsedPayload.RtmpUrl(it) }

        if (text.startsWith("{")) {
            parseJsonPayload(text)?.let { return it }
        }

        if (text.contains("://")) {
            extractClaimFromUri(text)?.let { return QrParsedPayload.ClaimToken(it) }
            return QrParsedPayload.Invalid
        }

        if (BARE_TOKEN_REGEX.matches(text)) {
            return QrParsedPayload.ClaimToken(text)
        }

        return QrParsedPayload.Invalid
    }

    private fun parseJsonPayload(raw: String): QrParsedPayload? =
        runCatching {
            val obj = Json.parseToJsonElement(raw).jsonObject
            val streamUrl = obj["stream_url"]?.jsonPrimitive?.content?.trim()
            if (!streamUrl.isNullOrEmpty()) {
                RtmpUrlParser.parse(streamUrl)?.let { return@runCatching QrParsedPayload.RtmpUrl(it) }
            }
            val claim = obj["claim_token"]?.jsonPrimitive?.content?.trim()
            if (!claim.isNullOrEmpty() && CLAIM_TOKEN_REGEX.matches(claim)) {
                return@runCatching QrParsedPayload.ClaimToken(claim)
            }
            null
        }.getOrNull()

    private fun extractClaimFromUri(rawUri: String): String? =
        runCatching {
            val uri = URI(rawUri)
            val query = uri.rawQuery ?: return@runCatching null
            val utf8 = StandardCharsets.UTF_8.name()
            for (pair in query.split("&")) {
                val idx = pair.indexOf('=')
                if (idx <= 0) continue
                val key = URLDecoder.decode(pair.substring(0, idx), utf8).lowercase()
                if (key in CLAIM_KEYS) {
                    val value = URLDecoder.decode(pair.substring(idx + 1), utf8).trim()
                    if (CLAIM_TOKEN_REGEX.matches(value)) return@runCatching value
                }
            }
            null
        }.getOrNull()
}
