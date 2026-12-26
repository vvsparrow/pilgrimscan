package com.pilgrimscan.ui.components

import androidx.compose.runtime.Composable
import com.pilgrimscan.feat.discovery.model.DiscoveredDevice
import com.pilgrimscan.feat.export.builder.CommissioningReportBuilder
import com.pilgrimscan.feat.export.provider.ReportStringProvider
import com.pilgrimscan.feat.export.share.ReportShareManager

@Composable
fun ScannerExportHost(
    visible: Boolean,
    devices: List<DiscoveredDevice>,
    subnetCidr: String?,
    customNames: Map<String, String> = emptyMap(),
    reportBuilder: CommissioningReportBuilder,
    stringProvider: ReportStringProvider,
    shareManager: ReportShareManager,
    onDismiss: () -> Unit,
) {
    if (!visible) return

    ExportReportDialog(
        totalDevices = devices.size,
        onExportPdf = { inputSiteName ->
            onDismiss()
            val report =
                reportBuilder.build(
                    devices = devices,
                    subnetCidr = subnetCidr,
                    siteName = inputSiteName,
                    defaultSiteName = stringProvider.defaultSiteName,
                    customNames = customNames,
                )
            shareManager.sharePdf(report)
        },
        onExportCsv = { inputSiteName ->
            onDismiss()
            val report =
                reportBuilder.build(
                    devices = devices,
                    subnetCidr = subnetCidr,
                    siteName = inputSiteName,
                    defaultSiteName = stringProvider.defaultSiteName,
                    customNames = customNames,
                )
            shareManager.shareCsv(report)
        },
        onDismiss = onDismiss,
    )
}
