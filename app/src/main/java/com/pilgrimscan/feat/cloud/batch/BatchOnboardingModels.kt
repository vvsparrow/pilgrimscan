package com.pilgrimscan.feat.cloud.batch

import com.pilgrimscan.feat.cloud.model.CloudDevice

enum class BatchCameraStep {
    QUEUED,
    AUTH_CHECK,
    SYNCING_CLOUD,
    APPLYING_HARD_PROFILE,
    PUSHING_RTMP,
    READBACK_VERIFY,
    CLOUD_HEARTBEAT,
    ONLINE_IN_CLOUD,
    FAILED_AUTH,
    FAILED_NETWORK,
    FAILED_CODEC_PROFILE,
    FAILED_UNSUPPORTED_VENDOR,
    FAILED_CLOUD_SYNC,
    FAILED_STREAM_TIMEOUT,
    ;

    val isTerminalSuccess: Boolean
        get() = this == ONLINE_IN_CLOUD

    val isFailure: Boolean
        get() = name.startsWith("FAILED_")

    val isActive: Boolean
        get() = !isTerminalSuccess && !isFailure && this != QUEUED
}

data class BatchCameraProgress(
    val macAddress: String,
    val step: BatchCameraStep,
    val cloudDevice: CloudDevice? = null,
    val errorMessage: String? = null,
)

data class BatchSummary(
    val totalCount: Int,
    val onlineCount: Int,
    val failedCount: Int,
    val activeCount: Int,
) {
    companion object {
        fun from(items: Collection<BatchCameraProgress>): BatchSummary =
            BatchSummary(
                totalCount = items.size,
                onlineCount = items.count { it.step.isTerminalSuccess },
                failedCount = items.count { it.step.isFailure },
                activeCount = items.count { it.step.isActive || it.step == BatchCameraStep.QUEUED },
            )
    }
}
