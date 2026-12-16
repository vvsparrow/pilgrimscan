package com.pilgrimscan.feat.export.share

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.pilgrimscan.R
import com.pilgrimscan.feat.export.generator.CsvReportGenerator
import com.pilgrimscan.feat.export.generator.PdfReportGenerator
import com.pilgrimscan.feat.export.model.CommissioningReport
import com.pilgrimscan.feat.export.provider.ReportStringProvider
import java.io.File
import java.io.FileOutputStream

class ReportShareManager(
    private val context: Context,
    private val stringProvider: ReportStringProvider,
    private val csvGenerator: CsvReportGenerator = CsvReportGenerator(),
    private val pdfGenerator: PdfReportGenerator = PdfReportGenerator()
) {
    fun shareCsv(report: CommissioningReport) {
        val file = getReportFile("pilgrim_inventory_${System.currentTimeMillis()}.csv")
        file.writeText(csvGenerator.generate(report, stringProvider))
        launchShareIntent(file, "text/csv")
    }

    fun sharePdf(report: CommissioningReport) {
        val file = getReportFile("pilgrim_handover_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            pdfGenerator.generate(report, out, stringProvider)
        }
        launchShareIntent(file, "application/pdf")
    }

    private fun getReportFile(fileName: String): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        return File(dir, fileName)
    }

    private fun launchShareIntent(file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.export_title))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.export_title)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
