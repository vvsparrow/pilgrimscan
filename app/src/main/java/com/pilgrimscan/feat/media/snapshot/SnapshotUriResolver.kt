package com.pilgrimscan.feat.media.snapshot

import com.pilgrimscan.feat.discovery.model.CameraVendor
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice

class SnapshotUriResolver {
    fun resolvePrimarySnapshotUrl(device: DiscoveredDevice): String? {
        if (device.vendor == CameraVendor.TP_LINK) {
            return null
        }
        return resolveCandidateUris(device).firstOrNull()
    }

    fun resolveCandidateUris(device: DiscoveredDevice): List<String> {
        val base = "http://${device.ipAddress}:${device.httpPort}"
        val candidates = mutableListOf<String>()

        when (device.vendor) {
            CameraVendor.HIKVISION -> {
                candidates.add("$base/ISAPI/Streaming/channels/101/picture")
                candidates.add("$base/ISAPI/Streaming/channels/1/picture")
                candidates.add("$base/onvif/snapshot")
            }

            CameraVendor.DAHUA -> {
                candidates.add("$base/cgi-bin/snapshot.cgi?channel=1")
                candidates.add("$base/cgi-bin/snapshot.cgi")
                candidates.add("$base/onvif/snapshot")
            }

            CameraVendor.UNIVIEW -> {
                candidates.add("$base/LAPI/V1.0/Channels/0/Media/Video/Streams/0/Snapshot")
                candidates.add("$base/LAPI/V1.0/Channels/0/Media/Snapshot")
                candidates.add("$base/LAPI/V1.0/Channels/1/Media/Snapshot")
                candidates.add("$base/onvif/snapshot")
            }

            CameraVendor.TP_LINK -> {
                candidates.add("$base/onvif/snapshot")
                device.onvifServiceUrl?.let { serviceUrl ->
                    val snapshotUrl = serviceUrl.replace("device_service", "snapshot")
                    candidates.add(snapshotUrl)
                }
            }

            CameraVendor.ONVIF_GENERIC -> {
                device.onvifServiceUrl?.let { serviceUrl ->
                    val snapshotUrl = serviceUrl.replace("device_service", "snapshot")
                    candidates.add(snapshotUrl)
                }
                candidates.add("$base/onvif/snapshot")
                candidates.add("$base/ISAPI/Streaming/channels/101/picture")
                candidates.add("$base/cgi-bin/snapshot.cgi?channel=1")
            }

            CameraVendor.OEM_FALLBACK, CameraVendor.UNKNOWN -> {
                candidates.add("$base/ISAPI/Streaming/channels/101/picture")
                candidates.add("$base/cgi-bin/snapshot.cgi?channel=1")
                candidates.add("$base/onvif/snapshot")
                candidates.add("$base/snapshot.jpg")
                candidates.add("$base/webcapture.jpg?command=snap&channel=1")
            }
        }

        return candidates.distinct()
    }
}
