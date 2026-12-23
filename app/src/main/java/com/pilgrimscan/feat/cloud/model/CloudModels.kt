package com.pilgrimscan.feat.cloud.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BridgeCameraInput(
    val name: String,
    val ip: String,
    val vendor: String? = null,
    val model: String? = null,
    @SerialName("serial_number")
    val serialNumber: String? = null,
    @SerialName("onvif_xaddr")
    val onvifXaddr: String? = null,
)

@Serializable
data class BridgeSyncRequest(
    @SerialName("claim_token")
    val claimToken: String? = null,
    val cameras: List<BridgeCameraInput>,
)

@Serializable
data class CloudDevice(
    val id: String,
    val name: String,
    @SerialName("serial_number")
    val serialNumber: String? = null,
    @SerialName("stream_path")
    val streamPath: String,
    @SerialName("stream_key")
    val streamKey: String? = null,
    @SerialName("is_online")
    val isOnline: Boolean = false,
    @SerialName("stream_url")
    val streamUrl: String,
    @SerialName("rtmp_server_url")
    val rtmpServerUrl: String? = null,
    @SerialName("rtmp_stream_key")
    val rtmpStreamKey: String? = null,
)

@Serializable
data class BridgeSyncResponse(
    @SerialName("synced_count")
    val syncedCount: Int,
    val devices: List<CloudDevice>,
)

@Serializable
data class CloudLoginResponse(
    @SerialName("access_token")
    val accessToken: String? = null,
    @SerialName("token_type")
    val tokenType: String = "bearer",
    @SerialName("mfa_required")
    val mfaRequired: Boolean = false,
    @SerialName("mfa_ticket")
    val mfaTicket: String? = null,
    val channel: String? = null,
    @SerialName("available_channels")
    val availableChannels: List<String>? = emptyList(),
)

@Serializable
data class MfaVerifyRequest(
    @SerialName("mfa_ticket")
    val mfaTicket: String,
    val code: String,
)

@Serializable
data class MfaPollRequest(
    @SerialName("mfa_ticket")
    val mfaTicket: String,
)

@Serializable
data class MfaPollResponse(
    val status: String,
    val channel: String,
    @SerialName("access_token")
    val accessToken: String? = null,
)
