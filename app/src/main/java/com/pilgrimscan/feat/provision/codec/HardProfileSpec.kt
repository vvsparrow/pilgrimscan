package com.pilgrimscan.feat.provision.codec

data class HardProfileSpec(
    val maxWidth: Int = 1920,
    val maxHeight: Int = 1080,
    val fps: Int = 15,
    val govLength: Int = 30,
    val bitrateKbps: Int = 1500,
    val h264Profile: String = "Main",
)

data class VideoEncoderConfig(
    val token: String,
    val name: String,
    val useCount: Int,
    val encoding: String,
    val width: Int,
    val height: Int,
    val quality: Float,
    val sessionTimeout: String,
)

sealed interface HardProfileResult {
    data class Applied(
        val channel: String,
    ) : HardProfileResult

    data class Skipped(
        val reason: String,
    ) : HardProfileResult

    data class Failed(
        val errorMessage: String,
    ) : HardProfileResult
}
