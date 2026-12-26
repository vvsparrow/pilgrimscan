package com.pilgrimscan.feat.provision.codec

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object VendorCodecMutator {
    private val json = Json { ignoreUnknownKeys = true }

    fun rewriteHikvisionChannelXml(
        rawXml: String,
        spec: HardProfileSpec = HardProfileSpec(),
    ): String? {
        if (!rawXml.contains("<StreamingChannel") && !rawXml.contains("<Video")) return null
        var updated = rawXml
        updated = replaceTag(updated, "videoCodecType", "H.264")
        updated = replaceTag(updated, "H264Profile", spec.h264Profile)
        updated = replaceTag(updated, "maxFrameRate", (spec.fps * 100).toString())
        updated = replaceTag(updated, "GovLength", spec.govLength.toString())
        updated = replaceTag(updated, "IFrameInterval", spec.govLength.toString())
        updated = clampIntTag(updated, "constantBitRate", spec.bitrateKbps)
        updated = clampIntTag(updated, "vbrUpperCap", spec.bitrateKbps)

        val currentW = extractIntTag(updated, "videoResolutionWidth")
        val currentH = extractIntTag(updated, "videoResolutionHeight")
        if (currentW != null && currentH != null && (currentW > spec.maxWidth || currentH > spec.maxHeight)) {
            updated = replaceTag(updated, "videoResolutionWidth", spec.maxWidth.toString())
            updated = replaceTag(updated, "videoResolutionHeight", spec.maxHeight.toString())
        }
        return updated
    }

    fun buildDahuaEncodeSetPath(spec: HardProfileSpec = HardProfileSpec()): String {
        val utf8 = StandardCharsets.UTF_8.name()
        val codec = URLEncoder.encode("H.264", utf8)
        val profile = URLEncoder.encode(spec.h264Profile, utf8)
        return "/cgi-bin/configManager.cgi?action=setConfig" +
            "&Encode[0].MainFormat[0].Video.Compression=$codec" +
            "&Encode[0].MainFormat[0].Video.Profile=$profile" +
            "&Encode[0].MainFormat[0].Video.FPS=${spec.fps}" +
            "&Encode[0].MainFormat[0].Video.GOP=${spec.govLength}" +
            "&Encode[0].MainFormat[0].Video.BitRate=${spec.bitrateKbps}"
    }

    fun rewriteUniviewDetailInfosJson(
        rawJson: String,
        spec: HardProfileSpec = HardProfileSpec(),
    ): String? =
        runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val dataObj = root["Response"]?.jsonObject?.get("Data")?.jsonObject ?: root
            val streams = dataObj["VideoStreamInfos"]?.jsonArray ?: return@runCatching null
            if (streams.isEmpty()) return@runCatching null

            val updatedStreams =
                JsonArray(
                    streams.map { element ->
                        val streamObj = element.jsonObject
                        val encodeObj = streamObj["VideoEncodeInfo"]?.jsonObject ?: return@map element
                        val updatedEncode = mutateUniviewEncode(encodeObj, spec)
                        JsonObject(streamObj.toMutableMap().apply { put("VideoEncodeInfo", updatedEncode) })
                    },
                )
            val updatedData = JsonObject(dataObj.toMutableMap().apply { put("VideoStreamInfos", updatedStreams) })
            json.encodeToString(JsonObject.serializer(), updatedData)
        }.getOrNull()

    fun rewriteUniviewAudioInputJson(rawJson: String): String? =
        runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val dataObj = root["Response"]?.jsonObject?.get("Data")?.jsonObject ?: root
            if (!dataObj.containsKey("IsMute")) return@runCatching null
            val map = dataObj.toMutableMap()
            map["IsMute"] = JsonPrimitive(0)
            map["EncodeFormat"] = JsonPrimitive(1)
            val list = dataObj["AudioInputList"]?.jsonArray
            if (list != null && list.isNotEmpty()) {
                val updatedList =
                    JsonArray(
                        list.mapIndexed { idx, elem ->
                            if (idx == 0) {
                                JsonObject(elem.jsonObject.toMutableMap().apply { put("Enabled", JsonPrimitive(1)) })
                            } else {
                                elem
                            }
                        },
                    )
                map["AudioInputList"] = updatedList
            }
            json.encodeToString(JsonObject.serializer(), JsonObject(map))
        }.getOrNull()

    private fun mutateUniviewEncode(
        encodeObj: JsonObject,
        spec: HardProfileSpec,
    ): JsonObject {
        val map = encodeObj.toMutableMap()
        map["EncodeFormat"] = JsonPrimitive(1)
        map["FrameRate"] = JsonPrimitive(spec.fps)
        map["IFrameInterval"] = JsonPrimitive(spec.govLength)
        val currentBitrate = encodeObj["BitRate"]?.jsonPrimitive?.intOrNull ?: spec.bitrateKbps
        map["BitRate"] = JsonPrimitive(currentBitrate.coerceIn(128, spec.bitrateKbps))

        val resObj = encodeObj["Resolution"]?.jsonObject
        if (resObj != null) {
            val w = resObj["Width"]?.jsonPrimitive?.intOrNull ?: spec.maxWidth
            val h = resObj["Height"]?.jsonPrimitive?.intOrNull ?: spec.maxHeight
            if (w > spec.maxWidth || h > spec.maxHeight) {
                val updatedRes =
                    resObj.toMutableMap().apply {
                        put("Width", JsonPrimitive(spec.maxWidth))
                        put("Height", JsonPrimitive(spec.maxHeight))
                    }
                map["Resolution"] = JsonObject(updatedRes)
            }
        }
        return JsonObject(map)
    }

    private fun replaceTag(xml: String, tag: String, newValue: String): String {
        val regex = Regex("(<$tag>)([^<]*)(</$tag>)")
        return regex.replace(xml) { match -> "${match.groupValues[1]}$newValue${match.groupValues[3]}" }
    }

    private fun clampIntTag(xml: String, tag: String, maxValue: Int): String {
        val regex = Regex("(<$tag>)([^<]*)(</$tag>)")
        return regex.replace(xml) { match ->
            val current = match.groupValues[2].trim().toIntOrNull() ?: maxValue
            val clamped = current.coerceIn(128, maxValue)
            "${match.groupValues[1]}$clamped${match.groupValues[3]}"
        }
    }

    private fun extractIntTag(xml: String, tag: String): Int? =
        Regex("<$tag>([^<]*)</$tag>").find(xml)?.groupValues?.get(1)?.trim()?.toIntOrNull()
}
