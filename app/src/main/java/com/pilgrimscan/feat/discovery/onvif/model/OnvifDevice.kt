package com.pilgrimscan.feat.discovery.onvif.model

data class OnvifDevice(
    val endpointReference: String,
    val serviceUrl: String,
    val ipAddress: String,
    val port: Int,
    val types: List<String>,
    val scopes: List<String>,
    val hardware: String? = null,
    val name: String? = null,
    val macAddress: String? = null,
    val serialNumber: String? = null,
)
