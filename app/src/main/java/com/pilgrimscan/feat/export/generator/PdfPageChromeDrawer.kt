package com.pilgrimscan.feat.export.generator

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.pilgrimscan.feat.export.model.CommissioningReport
import com.pilgrimscan.feat.export.provider.ReportStringProvider

class PdfPageChromeDrawer(
    private val textPaint: Paint,
    private val boldPaint: Paint,
    private val linePaint: Paint,
    private val tableDrawer: PdfTableDrawer,
) {
    fun drawPageOneHeader(
        canvas: Canvas,
        report: CommissioningReport,
        strings: ReportStringProvider,
    ): Float {
        boldPaint.color = PdfTableDrawer.COLOR_SLATE_DARK
        boldPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        val fullTitle = resolveTitle(report, strings)
        drawAutoFitTitle(canvas, fullTitle, 24f, 36f, 547f, boldPaint)

        textPaint.color = PdfTableDrawer.COLOR_SLATE_MUTED
        textPaint.textSize = 8.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(strings.reportSubtitle, 24f, 50f, textPaint)

        linePaint.strokeWidth = 1f
        linePaint.color = PdfTableDrawer.COLOR_BORDER_LINE
        canvas.drawLine(24f, 60f, 571f, 60f, linePaint)

        boldPaint.textSize = 8.5f
        drawMeta(canvas, strings.metaSite, report.siteName, 24f, 78f)
        drawMeta(canvas, strings.metaSubnet, report.subnetCidr, 320f, 78f)
        drawMeta(canvas, strings.metaDate, report.generatedAt, 24f, 94f)
        drawMeta(canvas, strings.metaTotalDevices, report.totalDevices.toString(), 320f, 94f)

        tableDrawer.drawTableHeader(canvas, 120f, strings)
        return 134f
    }

    fun drawSubsequentHeader(
        canvas: Canvas,
        report: CommissioningReport,
        strings: ReportStringProvider,
    ): Float {
        boldPaint.color = PdfTableDrawer.COLOR_SLATE_DARK
        boldPaint.textSize = 9.5f
        boldPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        val title = resolveTitle(report, strings)
        drawAutoFitTitle(canvas, title, 24f, 26f, 547f, boldPaint)

        linePaint.strokeWidth = 0.8f
        linePaint.color = PdfTableDrawer.COLOR_BORDER_LINE
        canvas.drawLine(24f, 34f, 571f, 34f, linePaint)

        tableDrawer.drawTableHeader(canvas, 50f, strings)
        return 64f
    }

    fun drawSignaturesBlock(
        canvas: Canvas,
        strings: ReportStringProvider,
        tableEndY: Float,
    ) {
        val sigY = tableEndY.coerceAtLeast(705f).coerceAtMost(725f)
        linePaint.strokeWidth = 0.8f
        linePaint.color = PdfTableDrawer.COLOR_BORDER_LINE
        canvas.drawLine(24f, sigY, 571f, sigY, linePaint)

        boldPaint.textSize = 8.5f
        boldPaint.color = PdfTableDrawer.COLOR_SLATE_DARK
        boldPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        canvas.drawText(strings.sigEngineer, 24f, sigY + 18f, boldPaint)
        canvas.drawText(strings.sigClient, 320f, sigY + 18f, boldPaint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textSize = 8f
        textPaint.color = PdfTableDrawer.COLOR_SLATE_MUTED
        canvas.drawText(strings.sigDate, 24f, sigY + 36f, textPaint)
        canvas.drawText(strings.sigDate, 320f, sigY + 36f, textPaint)
    }

    fun drawFooter(
        canvas: Canvas,
        current: Int,
        total: Int,
        strings: ReportStringProvider,
    ) {
        textPaint.textSize = 7.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.color = PdfTableDrawer.COLOR_SLATE_MUTED

        val pageText = strings.formatPageNumber(current, total)
        canvas.drawText(pageText, 571f - textPaint.measureText(pageText), 810f, textPaint)
    }

    private fun resolveTitle(
        report: CommissioningReport,
        strings: ReportStringProvider,
    ): String =
        if (report.siteName.isNotBlank() && report.siteName != strings.defaultSiteName) {
            "${strings.reportTitle} \u2014 ${report.siteName}"
        } else {
            strings.reportTitle
        }

    private fun drawAutoFitTitle(
        canvas: Canvas,
        title: String,
        x: Float,
        y: Float,
        maxW: Float,
        paint: Paint,
    ) {
        var size = 13f
        paint.textSize = size
        while (paint.measureText(title) > maxW && size > 9.5f) {
            size -= 0.5f
            paint.textSize = size
        }
        val count = paint.breakText(title, true, maxW, null)
        val textToDraw =
            if (count < title.length) {
                title.substring(0, (count - 1).coerceAtLeast(0)) + "\u2026"
            } else {
                title
            }
        canvas.drawText(textToDraw, x, y, paint)
    }

    private fun drawMeta(
        canvas: Canvas,
        label: String,
        value: String,
        x: Float,
        y: Float,
    ) {
        val labelStr = "$label: "
        textPaint.color = PdfTableDrawer.COLOR_SLATE_MUTED
        textPaint.textSize = 8.5f
        canvas.drawText(labelStr, x, y, textPaint)
        boldPaint.color = PdfTableDrawer.COLOR_SLATE_DARK
        boldPaint.textSize = 8.5f
        canvas.drawText(value, x + textPaint.measureText(labelStr), y, boldPaint)
    }
}
