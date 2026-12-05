package com.pilgrimscan.feat.discovery.sadp.model

data class SadpDevice(
    val macAddress: String,
    val ipAddress: String,
    val subnetMask: String,
    val gateway: String,
    val httpPort: Int,
    val commandPort: Int,
    val deviceModel: String,
    val serialNumber: String,
    val softwareVersion: String,
    val isActivated: Boolean,
)
