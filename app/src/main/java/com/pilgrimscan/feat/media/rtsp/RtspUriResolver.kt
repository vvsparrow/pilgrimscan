package com.pilgrimscan.feat.media.rtsp

import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import java.net.URLEncoder

class RtspUriResolver {
    fun resolveSubStreamUri(
        device: DiscoveredDevice,
        credentials: CameraCredentials,
    ): String {
        val authPart =
            if (credentials.username.isNotBlank() && credentials.password.isNotBlank()) {
                val user = URLEncoder.encode(credentials.username, "UTF-8")
                val pass = URLEncoder.encode(credentials.password, "UTF-8")
                "$user:$pass@"
            } else if (credentials.username.isNotBlank()) {
                val user = URLEncoder.encode(credentials.username, "UTF-8")
                "$user@"
            } else {
                ""
            }

        val base = "rtsp://$authPart${device.ipAddress}:${device.rtspPort}"

        return when (device.vendor) {
            CameraVendor.HIKVISION -> {
                "$base/Streaming/Channels/102"
            }

            CameraVendor.DAHUA -> {
                "$base/cam/realmonitor?channel=1&subtype=1"
            }

            CameraVendor.UNIVIEW -> {
                "$base/unicast/c1/s1/live"
            }

            CameraVendor.ONVIF_GENERIC, CameraVendor.OEM_FALLBACK, CameraVendor.UNKNOWN -> {
                "$base/h264Preview_01_sub"
            }
        }
    }

    fun resolveMainStreamUri(
        device: DiscoveredDevice,
        credentials: CameraCredentials,
    ): String {
        val authPart =
            if (credentials.username.isNotBlank() && credentials.password.isNotBlank()) {
                val user = URLEncoder.encode(credentials.username, "UTF-8")
                val pass = URLEncoder.encode(credentials.password, "UTF-8")
                "$user:$pass@"
            } else {
                ""
            }

        val base = "rtsp://$authPart${device.ipAddress}:${device.rtspPort}"

        return when (device.vendor) {
            CameraVendor.HIKVISION -> {
                "$base/Streaming/Channels/101"
            }

            CameraVendor.DAHUA -> {
                "$base/cam/realmonitor?channel=1&subtype=0"
            }

            CameraVendor.UNIVIEW -> {
                "$base/unicast/c1/s0/live"
            }

            CameraVendor.ONVIF_GENERIC, CameraVendor.OEM_FALLBACK, CameraVendor.UNKNOWN -> {
                "$base/h264Preview_01_main"
            }
        }
    }
}
