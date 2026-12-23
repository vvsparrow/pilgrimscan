package com.pilgrimscan.feat.provision.model

data class RtmpTarget(
    val rawUrl: String,
    val scheme: String,
    val host: String,
    val port: Int,
    val app: String,
    val streamKey: String,
) {
    val fullUrl: String
        get() {
            val isDefaultPort = (scheme == "rtmp" && port == 1935) || (scheme == "rtmps" && port == 443)
            return if (isDefaultPort) {
                "$scheme://$host/$app/$streamKey"
            } else {
                "$scheme://$host:$port/$app/$streamKey"
            }
        }
}
