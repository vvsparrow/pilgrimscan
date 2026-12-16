package com.pilgrimscan.feat.export.generator

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.pilgrimscan.feat.export.model.CommissionedDeviceItem
import com.pilgrimscan.feat.export.model.CommissioningReport
import com.pilgrimscan.feat.export.provider.ReportStringProvider
import java.io.OutputStream

class PdfReportGenerator {
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tableDrawer = PdfTableDrawer(textPaint, linePaint, fillPaint)

    fun generate(
        report: CommissioningReport,
        outputStream: OutputStream,
        stringProvider: ReportStringProvider
    ) {
        val document = PdfDocument()
        val pages = paginateDevices(report.devices)
        val totalPages = pages.size

        pages.forEachIndexed { pageIdx, pageDevices ->
            val pageNum = pageIdx + 1
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            if (pageNum == 1) {
                drawPageOneLayout(canvas, report, stringProvider, pageDevices)
            } else {
                drawSubsequentPageLayout(canvas, report, stringProvider, pageDevices)
            }

            if (pageNum == totalPages) {
                drawSignaturesBlock(canvas, stringProvider)
            }

            drawFooter(canvas, pageNum, totalPages, stringProvider)
            document.finishPage(page)
        }

        document.writeTo(outputStream)
        document.close()
    }

    private fun paginateDevices(devices: List<CommissionedDeviceItem>): List<List<CommissionedDeviceItem>> {
        if (devices.isEmpty()) return listOf(emptyList())
        if (devices.size <= 24) return listOf(devices)
        val result = mutableListOf<List<CommissionedDeviceItem>>()
        result.add(devices.subList(0, 24))
        var cursor = 24
        while (cursor < devices.size) {
            val end = (cursor + 32).coerceAtMost(devices.size)
            result.add(devices.subList(cursor, end))
            cursor = end
        }
        return result
    }

    private fun computeDocumentTitle(report: CommissioningReport, strings: ReportStringProvider): String {
        return if (report.siteName.isNotBlank() && report.siteName != strings.defaultSiteName) {
            "${strings.reportTitle} — ${report.siteName}"
        } else {
            strings.reportTitle
        }
    }

    private fun drawPageOneLayout(
        canvas: Canvas,
        report: CommissioningReport,
        strings: ReportStringProvider,
        devices: List<CommissionedDeviceItem>
    ) {
        boldPaint.color = Color.parseColor("#0F172A")
        boldPaint.textSize = 13f
        boldPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        val fullTitle = computeDocumentTitle(report, strings)
        canvas.drawText(fullTitle, 24f, 38f, boldPaint)

        textPaint.color = Color.parseColor("#475569")
        textPaint.textSize = 8.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(strings.reportSubtitle, 24f, 52f, textPaint)

        linePaint.strokeWidth = 1f
        linePaint.color = Color.parseColor("#CBD5E1")
        canvas.drawLine(24f, 62f, 571f, 62f, linePaint)

        boldPaint.textSize = 8.5f
        val siteLabel = "${strings.metaSite}: "
        canvas.drawText(siteLabel, 24f, 80f, textPaint)
        canvas.drawText(report.siteName, 24f + textPaint.measureText(siteLabel), 80f, boldPaint)

        val subnetLabel = "${strings.metaSubnet}: "
        canvas.drawText(subnetLabel, 320f, 80f, textPaint)
        canvas.drawText(report.subnetCidr, 320f + textPaint.measureText(subnetLabel), 80f, boldPaint)

        val dateLabel = "${strings.metaDate}: "
        canvas.drawText(dateLabel, 24f, 96f, textPaint)
        canvas.drawText(report.generatedAt, 24f + textPaint.measureText(dateLabel), 96f, boldPaint)

        val totalLabel = "${strings.metaTotalDevices}: "
        canvas.drawText(totalLabel, 320f, 96f, textPaint)
        canvas.drawText(report.totalDevices.toString(), 320f + textPaint.measureText(totalLabel), 96f, boldPaint)

        tableDrawer.drawTableHeader(canvas, 124f, strings)
        tableDrawer.drawTableRows(canvas, 142f, devices, strings)
    }

    private fun drawSubsequentPageLayout(
        canvas: Canvas,
        report: CommissioningReport,
        strings: ReportStringProvider,
        devices: List<CommissionedDeviceItem>
    ) {
        boldPaint.color = Color.parseColor("#0F172A")
        boldPaint.textSize = 9.5f
        boldPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        val compactTitle = computeDocumentTitle(report, strings)
        canvas.drawText(compactTitle, 24f, 26f, boldPaint)

        linePaint.strokeWidth = 0.8f
        linePaint.color = Color.parseColor("#CBD5E1")
        canvas.drawLine(24f, 34f, 571f, 34f, linePaint)

        tableDrawer.drawTableHeader(canvas, 52f, strings)
        tableDrawer.drawTableRows(canvas, 70f, devices, strings)
    }

    private fun drawSignaturesBlock(canvas: Canvas, strings: ReportStringProvider) {
        linePaint.strokeWidth = 0.8f
        linePaint.color = Color.parseColor("#CBD5E1")
        canvas.drawLine(24f, 730f, 571f, 730f, linePaint)

        boldPaint.textSize = 8.5f
        boldPaint.color = Color.parseColor("#0F172A")
        boldPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        canvas.drawText(strings.sigEngineer, 24f, 750f, boldPaint)
        canvas.drawText(strings.sigClient, 320f, 750f, boldPaint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textSize = 8f
        textPaint.color = Color.parseColor("#64748B")
        canvas.drawText(strings.sigDate, 24f, 770f, textPaint)
        canvas.drawText(strings.sigDate, 320f, 770f, textPaint)
    }

    private fun drawFooter(
        canvas: Canvas,
        currentPage: Int,
        totalPages: Int,
        strings: ReportStringProvider
    ) {
        textPaint.textSize = 7.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.color = Color.parseColor("#94A3B8")

        canvas.drawText(strings.footerNote, 24f, 810f, textPaint)

        val pageText = strings.formatPageNumber(currentPage, totalPages)
        val textWidth = textPaint.measureText(pageText)
        canvas.drawText(pageText, 571f - textWidth, 810f, textPaint)
    }
}
