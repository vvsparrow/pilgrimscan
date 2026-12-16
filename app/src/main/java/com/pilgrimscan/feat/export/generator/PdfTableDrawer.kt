package com.pilgrimscan.feat.export.generator

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.pilgrimscan.feat.auth.model.CameraAuthStatus
import com.pilgrimscan.feat.export.model.CommissionedDeviceItem
import com.pilgrimscan.feat.export.provider.ReportStringProvider

class PdfTableDrawer(
    private val textPaint: Paint,
    private val linePaint: Paint,
    private val fillPaint: Paint
) {
    fun drawTableHeader(canvas: Canvas, y: Float, strings: ReportStringProvider) {
        fillPaint.color = Color.parseColor("#F1F5F9")
        canvas.drawRect(24f, y - 12f, 571f, y + 6f, fillPaint)

        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 7.5f
        textPaint.color = Color.parseColor("#334155")

        canvas.drawText(strings.thIndex, 28f, y, textPaint)
        canvas.drawText(strings.thVendor, 44f, y, textPaint)
        canvas.drawText(strings.thModel, 102f, y, textPaint)
        canvas.drawText(strings.thIp, 180f, y, textPaint)
        canvas.drawText(strings.thPort, 246f, y, textPaint)
        canvas.drawText(strings.thMac, 274f, y, textPaint)
        canvas.drawText(strings.thSerial, 362f, y, textPaint)
        canvas.drawText(strings.thStatus, 436f, y, textPaint)
        canvas.drawText(strings.thRtsp, 506f, y, textPaint)

        linePaint.strokeWidth = 0.8f
        linePaint.color = Color.parseColor("#CBD5E1")
        canvas.drawLine(24f, y + 6f, 571f, y + 6f, linePaint)
    }

    fun drawTableRows(
        canvas: Canvas,
        startY: Float,
        devices: List<CommissionedDeviceItem>,
        strings: ReportStringProvider
    ) {
        var currentY = startY
        devices.forEach { device ->
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textPaint.textSize = 7.2f
            textPaint.color = Color.parseColor("#0F172A")

            canvas.drawText(device.index.toString(), 28f, currentY, textPaint)
            canvas.drawText(device.vendor.take(11), 44f, currentY, textPaint)
            canvas.drawText(device.model.take(14), 102f, currentY, textPaint)
            canvas.drawText(device.ipAddress, 180f, currentY, textPaint)
            canvas.drawText(device.port.toString(), 246f, currentY, textPaint)
            canvas.drawText(device.macAddress, 274f, currentY, textPaint)
            canvas.drawText(device.serialNumber.take(12), 362f, currentY, textPaint)

            textPaint.color = getStatusColor(device.authStatus)
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val statusText = strings.formatAuthStatus(device.authStatus).take(13)
            canvas.drawText(statusText, 436f, currentY, textPaint)

            textPaint.color = Color.parseColor("#475569")
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val rtspShort = device.rtspUrl.substringAfter("://").take(13)
            canvas.drawText(rtspShort, 506f, currentY, textPaint)

            linePaint.strokeWidth = 0.6f
            linePaint.color = Color.parseColor("#E2E8F0")
            canvas.drawLine(24f, currentY + 4f, 571f, currentY + 4f, linePaint)

            currentY += 18f
        }
    }

    private fun getStatusColor(status: CameraAuthStatus): Int {
        return when (status) {
            CameraAuthStatus.AUTHORIZED -> Color.parseColor("#15803D")
            CameraAuthStatus.FACTORY_DEFAULT -> Color.parseColor("#B45309")
            CameraAuthStatus.UNAUTHORIZED -> Color.parseColor("#B91C1C")
            CameraAuthStatus.CHECKING -> Color.parseColor("#475569")
        }
    }
}
