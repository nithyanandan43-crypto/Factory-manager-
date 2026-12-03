package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.AttendanceRecord
import com.example.data.model.DateFilterType
import com.example.data.model.ExpenseRecord
import com.example.data.model.ProductionRecord
import com.example.data.model.ReportSummary
import com.example.data.model.Worker
import com.example.data.repository.FactoryRepository
import android.content.Context
import android.net.Uri
import com.example.util.DateUtils
import com.example.util.ExcelReportGenerator
import com.example.util.PdfReportGenerator
import com.example.util.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ScreenTab {
    DASHBOARD,
    PRODUCTION,
    ATTENDANCE,
    EXPENSES,
    REPORTS
}

@OptIn(ExperimentalCoroutinesApi::class)
class FactoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: FactoryRepository

    private val _currentTab = MutableStateFlow(ScreenTab.DASHBOARD)
    val currentTab: StateFlow<ScreenTab> = _currentTab.asStateFlow()

    private val _selectedDate = MutableStateFlow(DateUtils.getTodayDate())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _reportFilter = MutableStateFlow(DateFilterType.THIS_MONTH)
    val reportFilter: StateFlow<DateFilterType> = _reportFilter.asStateFlow()

    private val _lastGeneratedPdf = MutableStateFlow<File?>(null)
    val lastGeneratedPdf: StateFlow<File?> = _lastGeneratedPdf.asStateFlow()

    private val _isGeneratingPdf = MutableStateFlow(false)
    val isGeneratingPdf: StateFlow<Boolean> = _isGeneratingPdf.asStateFlow()

    private val _lastGeneratedExcel = MutableStateFlow<File?>(null)
    val lastGeneratedExcel: StateFlow<File?> = _lastGeneratedExcel.asStateFlow()

    private val _isGeneratingExcel = MutableStateFlow(false)
    val isGeneratingExcel: StateFlow<Boolean> = _isGeneratingExcel.asStateFlow()

    private val _excelStatusMessage = MutableStateFlow<String?>(null)
    val excelStatusMessage: StateFlow<String?> = _excelStatusMessage.asStateFlow()

    init {
        val database = AppDatabase.getInstance(application)
        repository = FactoryRepository(database)

        // Automatically purge any previous sample data so only real user-entered data remains
        viewModelScope.launch {
            repository.purgeSampleData()
        }
    }

    // Keep StateFlows active eagerly so data is never dropped or reset to emptyList
    val productions: StateFlow<List<ProductionRecord>> = repository.allProductions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val workers: StateFlow<List<Worker>> = repository.allWorkers
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val attendances: StateFlow<List<AttendanceRecord>> = repository.allAttendance
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val expenses: StateFlow<List<ExpenseRecord>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Filtered Report Summary
    val reportSummary: StateFlow<ReportSummary> = _reportFilter.flatMapLatest { filter ->
        val (start, end, title, rangeText) = getFilterDateRange(filter)
        repository.getReportSummary(start, end, title, rangeText)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        ReportSummary(
            title = "Monthly Report",
            dateRangeText = "-",
            totalProductionValue = 0.0,
            totalProductionCount = 0,
            totalUnitsProduced = 0.0,
            totalWages = 0.0,
            totalAdvancePaid = 0.0,
            totalOtherExpenses = 0.0,
            totalOverallCost = 0.0,
            netProfitOrLoss = 0.0,
            profitMarginPercent = 0.0,
            isProfitable = true,
            expenseCategoryBreakdown = emptyMap(),
            productionItemBreakdown = emptyMap()
        )
    )

    private fun getFilterDateRange(filter: DateFilterType): Quadruple<String, String, String, String> {
        return when (filter) {
            DateFilterType.TODAY -> {
                val today = DateUtils.getTodayDate()
                Quadruple(today, today, "Today's Report", DateUtils.getDisplayDateWithDay(today))
            }
            DateFilterType.THIS_WEEK -> {
                val s = DateUtils.getStartOfWeek()
                val e = DateUtils.getEndOfWeek()
                Quadruple(s, e, "Weekly Report", "${DateUtils.getFormattedDate(s)} - ${DateUtils.getFormattedDate(e)}")
            }
            DateFilterType.THIS_MONTH -> {
                val s = DateUtils.getStartOfMonth()
                val e = DateUtils.getEndOfMonth()
                Quadruple(s, e, "Monthly Report", "${DateUtils.getCurrentMonthName()} (${DateUtils.getFormattedDate(s)} - ${DateUtils.getFormattedDate(e)})")
            }
            DateFilterType.LAST_MONTH -> {
                val s = DateUtils.getStartOfLastMonth()
                val e = DateUtils.getEndOfLastMonth()
                Quadruple(s, e, "Last Month Report", "${DateUtils.getFormattedDate(s)} - ${DateUtils.getFormattedDate(e)}")
            }
            DateFilterType.ALL_TIME -> {
                Quadruple("", "", "All Time Report", "All Time")
            }
        }
    }

    fun setTab(tab: ScreenTab) {
        _currentTab.value = tab
        _excelStatusMessage.value = null
    }

    fun setSelectedDate(date: String) {
        _selectedDate.value = date
    }

    fun setReportFilter(filter: DateFilterType) {
        _reportFilter.value = filter
    }

    // Clear all user data completely
    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _lastGeneratedPdf.value = null
            _lastGeneratedExcel.value = null
            _excelStatusMessage.value = null
        }
    }

    fun clearExcelStatus() {
        _excelStatusMessage.value = null
    }

    // Production Actions
    fun addProduction(
        itemName: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        batchNumber: String,
        notes: String,
        date: String
    ) {
        viewModelScope.launch {
            val total = quantity * unitPrice
            val finalDate = date.ifBlank { DateUtils.getTodayDate() }
            val record = ProductionRecord(
                date = finalDate,
                itemName = itemName.trim(),
                quantity = quantity,
                unit = unit.ifBlank { "Pieces" },
                unitPrice = unitPrice,
                totalValue = total,
                batchNumber = batchNumber.trim(),
                notes = notes.trim()
            )
            repository.insertProduction(record)
        }
    }

    fun deleteProduction(id: Long) {
        viewModelScope.launch {
            repository.deleteProduction(id)
        }
    }

    // Worker Actions
    fun addWorker(
        name: String,
        phone: String,
        role: String,
        dailyWage: Double,
        overtimeHourlyRate: Double
    ) {
        viewModelScope.launch {
            val worker = Worker(
                name = name.trim(),
                phone = phone.trim(),
                role = role.trim(),
                dailyWage = dailyWage,
                overtimeHourlyRate = overtimeHourlyRate
            )
            repository.insertWorker(worker)
        }
    }

    fun deleteWorker(id: Long) {
        viewModelScope.launch {
            repository.deleteWorker(id)
        }
    }

    // Attendance Actions
    fun markAttendance(
        worker: Worker,
        date: String,
        status: String,
        overtimeHours: Double,
        advancePaid: Double,
        notes: String
    ) {
        viewModelScope.launch {
            val finalDate = date.ifBlank { _selectedDate.value.ifBlank { DateUtils.getTodayDate() } }
            repository.markAttendance(
                date = finalDate,
                worker = worker,
                status = status,
                overtimeHours = overtimeHours,
                advancePaid = advancePaid,
                notes = notes
            )
        }
    }

    fun deleteAttendance(id: Long) {
        viewModelScope.launch {
            repository.deleteAttendance(id)
        }
    }

    // Expense Actions
    fun addExpense(
        category: String,
        amount: Double,
        paidTo: String,
        paymentMode: String,
        notes: String,
        date: String
    ) {
        viewModelScope.launch {
            val finalDate = date.ifBlank { DateUtils.getTodayDate() }
            val record = ExpenseRecord(
                date = finalDate,
                category = category.trim(),
                amount = amount,
                paidTo = paidTo.trim(),
                paymentMode = paymentMode.ifBlank { "CASH" },
                notes = notes.trim()
            )
            repository.insertExpense(record)
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpense(id)
        }
    }

    private data class FilteredReportData(
        val summary: ReportSummary,
        val productions: List<ProductionRecord>,
        val attendances: List<AttendanceRecord>,
        val expenses: List<ExpenseRecord>,
        val workers: List<Worker>
    )

    private fun getFilteredDataForReport(): FilteredReportData {
        val summary = reportSummary.value
        val filter = _reportFilter.value
        val (startDate, endDate, _, _) = getFilterDateRange(filter)

        val allProds = productions.value
        val allAtts = attendances.value
        val allExps = expenses.value

        val filteredProds = if (startDate.isBlank() || endDate.isBlank()) {
            allProds
        } else {
            allProds.filter { it.date in startDate..endDate }
        }

        val filteredAtts = if (startDate.isBlank() || endDate.isBlank()) {
            allAtts
        } else {
            allAtts.filter { it.date in startDate..endDate }
        }

        val filteredExps = if (startDate.isBlank() || endDate.isBlank()) {
            allExps
        } else {
            allExps.filter { it.date in startDate..endDate }
        }

        return FilteredReportData(
            summary = summary,
            productions = filteredProds,
            attendances = filteredAtts,
            expenses = filteredExps,
            workers = workers.value
        )
    }

    // PDF & WhatsApp Share Actions
    fun generatePdfDocument(context: Context): File? {
        val data = getFilteredDataForReport()
        val pdfFile = PdfReportGenerator.generateReportPdf(
            context = context,
            summary = data.summary,
            productions = data.productions,
            attendances = data.attendances,
            expenses = data.expenses
        )
        _lastGeneratedPdf.value = pdfFile
        return pdfFile
    }

    fun shareViaWhatsApp(context: Context) {
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            val pdf = withContext(Dispatchers.IO) { generatePdfDocument(context) }
            _isGeneratingPdf.value = false
            ShareHelper.shareReportViaWhatsApp(context, reportSummary.value, pdf)
        }
    }

    fun downloadPdfReport(context: Context) {
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            val pdf = withContext(Dispatchers.IO) { generatePdfDocument(context) }
            _isGeneratingPdf.value = false
            if (pdf != null) {
                ShareHelper.savePdfToDownloads(context, pdf)
                ShareHelper.openPdfFile(context, pdf)
            }
        }
    }

    // Excel (.xlsx) Export & Download Actions
    fun downloadFullExcelReport(context: Context) {
        viewModelScope.launch {
            _isGeneratingExcel.value = true
            val data = getFilteredDataForReport()
            val result = withContext(Dispatchers.IO) {
                val excelFile = ExcelReportGenerator.generateFullReportExcel(
                    context = context,
                    summary = data.summary,
                    productions = data.productions,
                    attendances = data.attendances,
                    expenses = data.expenses,
                    workers = data.workers
                )
                val savedPath = excelFile?.let { ShareHelper.saveExcelToDownloads(context, it) }
                excelFile to savedPath
            }
            _isGeneratingExcel.value = false
            val (excelFile, savedPath) = result
            if (excelFile != null) {
                _lastGeneratedExcel.value = excelFile
                _excelStatusMessage.value = buildSavedMessage(excelFile.name, savedPath)
            } else {
                _excelStatusMessage.value = "Failed to generate Excel file"
            }
        }
    }

    fun saveFullExcelToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isGeneratingExcel.value = true
            val data = getFilteredDataForReport()
            val result = withContext(Dispatchers.IO) {
                val excelFile = ExcelReportGenerator.generateFullReportExcel(
                    context = context,
                    summary = data.summary,
                    productions = data.productions,
                    attendances = data.attendances,
                    expenses = data.expenses,
                    workers = data.workers
                )
                val ok = excelFile != null && ShareHelper.saveFileToUri(context, excelFile, uri)
                excelFile to ok
            }
            _isGeneratingExcel.value = false
            val (excelFile, ok) = result
            if (ok && excelFile != null) {
                _lastGeneratedExcel.value = excelFile
                _excelStatusMessage.value = "Excel file saved to selected folder!"
            } else {
                _excelStatusMessage.value = "Could not save Excel file"
            }
        }
    }

    fun exportProductionExcel(context: Context, records: List<ProductionRecord>, periodLabel: String) {
        val originTab = _currentTab.value
        viewModelScope.launch {
            _isGeneratingExcel.value = true
            val result = withContext(Dispatchers.IO) {
                val file = ExcelReportGenerator.generateProductionExcel(context, records, periodLabel)
                val savedPath = file?.let { ShareHelper.saveExcelToDownloads(context, it) }
                file to savedPath
            }
            _isGeneratingExcel.value = false
            val (file, savedPath) = result
            if (file != null) {
                _lastGeneratedExcel.value = file
                if (_currentTab.value == originTab) {
                    _excelStatusMessage.value = buildSavedMessage(file.name, savedPath)
                }
            }
        }
    }

    fun exportAttendanceExcel(context: Context, records: List<AttendanceRecord>, periodLabel: String) {
        val originTab = _currentTab.value
        viewModelScope.launch {
            _isGeneratingExcel.value = true
            val workerList = workers.value
            val result = withContext(Dispatchers.IO) {
                val file = ExcelReportGenerator.generateAttendanceExcel(context, records, workerList, periodLabel)
                val savedPath = file?.let { ShareHelper.saveExcelToDownloads(context, it) }
                file to savedPath
            }
            _isGeneratingExcel.value = false
            val (file, savedPath) = result
            if (file != null) {
                _lastGeneratedExcel.value = file
                if (_currentTab.value == originTab) {
                    _excelStatusMessage.value = buildSavedMessage(file.name, savedPath)
                }
            }
        }
    }

    fun exportExpensesExcel(context: Context, records: List<ExpenseRecord>, periodLabel: String) {
        val originTab = _currentTab.value
        viewModelScope.launch {
            _isGeneratingExcel.value = true
            val result = withContext(Dispatchers.IO) {
                val file = ExcelReportGenerator.generateExpensesExcel(context, records, periodLabel)
                val savedPath = file?.let { ShareHelper.saveExcelToDownloads(context, it) }
                file to savedPath
            }
            _isGeneratingExcel.value = false
            val (file, savedPath) = result
            if (file != null) {
                _lastGeneratedExcel.value = file
                if (_currentTab.value == originTab) {
                    _excelStatusMessage.value = buildSavedMessage(file.name, savedPath)
                }
            }
        }
    }

    fun shareLastExcel(context: Context) {
        val file = _lastGeneratedExcel.value ?: return
        ShareHelper.shareExcelFile(context, file)
    }

    fun openLastExcel(context: Context) {
        val file = _lastGeneratedExcel.value ?: return
        ShareHelper.openExcelFile(context, file)
    }

    private fun buildSavedMessage(fileName: String, savedPath: String?): String {
        return if (savedPath != null) {
            "Excel downloaded: $savedPath"
        } else {
            "Excel created: $fileName"
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
