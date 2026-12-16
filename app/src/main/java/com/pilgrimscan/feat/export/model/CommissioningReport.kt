package com.pilgrimscan.feat.export.model

data class CommissioningReport(
    val siteName: String,
    val generatedAt: String,
    val subnetCidr: String,
    val totalDevices: Int,
    val devices: List<CommissionedDeviceItem>
)
