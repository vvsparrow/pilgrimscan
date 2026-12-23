package com.pilgrimscan.feat.export.generator

import android.graphics.Color
import android.graphics.Paint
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
    private val chromeDrawer = PdfPageChromeDrawer(textPaint, boldPaint, linePaint, tableDrawer)

    fun generate(
        report: CommissioningReport,
        outputStream: OutputStream,
        stringProvider: ReportStringProvider,
    ) {
        val document = PdfDocument()
        val pages = paginate(report.devices)
        val totalPages = pages.size

        pages.forEachIndexed { idx, pageDevices ->
            val pageNum = idx + 1
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val currentY =
                if (pageNum == 1) {
                    chromeDrawer.drawPageOneHeader(canvas, report, stringProvider)
                } else {
                    chromeDrawer.drawSubsequentHeader(canvas, report, stringProvider)
                }

            var rowY = currentY
            pageDevices.forEach { device ->
                tableDrawer.drawDeviceRow(canvas, rowY, device)
                rowY += PdfTableDrawer.ROW_HEIGHT
            }

            if (pageNum == totalPages) {
                chromeDrawer.drawSignaturesBlock(canvas, stringProvider, rowY)
            }

            if (totalPages > 1) {
                chromeDrawer.drawFooter(canvas, pageNum, totalPages, stringProvider)
            }
            document.finishPage(page)
        }

        document.writeTo(outputStream)
        document.close()
    }

    private fun paginate(devices: List<CommissionedDeviceItem>): List<List<CommissionedDeviceItem>> {
        if (devices.isEmpty()) return listOf(emptyList())
        val pages = mutableListOf<List<CommissionedDeviceItem>>()
        var cursor = 0
        var isFirst = true

        while (cursor < devices.size) {
            val remaining = devices.size - cursor
            val capacity = if (isFirst) 28 else 36
            val isFinalChunk = remaining <= capacity
            val safeCapacity = if (isFinalChunk && remaining > (capacity - 4)) capacity - 4 else capacity

            val end = (cursor + safeCapacity).coerceAtMost(devices.size)
            pages.add(devices.subList(cursor, end))
            cursor = end
            isFirst = false
        }
        return pages
    }
}
