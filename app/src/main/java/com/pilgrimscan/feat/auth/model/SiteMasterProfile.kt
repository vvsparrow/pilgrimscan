package com.pilgrimscan.feat.auth.model

data class SiteMasterProfile(
    val username: String = CameraCredentials.DEFAULT_USERNAME,
    val password: String = "",
    val isEnabled: Boolean = false,
)
