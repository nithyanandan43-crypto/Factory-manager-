package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.ProductionRecord
import com.example.data.model.ReportSummary
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    fun generateReportPdf(
        context: Context,
        summary: ReportSummary,
        productions: List<ProductionRecord>,
        attendances: List<AttendanceRecord>,
        expenses: List<ExpenseRecord>
    ): File? {
        val pdfDocument = PdfDocument()
        return try {
            val pageWidth = 595 // A4 standard width
            val pageHeight = 842 // A4 standard height

            // Page 1: Executive Summary & Production
            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header Background
        paint.color = Color.rgb(26, 35, 50) // Dark Navy
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 95f, paint)

        // Header Accent Strip
        paint.color = Color.rgb(245, 158, 11) // Warm Amber
        canvas.drawRect(0f, 95f, pageWidth.toFloat(), 100f, paint)

        // Title
        paint.color = Color.WHITE
        paint.textSize = 20f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("FACTORY PRODUCTION & FINANCIAL REPORT", 30f, 40f, paint)

        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.rgb(210, 220, 240)
        canvas.drawText("Small Factory Production, Attendance, Wages & Expenses Report", 30f, 62f, paint)

        val timeStr = SimpleDateFormat("dd-MMM-yyyy HH:mm", Locale.getDefault()).format(Date())
        paint.textSize = 9f
        paint.color = Color.rgb(180, 195, 215)
        canvas.drawText("Period: ${summary.dateRangeText}  |  Generated: $timeStr", 30f, 80f, paint)

        var currentY = 125f

        // KPI Summary Cards (4 Columns)
        val cardWidth = 125f
        val cardHeight = 65f
        val cardSpacing = 12f
        var startX = 25f

        // 1. Production Value Card
        drawMetricCard(
            canvas, startX, currentY, cardWidth, cardHeight,
            title = "Production",
            value = "₹ " + String.format(Locale.getDefault(), "%,.0f", summary.totalProductionValue),
            sub = "${summary.totalProductionCount} Entries / ${String.format("%.0f", summary.totalUnitsProduced)} units",
            bgColor = Color.rgb(238, 246, 255),
            borderColor = Color.rgb(147, 197, 253),
            textColor = Color.rgb(30, 64, 175)
        )

        // 2. Wages Card
        startX += cardWidth + cardSpacing
        drawMetricCard(
            canvas, startX, currentY, cardWidth, cardHeight,
            title = "Worker Wages",
            value = "₹ " + String.format(Locale.getDefault(), "%,.0f", summary.totalWages),
            sub = "Adv: ₹${String.format("%.0f", summary.totalAdvancePaid)}",
            bgColor = Color.rgb(254, 242, 242),
            borderColor = Color.rgb(252, 165, 165),
            textColor = Color.rgb(153, 27, 27)
        )

        // 3. Other Expenses Card
        startX += cardWidth + cardSpacing
        drawMetricCard(
            canvas, startX, currentY, cardWidth, cardHeight,
            title = "Expenses",
            value = "₹ " + String.format(Locale.getDefault(), "%,.0f", summary.totalOtherExpenses),
            sub = "Cost: ₹${String.format("%.0f", summary.totalOverallCost)}",
            bgColor = Color.rgb(255, 251, 235),
            borderColor = Color.rgb(252, 211, 77),
            textColor = Color.rgb(146, 64, 14)
        )

        // 4. Net Profit/Loss Card
        startX += cardWidth + cardSpacing
        val profitBg = if (summary.isProfitable) Color.rgb(236, 253, 245) else Color.rgb(254, 242, 242)
        val profitBorder = if (summary.isProfitable) Color.rgb(110, 231, 183) else Color.rgb(252, 165, 165)
        val profitText = if (summary.isProfitable) Color.rgb(6, 95, 70) else Color.rgb(153, 27, 27)
        val profitLabel = if (summary.isProfitable) "NET PROFIT" else "NET LOSS"
        val profitPrefix = if (summary.isProfitable) "+₹ " else "-₹ "
        drawMetricCard(
            canvas, startX, currentY, cardWidth, cardHeight,
            title = profitLabel,
            value = profitPrefix + String.format(Locale.getDefault(), "%,.0f", Math.abs(summary.netProfitOrLoss)),
            sub = "Margin: ${String.format("%.1f", summary.profitMarginPercent)}%",
            bgColor = profitBg,
            borderColor = profitBorder,
            textColor = profitText
        )

        currentY += cardHeight + 25f

        // Table 1: Production Entries
        currentY = drawSectionHeader(canvas, currentY, "1. Daily Production Entries")
        val prodHeaders = listOf("Date", "Item Name", "Qty", "Rate", "Total Value")
        val prodColWidths = listOf(80f, 215f, 85f, 75f, 90f)
        currentY = drawTableHeader(canvas, currentY, prodHeaders, prodColWidths)

        paint.textSize = 9f
        paint.color = Color.rgb(30, 41, 59)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

        val maxProdsOnPage1 = 8
        val firstPageProds = productions.take(maxProdsOnPage1)

        for (prod in firstPageProds) {
            val isEven = (productions.indexOf(prod) % 2 == 0)
            drawTableRowBg(canvas, currentY, isEven)

            var cellX = 25f
            canvas.drawText(prod.date, cellX + 4f, currentY + 14f, paint)
            cellX += prodColWidths[0]
            val safeName = if (prod.itemName.length > 28) prod.itemName.take(26) + ".." else prod.itemName
            canvas.drawText(safeName, cellX + 4f, currentY + 14f, paint)
            cellX += prodColWidths[1]
            canvas.drawText("${prod.quantity} ${prod.unit}", cellX + 4f, currentY + 14f, paint)
            cellX += prodColWidths[2]
            canvas.drawText("₹${prod.unitPrice}", cellX + 4f, currentY + 14f, paint)
            cellX += prodColWidths[3]
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("₹${String.format("%.0f", prod.totalValue)}", cellX + 4f, currentY + 14f, paint)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

            currentY += 20f
        }

        if (productions.isEmpty()) {
            paint.color = Color.GRAY
            canvas.drawText("No Production Records", 35f, currentY + 14f, paint)
            currentY += 22f
        }

        currentY += 15f

        // Table 2: Daily Expenses Summary
        currentY = drawSectionHeader(canvas, currentY, "2. Daily Factory Expenses")
        val expHeaders = listOf("Date", "Category", "Paid To", "Mode", "Amount")
        val expColWidths = listOf(80f, 175f, 135f, 65f, 90f)
        currentY = drawTableHeader(canvas, currentY, expHeaders, expColWidths)

        val maxExpOnPage1 = 6
        val firstPageExps = expenses.take(maxExpOnPage1)

        for (exp in firstPageExps) {
            val isEven = (expenses.indexOf(exp) % 2 == 0)
            drawTableRowBg(canvas, currentY, isEven)

            var cellX = 25f
            canvas.drawText(exp.date, cellX + 4f, currentY + 14f, paint)
            cellX += expColWidths[0]
            val safeCat = if (exp.category.length > 24) exp.category.take(22) + ".." else exp.category
            canvas.drawText(safeCat, cellX + 4f, currentY + 14f, paint)
            cellX += expColWidths[1]
            val safePaid = if (exp.paidTo.length > 18) exp.paidTo.take(16) + ".." else exp.paidTo
            canvas.drawText(safePaid.ifEmpty { "-" }, cellX + 4f, currentY + 14f, paint)
            cellX += expColWidths[2]
            canvas.drawText(exp.paymentMode, cellX + 4f, currentY + 14f, paint)
            cellX += expColWidths[3]
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("₹${String.format("%.0f", exp.amount)}", cellX + 4f, currentY + 14f, paint)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

            currentY += 20f
        }

        if (expenses.isEmpty()) {
            paint.color = Color.GRAY
            canvas.drawText("No Expense Records", 35f, currentY + 14f, paint)
            currentY += 22f
        }

        // Draw footer on page 1
        drawFooter(canvas, pageNumber, pageWidth, pageHeight)
        pdfDocument.finishPage(page)

        // Page 2: Worker Attendance, Wages & Financial Breakdown
        pageNumber = 2
        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        page = pdfDocument.startPage(pageInfo)
        canvas = page.canvas

        // Header for Page 2
        paint.color = Color.rgb(26, 35, 50)
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 55f, paint)
        paint.color = Color.rgb(245, 158, 11)
        canvas.drawRect(0f, 55f, pageWidth.toFloat(), 58f, paint)

        paint.color = Color.WHITE
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("FACTORY REPORT - WORKERS & WAGES", 30f, 35f, paint)

        currentY = 80f

        // Table 3: Worker Attendance & Wages
        currentY = drawSectionHeader(canvas, currentY, "3. Worker Attendance & Wages")
        val attHeaders = listOf("Date", "Worker Name", "Status", "OT Hours", "Advance", "Daily Wage")
        val attColWidths = listOf(75f, 160f, 85f, 75f, 65f, 85f)
        currentY = drawTableHeader(canvas, currentY, attHeaders, attColWidths)

        paint.textSize = 9f
        paint.color = Color.rgb(30, 41, 59)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

        val maxAttOnPage2 = 14
        val displayAtts = attendances.take(maxAttOnPage2)

        for (att in displayAtts) {
            val isEven = (attendances.indexOf(att) % 2 == 0)
            drawTableRowBg(canvas, currentY, isEven)

            var cellX = 25f
            canvas.drawText(att.date, cellX + 4f, currentY + 14f, paint)
            cellX += attColWidths[0]
            val safeName = if (att.workerName.length > 20) att.workerName.take(18) + ".." else att.workerName
            canvas.drawText(safeName, cellX + 4f, currentY + 14f, paint)
            cellX += attColWidths[1]
            val statusLabel = when (att.status) {
                "PRESENT" -> "Present"
                "HALF_DAY" -> "Half Day"
                else -> "Absent"
            }
            canvas.drawText(statusLabel, cellX + 4f, currentY + 14f, paint)
            cellX += attColWidths[2]
            canvas.drawText("${att.overtimeHours} hrs", cellX + 4f, currentY + 14f, paint)
            cellX += attColWidths[3]
            canvas.drawText("₹${String.format("%.0f", att.advancePaid)}", cellX + 4f, currentY + 14f, paint)
            cellX += attColWidths[4]
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("₹${String.format("%.0f", att.wageCalculated)}", cellX + 4f, currentY + 14f, paint)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

            currentY += 20f
        }

        if (attendances.isEmpty()) {
            paint.color = Color.GRAY
            canvas.drawText("No Attendance Records", 35f, currentY + 14f, paint)
            currentY += 22f
        }

        currentY += 20f

        // Financial Breakdown Box
        currentY = drawSectionHeader(canvas, currentY, "4. Financial Summary & Net P&L")
        
        paint.color = Color.rgb(248, 250, 252)
        canvas.drawRoundRect(25f, currentY, pageWidth - 25f, currentY + 130f, 12f, 12f, paint)
        paint.color = Color.rgb(226, 232, 240)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(25f, currentY, pageWidth - 25f, currentY + 130f, 12f, 12f, paint)
        paint.style = Paint.Style.FILL

        var lineY = currentY + 22f
        paint.textSize = 10f
        paint.color = Color.rgb(71, 85, 105)

        // Production Value
        canvas.drawText("A. Total Production Revenue:", 40f, lineY, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(30, 64, 175)
        canvas.drawText("₹ " + String.format(Locale.getDefault(), "%,.2f", summary.totalProductionValue), 420f, lineY, paint)

        // Wages
        lineY += 20f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.rgb(71, 85, 105)
        canvas.drawText("B. Worker Wages Total:", 40f, lineY, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(185, 28, 28)
        canvas.drawText("₹ " + String.format(Locale.getDefault(), "%,.2f", summary.totalWages), 420f, lineY, paint)

        // Other Expenses
        lineY += 20f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.rgb(71, 85, 105)
        canvas.drawText("C. Other Factory Expenses:", 40f, lineY, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = Color.rgb(185, 28, 28)
        canvas.drawText("₹ " + String.format(Locale.getDefault(), "%,.2f", summary.totalOtherExpenses), 420f, lineY, paint)

        // Total Cost Divider
        lineY += 15f
        paint.color = Color.rgb(203, 213, 225)
        canvas.drawLine(40f, lineY, pageWidth - 40f, lineY, paint)

        lineY += 16f
        paint.color = Color.rgb(15, 23, 42)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Total Factory Cost (B + C):", 40f, lineY, paint)
        canvas.drawText("₹ " + String.format(Locale.getDefault(), "%,.2f", summary.totalOverallCost), 420f, lineY, paint)

        // Net Profit/Loss highlight
        lineY += 22f
        paint.color = if (summary.isProfitable) Color.rgb(5, 150, 105) else Color.rgb(220, 38, 38)
        val pLabel = if (summary.isProfitable) "NET PROFIT (A - Total Cost):" else "NET LOSS (Total Cost - A):"
        canvas.drawText(pLabel, 40f, lineY, paint)
        val pPrefix = if (summary.isProfitable) "+₹ " else "-₹ "
        canvas.drawText(pPrefix + String.format(Locale.getDefault(), "%,.2f", Math.abs(summary.netProfitOrLoss)), 420f, lineY, paint)

        // Footer & Signature line
        lineY += 45f
        paint.color = Color.rgb(100, 116, 139)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 9f
        canvas.drawText("Manager Signature: ____________________", 40f, lineY, paint)
        canvas.drawText("Date: _____________", 380f, lineY, paint)

        drawFooter(canvas, pageNumber, pageWidth, pageHeight)
        pdfDocument.finishPage(page)

            // Save PDF to cache or external files dir
            val reportDir = File(context.cacheDir, "reports")
            if (!reportDir.exists()) reportDir.mkdirs()
            val file = File(reportDir, "Factory_Report_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { outputStream ->
                pdfDocument.writeTo(outputStream)
                outputStream.flush()
            }
            pdfDocument.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                pdfDocument.close()
            } catch (_: Exception) {
            }
            null
        }
    }

    private fun drawMetricCard(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        title: String,
        value: String,
        sub: String,
        bgColor: Int,
        borderColor: Int,
        textColor: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = bgColor
        canvas.drawRoundRect(x, y, x + w, y + h, 8f, 8f, paint)

        paint.color = borderColor
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(x, y, x + w, y + h, 8f, 8f, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.rgb(71, 85, 105)
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(title, x + 8f, y + 16f, paint)

        paint.color = textColor
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(value, x + 8f, y + 36f, paint)

        paint.color = Color.rgb(100, 116, 139)
        paint.textSize = 7.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(sub, x + 8f, y + 52f, paint)
    }

    private fun drawSectionHeader(canvas: Canvas, y: Float, title: String): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.rgb(30, 41, 59)
        paint.textSize = 11f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(title, 25f, y, paint)

        paint.color = Color.rgb(226, 232, 240)
        paint.strokeWidth = 1f
        canvas.drawLine(25f, y + 6f, 570f, y + 6f, paint)
        return y + 18f
    }

    private fun drawTableHeader(
        canvas: Canvas,
        y: Float,
        headers: List<String>,
        widths: List<Float>
    ): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.rgb(241, 245, 249)
        canvas.drawRoundRect(25f, y, 570f, y + 20f, 4f, 4f, paint)

        paint.color = Color.rgb(30, 41, 59)
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        var curX = 25f
        for (i in headers.indices) {
            canvas.drawText(headers[i], curX + 4f, y + 14f, paint)
            curX += widths[i]
        }
        return y + 22f
    }

    private fun drawTableRowBg(canvas: Canvas, y: Float, isEven: Boolean) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = if (isEven) Color.rgb(255, 255, 255) else Color.rgb(248, 250, 252)
        canvas.drawRect(25f, y, 570f, y + 20f, paint)
        paint.color = Color.rgb(241, 245, 249)
        paint.strokeWidth = 0.5f
        canvas.drawLine(25f, y + 20f, 570f, y + 20f, paint)
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int, width: Int, height: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.rgb(148, 163, 184)
        paint.textSize = 8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Factory Manager App - Exported Report", 25f, height - 20f, paint)
        canvas.drawText("Page $pageNumber / 2", width - 75f, height - 20f, paint)
    }
}
