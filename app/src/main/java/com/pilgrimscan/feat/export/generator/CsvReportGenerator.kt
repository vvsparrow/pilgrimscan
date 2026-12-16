package com.pilgrimscan.feat.export.generator

import com.pilgrimscan.feat.export.model.CommissioningReport
import com.pilgrimscan.feat.export.provider.ReportStringProvider

class CsvReportGenerator {
    fun generate(
        report: CommissioningReport,
        stringProvider: ReportStringProvider
    ): String {
        val sb = StringBuilder()
        sb.append("# ${stringProvider.reportTitle}\n")
        sb.append("# ${stringProvider.metaSite}: ${escape(report.siteName)}\n")
        sb.append("# ${stringProvider.metaDate}: ${report.generatedAt}\n")
        sb.append("# ${stringProvider.metaSubnet}: ${report.subnetCidr}\n")
        sb.append("# ${stringProvider.metaTotalDevices}: ${report.totalDevices}\n\n")

        sb.append("Index,Vendor,Model,IP Address,HTTP Port,MAC Address,Serial Number,Security Status,RTSP URL\n")

        report.devices.forEach { d ->
            val statusStr = stringProvider.formatAuthStatus(d.authStatus)
            sb.append("${d.index},")
            sb.append("${escape(d.vendor)},")
            sb.append("${escape(d.model)},")
            sb.append("${escape(d.ipAddress)},")
            sb.append("${d.port},")
            sb.append("${escape(d.macAddress)},")
            sb.append("${escape(d.serialNumber)},")
            sb.append("${escape(statusStr)},")
            sb.append("${escape(d.rtspUrl)}\n")
        }
        return sb.toString()
    }

    private fun escape(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }
}
