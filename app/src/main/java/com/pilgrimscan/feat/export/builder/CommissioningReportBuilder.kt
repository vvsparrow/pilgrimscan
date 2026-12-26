package com.pilgrimscan.feat.export.builder

import com.pilgrimscan.feat.auth.evaluator.AuthStatusEvaluator
import com.pilgrimscan.feat.auth.model.CameraCredentials
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.export.model.CommissionedDeviceItem
import com.pilgrimscan.feat.export.model.CommissioningReport
import com.pilgrimscan.feat.media.rtsp.RtspUriResolver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CommissioningReportBuilder(
    private val authEvaluator: AuthStatusEvaluator,
    private val rtspUriResolver: RtspUriResolver = RtspUriResolver(),
) {
    fun build(
        devices: List<DiscoveredDevice>,
        subnetCidr: String?,
        siteName: String? = null,
        defaultSiteName: String = "Local Facility",
        customNames: Map<String, String> = emptyMap(),
    ): CommissioningReport {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val trimmed = siteName?.trim()
        val effectiveSiteName =
            when {
                !trimmed.isNullOrEmpty() -> trimmed
                !subnetCidr.isNullOrBlank() -> subnetCidr
                else -> defaultSiteName
            }
        val effectiveSubnet = subnetCidr?.ifBlank { null } ?: "Unknown Subnet"

        val items =
            devices.mapIndexed { idx, device ->
                val status = authEvaluator.evaluate(device)
                val safeRtsp =
                    rtspUriResolver.resolveMainStreamUri(
                        device = device,
                        credentials = CameraCredentials("", ""),
                    )
                val customName =
                    customNames.entries
                        .firstOrNull { it.key.equals(device.macAddress, ignoreCase = true) }
                        ?.value
                        ?.trim()
                        .orEmpty()
                CommissionedDeviceItem(
                    index = idx + 1,
                    model = device.model.ifBlank { "Generic IP Camera" },
                    vendor = device.vendor.displayName,
                    ipAddress = device.ipAddress,
                    port = device.httpPort,
                    macAddress = device.macAddress,
                    serialNumber = device.serialNumber?.ifBlank { null } ?: "N/A",
                    rtspUrl = safeRtsp,
                    authStatus = status,
                    customName = customName,
                )
            }

        return CommissioningReport(
            siteName = effectiveSiteName,
            generatedAt = dateFormat.format(Date()),
            subnetCidr = effectiveSubnet,
            totalDevices = items.size,
            devices = items,
        )
    }
}
