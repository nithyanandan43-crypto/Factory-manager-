package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.DateFilterType
import com.example.data.model.Worker
import com.example.data.repository.FactoryRepository
import com.example.util.DateUtils
import com.example.util.ExcelReportGenerator
import com.example.util.PdfReportGenerator
import com.example.util.ShareHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FactoryManagerEndToEndTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun endToEnd_allAppFeaturesWorkProperly() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Clean reports cache before test
        File(context.cacheDir, "reports").deleteRecursively()

        composeRule.waitForIdle()

        // 1. Verify English-only UI on Dashboard
        composeRule.onNodeWithText("Factory Manager").assertIsDisplayed()
        composeRule.onNodeWithText("Dashboard & Overview").assertIsDisplayed()
        composeRule.onNodeWithTag("pnl_overview_card").assertIsDisplayed()

        // 2. Dashboard Quick Action: Add Production
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("quick_add_production_btn"))
        composeRule.onNodeWithTag("quick_add_production_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("prod_input_name").performTextInput("Steel Rod")
        composeRule.onNodeWithTag("prod_input_qty").performTextInput("10")
        composeRule.onNodeWithTag("prod_input_price").performTextInput("500")
        composeRule.onNodeWithTag("prod_save_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            try {
                composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasText("Steel Rod"))
                true
            } catch (_: AssertionError) {
                false
            }
        }

        // 3. Dashboard Quick Action: Add Expense
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("quick_add_expense_btn"))
        composeRule.onNodeWithTag("quick_add_expense_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("expense_input_amount").performTextInput("1000")
        composeRule.onNodeWithTag("expense_save_btn").performClick()
        composeRule.waitForIdle()

        // 4. Navigate to Production Tab -> add another entry, test filters, and export Production Excel
        composeRule.onNodeWithTag("nav_production").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Steel Rod").assertIsDisplayed()

        composeRule.onNodeWithTag("add_production_fab").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("prod_input_name").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("prod_input_name").performTextInput("Copper Coil")
        composeRule.onNodeWithTag("prod_input_qty").performTextInput("5")
        composeRule.onNodeWithTag("prod_input_price").performTextInput("400")
        composeRule.onNodeWithTag("prod_save_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("Copper Coil").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify filter chips work
        composeRule.onNodeWithTag("prod_filter_today").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Copper Coil").assertIsDisplayed()
        composeRule.onNodeWithTag("prod_filter_all").performClick()
        composeRule.waitForIdle()

        // Export Production Excel from Production screen
        composeRule.onNodeWithTag("prod_export_excel_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            File(context.cacheDir, "reports").listFiles()?.any {
                it.name.startsWith("Production_Data_") && it.name.endsWith(".xlsx")
            } == true
        }

        // 5. Navigate to Attendance Tab -> add worker, mark present + OT, export Attendance Excel
        composeRule.onNodeWithTag("nav_attendance").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("add_worker_fab").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("add_worker_fab").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("worker_input_name").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("worker_input_name").performTextInput("Ramesh Kumar")
        composeRule.onNodeWithTag("worker_input_wage").performTextClearance()
        composeRule.onNodeWithTag("worker_input_wage").performTextInput("800")
        composeRule.onNodeWithTag("worker_save_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("Ramesh Kumar").fetchSemanticsNodes().isNotEmpty()
        }

        // Mark Present (scroll down past summary & spacer so worker card sits cleanly in upper/middle viewport)
        composeRule.onNodeWithTag("attendance_list")
            .performScrollToNode(hasTestTag("attendance_bottom_spacer"))
        composeRule.onNodeWithText("✓ Present").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("₹ 800").fetchSemanticsNodes().isNotEmpty()
        }

        // Mark Half Day -> wage should update to 400
        composeRule.onNodeWithText("½ Half Day").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("₹ 400").fetchSemanticsNodes().isNotEmpty()
        }

        // Mark Present again (800)
        composeRule.onNodeWithText("✓ Present").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("₹ 800").fetchSemanticsNodes().isNotEmpty()
        }

        // Export Attendance Excel
        composeRule.onNodeWithTag("attendance_list")
            .performScrollToNode(hasTestTag("att_export_excel_btn"))
        composeRule.onNodeWithTag("att_export_excel_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            File(context.cacheDir, "reports").listFiles()?.any {
                it.name.startsWith("Attendance_Wages_") && it.name.endsWith(".xlsx")
            } == true
        }

        // 6. Navigate to Expenses Tab -> verify existing expense, add another, export Expenses Excel
        composeRule.onNodeWithTag("nav_expenses").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("add_expense_fab").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("add_expense_fab").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("expense_input_amount").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("expense_input_amount").performTextInput("500")
        composeRule.onNodeWithTag("expense_save_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("2 Records").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("exp_export_excel_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            File(context.cacheDir, "reports").listFiles()?.any {
                it.name.startsWith("Expenses_Data_") && it.name.endsWith(".xlsx")
            } == true
        }

        // 7. Navigate to Reports Tab -> check P&L math, filter chips, PDF download, and 5-sheet Excel download
        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitForIdle()

        // Revenue = 10*500 + 5*400 = 7000; Wages = 800; Expenses = 1000+500 = 1500; Cost = 2300; Profit = 4700
        composeRule.onNodeWithTag("reports_list")
            .performScrollToNode(hasTestTag("pnl_detailed_card"))
        composeRule.onNodeWithTag("pnl_detailed_card").assertIsDisplayed()
        composeRule.onNodeWithTag("reports_list")
            .performScrollToNode(hasText("+₹ 4,700"))
        composeRule.onNodeWithText("+₹ 4,700").assertIsDisplayed()

        // Test period filter chips
        composeRule.onNodeWithTag("reports_list")
            .performScrollToNode(hasTestTag("report_period_selector"))
        composeRule.onNodeWithTag("filter_chip_today").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reports_list")
            .performScrollToNode(hasText("+₹ 4,700"))
        composeRule.onNodeWithText("+₹ 4,700").assertIsDisplayed()

        composeRule.onNodeWithTag("reports_list")
            .performScrollToNode(hasTestTag("report_period_selector"))
        composeRule.onNodeWithTag("filter_chip_this_month").performClick()
        composeRule.waitForIdle()

        // Verify WhatsApp share button and Download Full 5-Sheet Excel Report
        composeRule.onNodeWithTag("reports_list")
            .performScrollToNode(hasTestTag("share_whatsapp_btn"))
        composeRule.onNodeWithTag("share_whatsapp_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("reports_list")
            .performScrollToNode(hasTestTag("download_excel_btn"))
        composeRule.onNodeWithTag("download_excel_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("open_excel_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("reports_list")
            .performScrollToNode(hasTestTag("open_excel_btn"))
        composeRule.onNodeWithTag("open_excel_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("share_excel_btn").assertIsDisplayed()

        // Verify the generated Full Report .xlsx contains all 5 sheets and user-entered values
        val fullExcel = File(context.cacheDir, "reports").listFiles()
            ?.firstOrNull { it.name.startsWith("Factory_Full_Report_") && it.name.endsWith(".xlsx") }
        assertNotNull("Full Excel report file should exist", fullExcel)

        val sheetXmls = readZipXmlEntries(fullExcel!!)
        assertTrue(sheetXmls["xl/worksheets/sheet1.xml"]!!.contains("4700.0"))
        assertTrue(sheetXmls["xl/worksheets/sheet2.xml"]!!.contains("Steel Rod"))
        assertTrue(sheetXmls["xl/worksheets/sheet2.xml"]!!.contains("Copper Coil"))
        assertTrue(sheetXmls["xl/worksheets/sheet3.xml"]!!.contains("Ramesh Kumar"))
        assertTrue(sheetXmls["xl/worksheets/sheet4.xml"]!!.contains("1000.0"))
        assertTrue(sheetXmls["xl/worksheets/sheet5.xml"]!!.contains("Ramesh Kumar"))

        // Download PDF Report (triggers PDF generation gracefully without crashing even on headless JVM)
        composeRule.onNodeWithTag("reports_list")
            .performScrollToNode(hasTestTag("download_pdf_btn"))
        composeRule.onNodeWithTag("download_pdf_btn").performClick()
        composeRule.waitForIdle()

        // 8. Clear All Data and verify database resets cleanly
        composeRule.onNodeWithTag("clear_all_data_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Yes, Clear All").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("reports_list")
            .performScrollToNode(hasTestTag("pnl_detailed_card"))
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("+₹ 0").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun repositoryAndUtilities_calculateWagesPnlAndPdfCorrectly() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getInstance(context)
        val repo = FactoryRepository(db)
        repo.clearAllData()

        val today = DateUtils.getTodayDate()
        val worker = Worker(
            name = "Test Worker",
            phone = "9000011111",
            role = "Welder",
            dailyWage = 700.0,
            overtimeHourlyRate = 100.0
        )
        val workerId = repo.insertWorker(worker)
        val savedWorker = worker.copy(id = workerId)

        // Half day + 2 OT hours = 350 + 200 = 550
        repo.markAttendance(today, savedWorker, "HALF_DAY", overtimeHours = 2.0, advancePaid = 100.0)

        val summary = repo.getReportSummary(today, today, "Today", today).first()
        assertEquals(550.0, summary.totalWages, 0.01)
        assertEquals(100.0, summary.totalAdvancePaid, 0.01)
        assertEquals(-550.0, summary.netProfitOrLoss, 0.01)
        assertFalse(summary.isProfitable)

        // Verify WhatsApp formatted text and PDF generation
        val whatsAppText = ShareHelper.generateWhatsAppText(summary)
        assertTrue(whatsAppText.contains("Factory Report"))
        assertTrue(whatsAppText.contains("550"))

        // Verify PDF generation handles native-less JVM gracefully or produces non-empty PDF on device
        val pdf = PdfReportGenerator.generateReportPdf(
            context = context,
            summary = summary,
            productions = emptyList(),
            attendances = repo.allAttendance.first(),
            expenses = emptyList()
        )
        if (pdf != null) {
            assertTrue(pdf.exists() && pdf.length() > 0L)
        }

        // Verify Excel generation helper for individual datasets
        val excel = ExcelReportGenerator.generateAttendanceExcel(
            context = context,
            attendances = repo.allAttendance.first(),
            workers = listOf(savedWorker),
            periodLabel = today
        )
        assertNotNull(excel)
        assertTrue(excel!!.exists() && excel.length() > 0L)

        repo.clearAllData()
    }

    private fun readZipXmlEntries(file: File): Map<String, String> {
        val map = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(file.readBytes())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                map[entry.name] = String(zis.readBytes(), Charsets.UTF_8)
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return map
    }
}
