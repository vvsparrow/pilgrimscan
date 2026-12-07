package com.pilgrimscan.feat.provision.preset

import com.pilgrimscan.feat.provision.model.RtmpTarget
import com.pilgrimscan.feat.provision.parser.RtmpUrlParser

enum class PresetType(
    val displayName: String,
) {
    PILGRIM_CLOUD("Pilgrim Cloud"),
    YOUTUBE_LIVE("YouTube Live"),
    TWITCH("Twitch"),
    CUSTOM("Custom RTMP"),
}

data class StreamPreset(
    val type: PresetType,
    val serverUrlTemplate: String,
) {
    fun buildTarget(streamKey: String): RtmpTarget? {
        if (streamKey.isBlank()) return null
        val cleanKey = streamKey.trim()
        val formattedUrl = serverUrlTemplate.replace("{key}", cleanKey)
        return RtmpUrlParser.parse(formattedUrl)
    }

    companion object {
        val ALL_PRESETS =
            listOf(
                StreamPreset(PresetType.PILGRIM_CLOUD, "rtmp://live.pilgrimcloud.ru:1935/live/{key}"),
                StreamPreset(PresetType.YOUTUBE_LIVE, "rtmp://a.rtmp.youtube.com/live2/{key}"),
                StreamPreset(PresetType.TWITCH, "rtmp://live.twitch.tv/app/{key}"),
                StreamPreset(PresetType.CUSTOM, "{key}"),
            )
    }
}
