package com.pilgrimscan.feat.provision.codec

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object VendorCodecMutator {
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

    private fun replaceTag(xml: String, tag: String, newValue: String): String {
        val regex = Regex("(<$tag>)([^<]*)(</$tag>)")
        return regex.replace(xml) { match ->
            "${match.groupValues[1]}$newValue${match.groupValues[3]}"
        }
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
