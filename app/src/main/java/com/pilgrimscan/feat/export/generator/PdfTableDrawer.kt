package com.pilgrimscan.feat.export.generator

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.pilgrimscan.feat.export.model.CommissionedDeviceItem
import com.pilgrimscan.feat.export.provider.ReportStringProvider

class PdfTableDrawer(
    private val textPaint: Paint,
    private val linePaint: Paint,
    private val fillPaint: Paint
) {
    companion object {
        const val COLOR_SLATE_DARK = 0xFF0F172A.toInt()
        const val COLOR_SLATE_MUTED = 0xFF475569.toInt()
        const val COLOR_BORDER_LINE = 0xFFCBD5E1.toInt()
        const val COLOR_ROW_DIVIDER = 0xFFE2E8F0.toInt()
        const val COLOR_HEADER_BG = 0xFFF1F5F9.toInt()

        const val COL_INDEX_X = 24f
        const val COL_INDEX_W = 18f
        const val COL_NAME_X = 46f
        const val COL_NAME_W = 88f
        const val COL_MODEL_X = 138f
        const val COL_MODEL_W = 110f
        const val COL_SERIAL_X = 252f
        const val COL_SERIAL_W = 95f
        const val COL_ENDPOINT_X = 351f
        const val COL_ENDPOINT_W = 105f
        const val COL_MAC_X = 460f
        const val COL_MAC_W = 111f

        const val ROW_HEIGHT = 18f
    }

    private val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        textSize = 7.0f
        color = COLOR_SLATE_MUTED
    }

    fun drawTableHeader(canvas: Canvas, y: Float, strings: ReportStringProvider) {
        fillPaint.color = COLOR_HEADER_BG
        canvas.drawRect(24f, y - 11f, 571f, y + 5f, fillPaint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 7.6f
        textPaint.color = COLOR_SLATE_DARK

        drawFitText(canvas, strings.thIndex, COL_INDEX_X, y, COL_INDEX_W, textPaint)
        drawFitText(canvas, strings.thName, COL_NAME_X, y, COL_NAME_W, textPaint)
        drawFitText(canvas, "${strings.thVendor} / ${strings.thModel}", COL_MODEL_X, y, COL_MODEL_W, textPaint)
        drawFitText(canvas, strings.thSerial, COL_SERIAL_X, y, COL_SERIAL_W, textPaint)
        drawFitText(canvas, "${strings.thIp} : ${strings.thPort}", COL_ENDPOINT_X, y, COL_ENDPOINT_W, textPaint)
        drawFitText(canvas, strings.thMac, COL_MAC_X, y, COL_MAC_W, textPaint)

        linePaint.strokeWidth = 0.8f
        linePaint.color = COLOR_BORDER_LINE
        canvas.drawLine(24f, y + 5f, 571f, y + 5f, linePaint)
    }

    fun drawDeviceRow(
        canvas: Canvas,
        startY: Float,
        device: CommissionedDeviceItem
    ) {
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        textPaint.textSize = 7.5f
        textPaint.color = COLOR_SLATE_DARK

        drawFitText(canvas, device.index.toString(), COL_INDEX_X, startY, COL_INDEX_W, textPaint)

        val nameText = device.customName.ifBlank { "\u2014" }
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        drawFitText(canvas, nameText, COL_NAME_X, startY, COL_NAME_W, textPaint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val modelText = "${device.vendor} ${device.model}"
        drawFitText(canvas, modelText, COL_MODEL_X, startY, COL_MODEL_W, textPaint)

        drawFitText(canvas, device.serialNumber, COL_SERIAL_X, startY, COL_SERIAL_W, monoPaint)
        drawFitText(canvas, "${device.ipAddress}:${device.port}", COL_ENDPOINT_X, startY, COL_ENDPOINT_W, textPaint)
        drawFitText(canvas, device.macAddress, COL_MAC_X, startY, COL_MAC_W, monoPaint)

        linePaint.strokeWidth = 0.5f
        linePaint.color = COLOR_ROW_DIVIDER
        canvas.drawLine(24f, startY + 4f, 571f, startY + 4f, linePaint)
    }

    private fun drawFitText(canvas: Canvas, text: String, x: Float, y: Float, maxW: Float, paint: Paint) {
        val measuredCount = paint.breakText(text, true, maxW, null)
        val textToDraw = if (measuredCount < text.length) {
            text.substring(0, (measuredCount - 1).coerceAtLeast(0)) + "\u2026"
        } else {
            text
        }
        canvas.drawText(textToDraw, x, y, paint)
    }
}
