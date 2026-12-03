package com.example.util

import android.content.Context
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.ProductionRecord
import com.example.data.model.ReportSummary
import com.example.data.model.Worker
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates genuine multi-sheet Microsoft Excel (.xlsx / ECMA-376 OOXML) workbooks
 * using standard JDK ZipOutputStream with zero external dependencies.
 */
object ExcelReportGenerator {

    private sealed class CellValue {
        data class Text(val value: String, val style: Int = STYLE_DATA_TEXT) : CellValue()
        data class Number(val value: Double, val style: Int = STYLE_DATA_NUMBER) : CellValue()
        data class Formula(val formula: String, val cachedValue: Double, val style: Int = STYLE_TOTAL_NUMBER) : CellValue()
    }

    private data class SheetData(
        val name: String,
        val colWidths: List<Double>,
        val rows: List<List<CellValue>>
    )

    private const val STYLE_DEFAULT = 0
    private const val STYLE_TITLE = 1
    private const val STYLE_SUBTITLE = 2
    private const val STYLE_HEADER = 3
    private const val STYLE_DATA_TEXT = 4
    private const val STYLE_DATA_NUMBER = 5
    private const val STYLE_TOTAL_LABEL = 6
    private const val STYLE_TOTAL_NUMBER = 7
    private const val STYLE_PROFIT = 8
    private const val STYLE_LOSS = 9
    private const val STYLE_SECTION = 10

    fun generateFullReportExcel(
        context: Context,
        summary: ReportSummary,
        productions: List<ProductionRecord>,
        attendances: List<AttendanceRecord>,
        expenses: List<ExpenseRecord>,
        workers: List<Worker>
    ): File? {
        val sheets = buildFullReportSheets(summary, productions, attendances, expenses, workers)
        val fileName = "Factory_Full_Report_${timestampTag()}.xlsx"
        return writeWorkbook(context, fileName, sheets)
    }

    internal fun buildFullReportBytes(
        summary: ReportSummary,
        productions: List<ProductionRecord>,
        attendances: List<AttendanceRecord>,
        expenses: List<ExpenseRecord>,
        workers: List<Worker>
    ): ByteArray = buildXlsxBytes(
        buildFullReportSheets(summary, productions, attendances, expenses, workers)
    )

    private fun buildFullReportSheets(
        summary: ReportSummary,
        productions: List<ProductionRecord>,
        attendances: List<AttendanceRecord>,
        expenses: List<ExpenseRecord>,
        workers: List<Worker>
    ): List<SheetData> = listOf(
        buildSummarySheet(summary),
        buildProductionSheet(productions, summary.dateRangeText),
        buildAttendanceSheet(attendances, summary.dateRangeText),
        buildExpensesSheet(expenses, summary.dateRangeText),
        buildWorkersSheet(workers)
    )

    fun generateProductionExcel(
        context: Context,
        productions: List<ProductionRecord>,
        periodLabel: String = "All Records"
    ): File? {
        val sheets = listOf(buildProductionSheet(productions, periodLabel))
        val fileName = "Production_Data_${timestampTag()}.xlsx"
        return writeWorkbook(context, fileName, sheets)
    }

    fun generateAttendanceExcel(
        context: Context,
        attendances: List<AttendanceRecord>,
        workers: List<Worker>,
        periodLabel: String = "All Records"
    ): File? {
        val sheets = listOf(
            buildAttendanceSheet(attendances, periodLabel),
            buildWorkersSheet(workers)
        )
        val fileName = "Attendance_Wages_${timestampTag()}.xlsx"
        return writeWorkbook(context, fileName, sheets)
    }

    fun generateExpensesExcel(
        context: Context,
        expenses: List<ExpenseRecord>,
        periodLabel: String = "All Records"
    ): File? {
        val sheets = listOf(buildExpensesSheet(expenses, periodLabel))
        val fileName = "Expenses_Data_${timestampTag()}.xlsx"
        return writeWorkbook(context, fileName, sheets)
    }

    private fun buildSummarySheet(summary: ReportSummary): SheetData {
        val generatedAt = SimpleDateFormat("dd-MMM-yyyy HH:mm", Locale.US).format(Date())
        val rows = mutableListOf<List<CellValue>>()

        rows.add(listOf(CellValue.Text("FACTORY PRODUCTION & FINANCIAL REPORT", STYLE_TITLE)))
        rows.add(listOf(CellValue.Text("Period: ${summary.dateRangeText}  |  Generated: $generatedAt", STYLE_SUBTITLE)))
        rows.add(emptyList())

        rows.add(listOf(
            CellValue.Text("Financial Summary (P&L)", STYLE_SECTION),
            CellValue.Text("", STYLE_SECTION),
            CellValue.Text("", STYLE_SECTION)
        ))
        rows.add(listOf(
            CellValue.Text("Metric", STYLE_HEADER),
            CellValue.Text("Amount (INR)", STYLE_HEADER),
            CellValue.Text("Details", STYLE_HEADER)
        ))
        rows.add(listOf(
            CellValue.Text("Total Production Revenue (A)"),
            CellValue.Number(summary.totalProductionValue),
            CellValue.Text("${summary.totalProductionCount} entries / ${formatQty(summary.totalUnitsProduced)} units")
        ))
        rows.add(listOf(
            CellValue.Text("Worker Wages Total (B)"),
            CellValue.Number(summary.totalWages),
            CellValue.Text("Advance Paid: INR ${formatQty(summary.totalAdvancePaid)}")
        ))
        rows.add(listOf(
            CellValue.Text("Other Factory Expenses (C)"),
            CellValue.Number(summary.totalOtherExpenses),
            CellValue.Text("${summary.expenseCategoryBreakdown.size} categories")
        ))
        rows.add(listOf(
            CellValue.Text("Total Factory Cost (B + C)", STYLE_TOTAL_LABEL),
            CellValue.Number(summary.totalOverallCost, STYLE_TOTAL_NUMBER),
            CellValue.Text("Wages + Expenses", STYLE_TOTAL_LABEL)
        ))

        val pnlStyle = if (summary.isProfitable) STYLE_PROFIT else STYLE_LOSS
        val pnlStatus = if (summary.isProfitable) "NET PROFIT" else "NET LOSS"
        rows.add(listOf(
            CellValue.Text("$pnlStatus (A - Cost)", pnlStyle),
            CellValue.Number(summary.netProfitOrLoss, pnlStyle),
            CellValue.Text("Margin: ${String.format(Locale.US, "%.1f", summary.profitMarginPercent)}%", pnlStyle)
        ))

        rows.add(emptyList())
        rows.add(listOf(
            CellValue.Text("Expense Breakdown by Category", STYLE_SECTION),
            CellValue.Text("", STYLE_SECTION),
            CellValue.Text("", STYLE_SECTION)
        ))
        rows.add(listOf(
            CellValue.Text("Category", STYLE_HEADER),
            CellValue.Text("Amount (INR)", STYLE_HEADER),
            CellValue.Text("Share (%)", STYLE_HEADER)
        ))

        if (summary.expenseCategoryBreakdown.isEmpty()) {
            rows.add(listOf(CellValue.Text("No expenses recorded in this period"), CellValue.Number(0.0), CellValue.Text("0%")))
        } else {
            val totalExp = summary.totalOtherExpenses.coerceAtLeast(1.0)
            summary.expenseCategoryBreakdown.forEach { (cat, amt) ->
                val pct = (amt / totalExp) * 100.0
                rows.add(listOf(
                    CellValue.Text(cat),
                    CellValue.Number(amt),
                    CellValue.Text("${String.format(Locale.US, "%.1f", pct)}%")
                ))
            }
        }

        rows.add(emptyList())
        rows.add(listOf(
            CellValue.Text("Production Breakdown by Product", STYLE_SECTION),
            CellValue.Text("", STYLE_SECTION),
            CellValue.Text("", STYLE_SECTION)
        ))
        rows.add(listOf(
            CellValue.Text("Product / Item", STYLE_HEADER),
            CellValue.Text("Total Value (INR)", STYLE_HEADER),
            CellValue.Text("Share (%)", STYLE_HEADER)
        ))

        if (summary.productionItemBreakdown.isEmpty()) {
            rows.add(listOf(CellValue.Text("No production recorded in this period"), CellValue.Number(0.0), CellValue.Text("0%")))
        } else {
            val totalProd = summary.totalProductionValue.coerceAtLeast(1.0)
            summary.productionItemBreakdown.forEach { (item, valAmt) ->
                val pct = (valAmt / totalProd) * 100.0
                rows.add(listOf(
                    CellValue.Text(item),
                    CellValue.Number(valAmt),
                    CellValue.Text("${String.format(Locale.US, "%.1f", pct)}%")
                ))
            }
        }

        return SheetData(
            name = "Summary & P&L",
            colWidths = listOf(36.0, 20.0, 34.0),
            rows = rows
        )
    }

    private fun buildProductionSheet(productions: List<ProductionRecord>, periodLabel: String): SheetData {
        val rows = mutableListOf<List<CellValue>>()
        rows.add(listOf(CellValue.Text("DAILY PRODUCTION RECORDS", STYLE_TITLE)))
        rows.add(listOf(CellValue.Text("Period: $periodLabel  |  Total Records: ${productions.size}", STYLE_SUBTITLE)))
        rows.add(emptyList())

        rows.add(listOf(
            CellValue.Text("Date", STYLE_HEADER),
            CellValue.Text("Item Name", STYLE_HEADER),
            CellValue.Text("Quantity", STYLE_HEADER),
            CellValue.Text("Unit", STYLE_HEADER),
            CellValue.Text("Unit Price (INR)", STYLE_HEADER),
            CellValue.Text("Total Value (INR)", STYLE_HEADER),
            CellValue.Text("Batch Number", STYLE_HEADER),
            CellValue.Text("Notes", STYLE_HEADER)
        ))

        val firstDataRow = rows.size + 1 // 1-indexed for Excel formulas
        if (productions.isEmpty()) {
            rows.add(listOf(CellValue.Text("No production records")))
        } else {
            productions.forEach { p ->
                rows.add(listOf(
                    CellValue.Text(p.date),
                    CellValue.Text(p.itemName),
                    CellValue.Number(p.quantity),
                    CellValue.Text(p.unit),
                    CellValue.Number(p.unitPrice),
                    CellValue.Number(p.totalValue),
                    CellValue.Text(p.batchNumber.ifBlank { "-" }),
                    CellValue.Text(p.notes.ifBlank { "-" })
                ))
            }
            val lastDataRow = rows.size
            val totalQty = productions.sumOf { it.quantity }
            val totalVal = productions.sumOf { it.totalValue }
            rows.add(listOf(
                CellValue.Text("TOTAL", STYLE_TOTAL_LABEL),
                CellValue.Text("${productions.size} entries", STYLE_TOTAL_LABEL),
                CellValue.Formula("SUM(C$firstDataRow:C$lastDataRow)", totalQty, STYLE_TOTAL_NUMBER),
                CellValue.Text("", STYLE_TOTAL_LABEL),
                CellValue.Text("", STYLE_TOTAL_LABEL),
                CellValue.Formula("SUM(F$firstDataRow:F$lastDataRow)", totalVal, STYLE_TOTAL_NUMBER),
                CellValue.Text("", STYLE_TOTAL_LABEL),
                CellValue.Text("", STYLE_TOTAL_LABEL)
            ))
        }

        return SheetData(
            name = "Production",
            colWidths = listOf(14.0, 28.0, 14.0, 12.0, 18.0, 20.0, 16.0, 30.0),
            rows = rows
        )
    }

    private fun buildAttendanceSheet(attendances: List<AttendanceRecord>, periodLabel: String): SheetData {
        val rows = mutableListOf<List<CellValue>>()
        rows.add(listOf(CellValue.Text("WORKER ATTENDANCE & WAGES", STYLE_TITLE)))
        rows.add(listOf(CellValue.Text("Period: $periodLabel  |  Total Records: ${attendances.size}", STYLE_SUBTITLE)))
        rows.add(emptyList())

        rows.add(listOf(
            CellValue.Text("Date", STYLE_HEADER),
            CellValue.Text("Worker Name", STYLE_HEADER),
            CellValue.Text("Status", STYLE_HEADER),
            CellValue.Text("OT Hours", STYLE_HEADER),
            CellValue.Text("Advance Paid (INR)", STYLE_HEADER),
            CellValue.Text("Wage Calculated (INR)", STYLE_HEADER),
            CellValue.Text("Notes", STYLE_HEADER)
        ))

        val firstDataRow = rows.size + 1
        if (attendances.isEmpty()) {
            rows.add(listOf(CellValue.Text("No attendance records")))
        } else {
            attendances.forEach { a ->
                val statusLabel = when (a.status) {
                    "PRESENT" -> "Present"
                    "HALF_DAY" -> "Half Day"
                    else -> "Absent"
                }
                rows.add(listOf(
                    CellValue.Text(a.date),
                    CellValue.Text(a.workerName),
                    CellValue.Text(statusLabel),
                    CellValue.Number(a.overtimeHours),
                    CellValue.Number(a.advancePaid),
                    CellValue.Number(a.wageCalculated),
                    CellValue.Text(a.notes.ifBlank { "-" })
                ))
            }
            val lastDataRow = rows.size
            rows.add(listOf(
                CellValue.Text("TOTAL", STYLE_TOTAL_LABEL),
                CellValue.Text("${attendances.size} records", STYLE_TOTAL_LABEL),
                CellValue.Text("", STYLE_TOTAL_LABEL),
                CellValue.Formula("SUM(D$firstDataRow:D$lastDataRow)", attendances.sumOf { it.overtimeHours }, STYLE_TOTAL_NUMBER),
                CellValue.Formula("SUM(E$firstDataRow:E$lastDataRow)", attendances.sumOf { it.advancePaid }, STYLE_TOTAL_NUMBER),
                CellValue.Formula("SUM(F$firstDataRow:F$lastDataRow)", attendances.sumOf { it.wageCalculated }, STYLE_TOTAL_NUMBER),
                CellValue.Text("", STYLE_TOTAL_LABEL)
            ))
        }

        return SheetData(
            name = "Attendance & Wages",
            colWidths = listOf(14.0, 26.0, 14.0, 12.0, 20.0, 22.0, 28.0),
            rows = rows
        )
    }

    private fun buildExpensesSheet(expenses: List<ExpenseRecord>, periodLabel: String): SheetData {
        val rows = mutableListOf<List<CellValue>>()
        rows.add(listOf(CellValue.Text("DAILY FACTORY EXPENSES", STYLE_TITLE)))
        rows.add(listOf(CellValue.Text("Period: $periodLabel  |  Total Records: ${expenses.size}", STYLE_SUBTITLE)))
        rows.add(emptyList())

        rows.add(listOf(
            CellValue.Text("Date", STYLE_HEADER),
            CellValue.Text("Category", STYLE_HEADER),
            CellValue.Text("Amount (INR)", STYLE_HEADER),
            CellValue.Text("Paid To", STYLE_HEADER),
            CellValue.Text("Payment Mode", STYLE_HEADER),
            CellValue.Text("Notes", STYLE_HEADER)
        ))

        val firstDataRow = rows.size + 1
        if (expenses.isEmpty()) {
            rows.add(listOf(CellValue.Text("No expense records")))
        } else {
            expenses.forEach { e ->
                rows.add(listOf(
                    CellValue.Text(e.date),
                    CellValue.Text(e.category),
                    CellValue.Number(e.amount),
                    CellValue.Text(e.paidTo.ifBlank { "-" }),
                    CellValue.Text(e.paymentMode),
                    CellValue.Text(e.notes.ifBlank { "-" })
                ))
            }
            val lastDataRow = rows.size
            rows.add(listOf(
                CellValue.Text("TOTAL", STYLE_TOTAL_LABEL),
                CellValue.Text("${expenses.size} bills", STYLE_TOTAL_LABEL),
                CellValue.Formula("SUM(C$firstDataRow:C$lastDataRow)", expenses.sumOf { it.amount }, STYLE_TOTAL_NUMBER),
                CellValue.Text("", STYLE_TOTAL_LABEL),
                CellValue.Text("", STYLE_TOTAL_LABEL),
                CellValue.Text("", STYLE_TOTAL_LABEL)
            ))
        }

        return SheetData(
            name = "Expenses",
            colWidths = listOf(14.0, 28.0, 18.0, 24.0, 16.0, 30.0),
            rows = rows
        )
    }

    private fun buildWorkersSheet(workers: List<Worker>): SheetData {
        val rows = mutableListOf<List<CellValue>>()
        rows.add(listOf(CellValue.Text("FACTORY WORKERS MASTER LIST", STYLE_TITLE)))
        rows.add(listOf(CellValue.Text("Total Workers: ${workers.size}", STYLE_SUBTITLE)))
        rows.add(emptyList())

        rows.add(listOf(
            CellValue.Text("Worker ID", STYLE_HEADER),
            CellValue.Text("Name", STYLE_HEADER),
            CellValue.Text("Phone", STYLE_HEADER),
            CellValue.Text("Role", STYLE_HEADER),
            CellValue.Text("Daily Wage (INR)", STYLE_HEADER),
            CellValue.Text("OT Hourly Rate (INR)", STYLE_HEADER),
            CellValue.Text("Status", STYLE_HEADER)
        ))

        if (workers.isEmpty()) {
            rows.add(listOf(CellValue.Text("No workers registered")))
        } else {
            workers.forEach { w ->
                rows.add(listOf(
                    CellValue.Number(w.id.toDouble(), STYLE_DATA_TEXT),
                    CellValue.Text(w.name),
                    CellValue.Text(w.phone.ifBlank { "-" }),
                    CellValue.Text(w.role),
                    CellValue.Number(w.dailyWage),
                    CellValue.Number(w.overtimeHourlyRate),
                    CellValue.Text(if (w.isActive) "Active" else "Inactive")
                ))
            }
        }

        return SheetData(
            name = "Workers",
            colWidths = listOf(12.0, 26.0, 16.0, 24.0, 18.0, 20.0, 12.0),
            rows = rows
        )
    }

    private fun writeWorkbook(
        context: Context,
        fileName: String,
        sheets: List<SheetData>
    ): File? {
        return try {
            val reportDir = File(context.cacheDir, "reports")
            if (!reportDir.exists()) reportDir.mkdirs()
            val file = File(reportDir, fileName)

            val bytes = buildXlsxBytes(sheets)
            FileOutputStream(file).use { fos ->
                fos.write(bytes)
                fos.flush()
            }
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun buildXlsxBytes(sheets: List<SheetData>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            writeZipEntry(zos, "[Content_Types].xml", buildContentTypesXml(sheets.size))
            writeZipEntry(zos, "_rels/.rels", buildRootRelsXml())
            writeZipEntry(zos, "xl/workbook.xml", buildWorkbookXml(sheets))
            writeZipEntry(zos, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
            writeZipEntry(zos, "xl/styles.xml", buildStylesXml())
            sheets.forEachIndexed { index, sheet ->
                writeZipEntry(zos, "xl/worksheets/sheet${index + 1}.xml", buildSheetXml(sheet))
            }
        }
        return baos.toByteArray()
    }

    private fun writeZipEntry(zos: ZipOutputStream, path: String, content: String) {
        zos.putNextEntry(ZipEntry(path))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("</Types>")
    }

    private fun buildRootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun buildWorkbookXml(sheets: List<SheetData>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        sheets.forEachIndexed { index, sheet ->
            val safeName = sanitizeSheetName(sheet.name)
            append("""<sheet name="${escapeXml(safeName)}" sheetId="${index + 1}" r:id="rId${index + 1}"/>""")
        }
        append("</sheets>")
        append("</workbook>")
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun buildStylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="#,##0.00"/>
  </numFmts>
  <fonts count="6">
    <font><sz val="11"/><name val="Calibri"/><color rgb="FF0F172A"/></font>
    <font><b/><sz val="14"/><name val="Calibri"/><color rgb="FF1A2332"/></font>
    <font><i/><sz val="10"/><name val="Calibri"/><color rgb="FF475569"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/><color rgb="FFFFFFFF"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/><color rgb="FF065F46"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/><color rgb="FF991B1B"/></font>
  </fonts>
  <fills count="8">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1A2332"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE2E8F0"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFD1FAE5"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFEE2E2"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFEEF6FF"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFFFFFF"/></patternFill></fill>
  </fills>
  <borders count="3">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
    <border>
      <left style="thin"><color rgb="FF94A3B8"/></left>
      <right style="thin"><color rgb="FF94A3B8"/></right>
      <top style="medium"><color rgb="FF475569"/></top>
      <bottom style="double"><color rgb="FF475569"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="11">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="3" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="7" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="7" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="3" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="164" fontId="1" fillId="3" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="164" fontId="4" fillId="4" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="164" fontId="5" fillId="5" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="1" fillId="6" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
  </cellXfs>
  <cellStyles count="1">
    <cellStyle name="Normal" xfId="0" builtinId="0"/>
  </cellStyles>
</styleSheet>"""

    private fun buildSheetXml(sheet: SheetData): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        if (sheet.colWidths.isNotEmpty()) {
            append("<cols>")
            sheet.colWidths.forEachIndexed { idx, w ->
                val colNum = idx + 1
                append("""<col min="$colNum" max="$colNum" width="$w" customWidth="1"/>""")
            }
            append("</cols>")
        }
        append("<sheetData>")
        sheet.rows.forEachIndexed { rowIdx, row ->
            val rNum = rowIdx + 1
            if (row.isEmpty()) {
                append("""<row r="$rNum"/>""")
            } else {
                append("""<row r="$rNum">""")
                row.forEachIndexed { colIdx, cell ->
                    val ref = "${columnLetter(colIdx)}$rNum"
                    when (cell) {
                        is CellValue.Text -> {
                            append("""<c r="$ref" t="inlineStr" s="${cell.style}"><is><t xml:space="preserve">${escapeXml(cell.value)}</t></is></c>""")
                        }
                        is CellValue.Number -> {
                            val numStr = if (cell.value.isFinite()) cell.value.toString() else "0"
                            append("""<c r="$ref" t="n" s="${cell.style}"><v>$numStr</v></c>""")
                        }
                        is CellValue.Formula -> {
                            val numStr = if (cell.cachedValue.isFinite()) cell.cachedValue.toString() else "0"
                            append("""<c r="$ref" s="${cell.style}"><f>${escapeXml(cell.formula)}</f><v>$numStr</v></c>""")
                        }
                    }
                }
                append("</row>")
            }
        }
        append("</sheetData>")
        append("</worksheet>")
    }

    private fun columnLetter(zeroBasedIndex: Int): String {
        var idx = zeroBasedIndex
        val sb = StringBuilder()
        while (idx >= 0) {
            val rem = idx % 26
            sb.append(('A' + rem))
            idx = (idx / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun sanitizeSheetName(name: String): String {
        val cleaned = name.replace(Regex("[\\\\/?*\\[\\]:]"), " ").trim()
        return if (cleaned.length > 31) cleaned.take(31) else cleaned.ifEmpty { "Sheet" }
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> {
                    val code = ch.code
                    if (code == 0x9 || code == 0xA || code == 0xD || code >= 0x20) {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }

    private fun formatQty(value: Double): String {
        return if (value % 1.0 == 0.0) {
            String.format(Locale.US, "%.0f", value)
        } else {
            String.format(Locale.US, "%.2f", value)
        }
    }

    private fun timestampTag(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
}
