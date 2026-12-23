package com.pilgrimscan.ui.components

import androidx.compose.ui.graphics.Color
import com.pilgrimscan.R
import com.pilgrimscan.feat.cloud.batch.BatchCameraStep
import com.pilgrimscan.ui.theme.CyberCyan
import com.pilgrimscan.ui.theme.PilgrimDotLive
import com.pilgrimscan.ui.theme.PilgrimStatusAlert
import com.pilgrimscan.ui.theme.PilgrimStatusWarning
import com.pilgrimscan.ui.theme.PilgrimTextSec

data class BatchStepPresentation(
    val labelRes: Int,
    val color: Color,
)

fun BatchCameraStep.toPresentation(): BatchStepPresentation =
    when (this) {
        BatchCameraStep.QUEUED -> BatchStepPresentation(R.string.batch_step_queued, PilgrimTextSec)
        BatchCameraStep.AUTH_CHECK -> BatchStepPresentation(R.string.batch_step_auth, CyberCyan)
        BatchCameraStep.SYNCING_CLOUD -> BatchStepPresentation(R.string.batch_step_sync, CyberCyan)
        BatchCameraStep.APPLYING_HARD_PROFILE -> BatchStepPresentation(R.string.batch_step_codec, CyberCyan)
        BatchCameraStep.PUSHING_RTMP -> BatchStepPresentation(R.string.batch_step_push, CyberCyan)
        BatchCameraStep.READBACK_VERIFY -> BatchStepPresentation(R.string.batch_step_readback, CyberCyan)
        BatchCameraStep.CLOUD_HEARTBEAT -> BatchStepPresentation(R.string.batch_step_heartbeat, PilgrimStatusWarning)
        BatchCameraStep.ONLINE_IN_CLOUD -> BatchStepPresentation(R.string.batch_step_online, PilgrimDotLive)
        BatchCameraStep.FAILED_AUTH -> BatchStepPresentation(R.string.batch_err_auth, PilgrimStatusAlert)
        BatchCameraStep.FAILED_NETWORK -> BatchStepPresentation(R.string.batch_err_network, PilgrimStatusAlert)
        BatchCameraStep.FAILED_CODEC_PROFILE -> BatchStepPresentation(R.string.batch_err_codec, PilgrimStatusAlert)
        BatchCameraStep.FAILED_UNSUPPORTED_VENDOR -> BatchStepPresentation(R.string.batch_err_vendor, PilgrimStatusWarning)
        BatchCameraStep.FAILED_CLOUD_SYNC -> BatchStepPresentation(R.string.batch_err_cloud, PilgrimStatusAlert)
        BatchCameraStep.FAILED_STREAM_TIMEOUT -> BatchStepPresentation(R.string.batch_err_timeout, PilgrimStatusWarning)
    }
