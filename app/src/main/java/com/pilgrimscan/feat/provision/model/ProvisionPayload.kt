package com.pilgrimscan.feat.provision.model

data class ProvisionPayload(
    val httpMethod: String,
    val endpointPath: String,
    val body: String? = null,
    val contentType: String? = null,
)
