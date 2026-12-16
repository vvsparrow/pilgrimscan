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
    private val linePaint: Paint
) {
    fun drawTableHeader(canvas: Canvas, y: Float, strings: ReportStringProvider) {
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textSize = 8.5f
        textPaint.color = Color.parseColor("#1E2638")

        canvas.drawText(strings.thIndex, 28f, y, textPaint)
        canvas.drawText(strings.thModelVendor, 48f, y, textPaint)
        canvas.drawText(strings.thIpPort, 185f, y, textPaint)
        canvas.drawText(strings.thMac, 285f, y, textPaint)
        canvas.drawText(strings.thSerial, 395f, y, textPaint)
        canvas.drawText(strings.thStatus, 485f, y, textPaint)

        linePaint.strokeWidth = 1f
        linePaint.color = Color.parseColor("#CBD5E1")
        canvas.drawLine(24f, y + 5f, 571f, y + 5f, linePaint)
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
            textPaint.textSize = 7.8f
            textPaint.color = Color.parseColor("#1E2638")

            canvas.drawText(device.index.toString(), 28f, currentY, textPaint)
            val modelVendor = "${device.model} / ${device.vendor}".take(23)
            canvas.drawText(modelVendor, 48f, currentY, textPaint)
            canvas.drawText("${device.ipAddress}:${device.port}", 185f, currentY, textPaint)
            canvas.drawText(device.macAddress, 285f, currentY, textPaint)
            canvas.drawText(device.serialNumber.take(14), 395f, currentY, textPaint)

            textPaint.color = getStatusColor(device.authStatus)
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val statusText = strings.formatAuthStatus(device.authStatus).take(16)
            canvas.drawText(statusText, 485f, currentY, textPaint)

            linePaint.strokeWidth = 0.7f
            linePaint.color = Color.parseColor("#E2E8F0")
            canvas.drawLine(24f, currentY + 4f, 571f, currentY + 4f, linePaint)

            currentY += 18f
        }
    }

    private fun getStatusColor(status: CameraAuthStatus): Int {
        return when (status) {
            CameraAuthStatus.AUTHORIZED -> Color.parseColor("#00A046")
            CameraAuthStatus.FACTORY_DEFAULT -> Color.parseColor("#D27800")
            CameraAuthStatus.UNAUTHORIZED -> Color.parseColor("#D72D2D")
            CameraAuthStatus.CHECKING -> Color.parseColor("#555F6E")
        }
    }
}
