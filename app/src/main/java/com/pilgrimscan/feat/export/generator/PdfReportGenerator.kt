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
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tableDrawer = PdfTableDrawer(textPaint, linePaint)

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
                drawSubsequentPageLayout(canvas, stringProvider, pageDevices)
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

    private fun drawPageOneLayout(
        canvas: Canvas,
        report: CommissioningReport,
        strings: ReportStringProvider,
        devices: List<CommissionedDeviceItem>
    ) {
        fillPaint.color = Color.parseColor("#12161F")
        canvas.drawRect(0f, 0f, 595f, 75f, fillPaint)
        fillPaint.color = Color.parseColor("#00E676")
        canvas.drawRect(0f, 73f, 595f, 75f, fillPaint)

        textPaint.color = Color.WHITE
        textPaint.textSize = 12f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(strings.reportTitle, 24f, 38f, textPaint)

        textPaint.color = Color.parseColor("#00E5FF")
        textPaint.textSize = 8.5f
        textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        canvas.drawText(strings.reportSubtitle, 24f, 55f, textPaint)

        textPaint.color = Color.parseColor("#1E2638")
        textPaint.textSize = 8.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("${strings.metaSite}: ${report.siteName}", 24f, 96f, textPaint)
        canvas.drawText("${strings.metaSubnet}: ${report.subnetCidr}", 320f, 96f, textPaint)
        canvas.drawText("${strings.metaDate}: ${report.generatedAt}", 24f, 112f, textPaint)
        canvas.drawText("${strings.metaTotalDevices}: ${report.totalDevices}", 320f, 112f, textPaint)

        tableDrawer.drawTableHeader(canvas, 132f, strings)
        tableDrawer.drawTableRows(canvas, 150f, devices, strings)
    }

    private fun drawSubsequentPageLayout(
        canvas: Canvas,
        strings: ReportStringProvider,
        devices: List<CommissionedDeviceItem>
    ) {
        fillPaint.color = Color.parseColor("#12161F")
        canvas.drawRect(0f, 0f, 595f, 36f, fillPaint)
        textPaint.color = Color.WHITE
        textPaint.textSize = 9.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(strings.reportTitle, 24f, 22f, textPaint)

        tableDrawer.drawTableHeader(canvas, 54f, strings)
        tableDrawer.drawTableRows(canvas, 72f, devices, strings)
    }

    private fun drawSignaturesBlock(canvas: Canvas, strings: ReportStringProvider) {
        linePaint.strokeWidth = 1f
        linePaint.color = Color.parseColor("#94A3B8")
        canvas.drawLine(24f, 730f, 571f, 730f, linePaint)

        textPaint.textSize = 8.5f
        textPaint.color = Color.parseColor("#1E2638")
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        canvas.drawText(strings.sigEngineer, 24f, 750f, textPaint)
        canvas.drawText(strings.sigClient, 320f, 750f, textPaint)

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
        textPaint.color = Color.parseColor("#64748B")

        canvas.drawText(strings.footerNote, 24f, 810f, textPaint)

        val pageText = strings.formatPageNumber(currentPage, totalPages)
        val textWidth = textPaint.measureText(pageText)
        canvas.drawText(pageText, 571f - textWidth, 810f, textPaint)
    }
}
