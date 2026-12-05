package com.pilgrimscan.feat.auth.model

data class CameraCredentials(
    val username: String = DEFAULT_USERNAME,
    val password: String = DEFAULT_PASSWORD,
) {
    companion object {
        const val DEFAULT_USERNAME = "admin"
        const val DEFAULT_PASSWORD = ""
    }
}
