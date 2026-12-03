package com.example

import com.example.data.model.AttendanceRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.ProductionRecord
import com.example.data.model.ReportSummary
import com.example.data.model.Worker
import com.example.util.ExcelReportGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class ExcelReportGeneratorTest {

    @Test
    fun generatedWorkbook_hasValidOoxmlStructureAndAllFiveSheets() {
        val summary = ReportSummary(
            title = "Monthly Report",
            dateRangeText = "Nov 2026",
            totalProductionValue = 15000.0,
            totalProductionCount = 1,
            totalUnitsProduced = 100.0,
            totalWages = 1200.0,
            totalAdvancePaid = 200.0,
            totalOtherExpenses = 800.0,
            totalOverallCost = 2000.0,
            netProfitOrLoss = 13000.0,
            profitMarginPercent = 86.7,
            isProfitable = true,
            expenseCategoryBreakdown = mapOf("Raw Material & Steel" to 800.0),
            productionItemBreakdown = mapOf("Steel Bolts <M8>" to 15000.0)
        )
        val productions = listOf(
            ProductionRecord(
                id = 1,
                date = "2026-11-13",
                itemName = "Steel Bolts <M8> & Nuts",
                quantity = 100.0,
                unit = "Kg",
                unitPrice = 150.0,
                totalValue = 15000.0,
                batchNumber = "B-01",
                notes = "Steel batch"
            )
        )
        val workers = listOf(
            Worker(id = 1, name = "Ramesh", phone = "9876543210", role = "Operator", dailyWage = 600.0, overtimeHourlyRate = 100.0)
        )
        val attendances = listOf(
            AttendanceRecord(id = 1, date = "2026-11-13", workerId = 1, workerName = "Ramesh", status = "PRESENT", overtimeHours = 2.0, wageCalculated = 800.0, advancePaid = 200.0)
        )
        val expenses = listOf(
            ExpenseRecord(id = 1, date = "2026-11-13", category = "Raw Material & Steel", amount = 800.0, paidTo = "A&B Traders", paymentMode = "UPI", notes = "Cash <paid>")
        )

        val bytes = ExcelReportGenerator.buildFullReportBytes(
            summary = summary,
            productions = productions,
            attendances = attendances,
            expenses = expenses,
            workers = workers
        )

        assertTrue("Excel bytes should not be empty", bytes.isNotEmpty())

        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes()
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val expectedFiles = listOf(
            "[Content_Types].xml",
            "_rels/.rels",
            "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels",
            "xl/styles.xml",
            "xl/worksheets/sheet1.xml",
            "xl/worksheets/sheet2.xml",
            "xl/worksheets/sheet3.xml",
            "xl/worksheets/sheet4.xml",
            "xl/worksheets/sheet5.xml"
        )
        expectedFiles.forEach { path ->
            assertTrue("Missing OOXML entry: $path", entries.containsKey(path))
        }

        // Verify every XML entry parses cleanly with standard XML DOM parser
        val dbf = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val builder = dbf.newDocumentBuilder()
        entries.forEach { (name, content) ->
            val doc = builder.parse(ByteArrayInputStream(content))
            assertTrue("Empty XML root in $name", doc.documentElement.tagName.isNotEmpty())
        }

        val workbookXml = String(entries["xl/workbook.xml"]!!, Charsets.UTF_8)
        assertTrue(workbookXml.contains("Summary &amp; P&amp;L"))
        assertTrue(workbookXml.contains("Production"))
        assertTrue(workbookXml.contains("Attendance &amp; Wages"))
        assertTrue(workbookXml.contains("Expenses"))
        assertTrue(workbookXml.contains("Workers"))

        val prodSheetXml = String(entries["xl/worksheets/sheet2.xml"]!!, Charsets.UTF_8)
        assertTrue(prodSheetXml.contains("Steel Bolts &lt;M8&gt; &amp; Nuts"))
        assertTrue(prodSheetXml.contains("SUM(F5:F5)"))
        assertEquals(1, productions.size)
    }
}
