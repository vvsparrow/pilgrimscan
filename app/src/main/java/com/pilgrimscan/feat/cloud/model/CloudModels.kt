package com.pilgrimscan.feat.cloud.model

import kotlinx.serialization.Serializable

@Serializable
data class ClientSlot(
    val slotId: String,
    val clientName: String,
    val isOccupied: Boolean = false,
)

@Serializable
data class CameraBindRequest(
    val slotId: String,
    val macAddress: String,
    val vendor: String,
    val model: String,
)

@Serializable
data class CameraBindResponse(
    val status: String,
    val rtmpStreamUrl: String,
    val referralFeePercent: Double = 30.0,
)
