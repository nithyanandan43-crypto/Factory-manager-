package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.ReportSummary
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

object ShareHelper {

    fun generateWhatsAppText(summary: ReportSummary): String {
        val profitText = if (summary.isProfitable) {
            "🟢 *PROFIT: +₹" + String.format(Locale.getDefault(), "%,.0f", summary.netProfitOrLoss) + "*"
        } else {
            "🔴 *LOSS: -₹" + String.format(Locale.getDefault(), "%,.0f", Math.abs(summary.netProfitOrLoss)) + "*"
        }

        return """
🏭 *Factory Report*
━━━━━━━━━━━━━━━━━━━━━
📅 *Report Period:* ${summary.dateRangeText}

📊 *Key Highlights:*
• *Total Production Value:* ₹${String.format(Locale.getDefault(), "%,.0f", summary.totalProductionValue)} (${summary.totalProductionCount} entries / ${String.format("%.0f", summary.totalUnitsProduced)} units)
• *Worker Wages Total:* ₹${String.format(Locale.getDefault(), "%,.0f", summary.totalWages)} (Advance: ₹${String.format("%.0f", summary.totalAdvancePaid)})
• *Other Factory Expenses:* ₹${String.format(Locale.getDefault(), "%,.0f", summary.totalOtherExpenses)}
-------------------------------------
📉 *Total Factory Cost:* ₹${String.format(Locale.getDefault(), "%,.0f", summary.totalOverallCost)}
━━━━━━━━━━━━━━━━━━━━━
💰 *Net Result (P&L):*
$profitText
📈 *Profit Margin:* ${String.format(Locale.getDefault(), "%.1f", summary.profitMarginPercent)}%

📄 _Detailed PDF report attached._
_Generated via Factory Manager App_
        """.trimIndent()
    }

    fun shareReportViaWhatsApp(context: Context, summary: ReportSummary, pdfFile: File?) {
        val textMessage = generateWhatsAppText(summary)

        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                if (pdfFile != null && pdfFile.exists()) {
                    val uri: Uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        pdfFile
                    )
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, textMessage)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, textMessage)
                }
            }

            // Try targeting WhatsApp directly
            val whatsappIntent = Intent(intent).apply {
                setPackage("com.whatsapp")
            }

            if (whatsappIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(whatsappIntent)
            } else {
                // Try WhatsApp Business
                val whatsappBizIntent = Intent(intent).apply {
                    setPackage("com.whatsapp.w4b")
                }
                if (whatsappBizIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(whatsappBizIntent)
                } else {
                    // Fallback to system share chooser
                    val chooser = Intent.createChooser(intent, "Share Report via")
                    context.startActivity(chooser)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Unable to share report: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun openPdfFile(context: Context, pdfFile: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open PDF"))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "No PDF viewer app available", Toast.LENGTH_SHORT).show()
        }
    }

    fun savePdfToDownloads(context: Context, pdfFile: File): Boolean {
        return try {
            val fileName = "Factory_Report_${System.currentTimeMillis()}.pdf"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/FactoryReports")
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(pdfFile).use { input ->
                            input.copyTo(out)
                        }
                    }
                    Toast.makeText(context, "PDF saved to Downloads folder", Toast.LENGTH_LONG).show()
                    true
                } else false
            } else {
                @Suppress("DEPRECATION")
                val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val destFile = File(downloadDir, fileName)
                FileInputStream(pdfFile).use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                Toast.makeText(context, "PDF downloaded: ${destFile.name}", Toast.LENGTH_LONG).show()
                true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Download error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            false
        }
    }

    const val MIME_TYPE_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun saveExcelToDownloads(context: Context, excelFile: File): String? {
        return try {
            val fileName = excelFile.name.ifBlank { "Factory_Report_${System.currentTimeMillis()}.xlsx" }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, MIME_TYPE_XLSX)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/FactoryReports")
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(excelFile).use { input ->
                            input.copyTo(out)
                        }
                    }
                    "Downloads/FactoryReports/$fileName"
                } else {
                    null
                }
            } else {
                val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: context.filesDir
                if (!downloadDir.exists()) downloadDir.mkdirs()
                val destFile = File(downloadDir, fileName)
                FileInputStream(excelFile).use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                destFile.name
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun saveFileToUri(context: Context, sourceFile: File, destinationUri: Uri): Boolean {
        return try {
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            } ?: return false
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun openExcelFile(context: Context, excelFile: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                excelFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, MIME_TYPE_XLSX)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open Excel"))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(
                context,
                "No Excel app found — file saved in Downloads",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun shareExcelFile(context: Context, excelFile: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                excelFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = MIME_TYPE_XLSX
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "Attached Factory Data Excel Report (.xlsx).")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                intent,
                "Share Excel Report"
            )
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Unable to share file: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}
