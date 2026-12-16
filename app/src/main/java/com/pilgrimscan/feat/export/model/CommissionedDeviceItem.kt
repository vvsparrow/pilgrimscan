package com.pilgrimscan.feat.export.model

import com.pilgrimscan.feat.auth.model.CameraAuthStatus

data class CommissionedDeviceItem(
    val index: Int,
    val model: String,
    val vendor: String,
    val ipAddress: String,
    val port: Int,
    val macAddress: String,
    val serialNumber: String,
    val rtspUrl: String,
    val authStatus: CameraAuthStatus,
    val customName: String = ""
)
