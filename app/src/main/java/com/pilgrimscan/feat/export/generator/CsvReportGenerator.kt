package com.pilgrimscan.feat.export.generator

import com.pilgrimscan.feat.export.model.CommissioningReport
import com.pilgrimscan.feat.export.provider.ReportStringProvider
import java.io.OutputStream
import java.nio.charset.StandardCharsets

class CsvReportGenerator(
    private val defaultStringProvider: ReportStringProvider? = null,
) {
    companion object {
        private const val BOM = "\uFEFF"
        private const val CSV_HEADER =
            "Index,Name,Vendor,Model,IP Address,HTTP Port,MAC Address,Serial Number,Security Status,RTSP URL"
    }

    fun generate(
        report: CommissioningReport,
        stringProvider: ReportStringProvider =
            defaultStringProvider ?: error("ReportStringProvider required"),
    ): String {
        val sb = StringBuilder()
        sb.append(BOM).append(CSV_HEADER).append("\n")

        report.devices.forEach { dev ->
            val status = stringProvider.formatAuthStatus(dev.authStatus)
            val line =
                listOf(
                    dev.index.toString(),
                    escape(dev.customName),
                    escape(dev.vendor),
                    escape(dev.model),
                    escape(dev.ipAddress),
                    dev.port.toString(),
                    escape(dev.macAddress),
                    escape(dev.serialNumber),
                    escape(status),
                    escape(dev.rtspUrl),
                ).joinToString(",")
            sb.append(line).append("\n")
        }
        return sb.toString()
    }

    fun generate(
        report: CommissioningReport,
        outputStream: OutputStream,
        stringProvider: ReportStringProvider =
            defaultStringProvider ?: error("ReportStringProvider required"),
    ) {
        val content = generate(report, stringProvider)
        outputStream.write(content.toByteArray(StandardCharsets.UTF_8))
        outputStream.flush()
    }

    private fun escape(raw: String): String =
        if (raw.contains(",") || raw.contains("\"") || raw.contains("\n")) {
            "\"" + raw.replace("\"", "\"\"") + "\""
        } else {
            raw
        }
}
