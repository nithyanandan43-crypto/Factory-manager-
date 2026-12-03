package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.ProductionRecord
import com.example.data.model.ReportSummary
import com.example.data.model.Worker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

class FactoryRepository(private val database: AppDatabase) {
    private val productionDao = database.productionDao()
    private val workerDao = database.workerDao()
    private val attendanceDao = database.attendanceDao()
    private val expenseDao = database.expenseDao()

    val allProductions: Flow<List<ProductionRecord>> = productionDao.getAllProductions()
    val allWorkers: Flow<List<Worker>> = workerDao.getAllWorkers()
    val activeWorkers: Flow<List<Worker>> = workerDao.getActiveWorkers()
    val allAttendance: Flow<List<AttendanceRecord>> = attendanceDao.getAllAttendance()
    val allExpenses: Flow<List<ExpenseRecord>> = expenseDao.getAllExpenses()

    // Production operations
    fun getProductionsByDate(date: String): Flow<List<ProductionRecord>> =
        productionDao.getProductionsByDate(date)

    suspend fun insertProduction(record: ProductionRecord) =
        productionDao.insertProduction(record)

    suspend fun updateProduction(record: ProductionRecord) =
        productionDao.updateProduction(record)

    suspend fun deleteProduction(id: Long) =
        productionDao.deleteById(id)

    // Worker operations
    suspend fun insertWorker(worker: Worker) =
        workerDao.insertWorker(worker)

    suspend fun updateWorker(worker: Worker) =
        workerDao.updateWorker(worker)

    suspend fun deleteWorker(id: Long) =
        workerDao.deleteById(id)

    // Attendance operations
    fun getAttendanceByDate(date: String): Flow<List<AttendanceRecord>> =
        attendanceDao.getAttendanceByDate(date)

    suspend fun markAttendance(
        date: String,
        worker: Worker,
        status: String,
        overtimeHours: Double = 0.0,
        advancePaid: Double = 0.0,
        notes: String = ""
    ) {
        val baseWage = when (status) {
            "PRESENT" -> worker.dailyWage
            "HALF_DAY" -> worker.dailyWage * 0.5
            else -> 0.0
        }
        val otWage = overtimeHours * worker.overtimeHourlyRate
        val totalWage = baseWage + otWage

        attendanceDao.deleteByDateAndWorker(date, worker.id)
        attendanceDao.insertAttendance(
            AttendanceRecord(
                date = date,
                workerId = worker.id,
                workerName = worker.name,
                status = status,
                overtimeHours = overtimeHours,
                wageCalculated = totalWage,
                advancePaid = advancePaid,
                notes = notes
            )
        )
    }

    suspend fun deleteAttendance(id: Long) =
        attendanceDao.deleteById(id)

    // Expense operations
    fun getExpensesByDate(date: String): Flow<List<ExpenseRecord>> =
        expenseDao.getExpensesByDate(date)

    suspend fun insertExpense(record: ExpenseRecord) =
        expenseDao.insertExpense(record)

    suspend fun updateExpense(record: ExpenseRecord) =
        expenseDao.updateExpense(record)

    suspend fun deleteExpense(id: Long) =
        expenseDao.deleteById(id)

    // Clear all data (wipes everything completely)
    suspend fun clearAllData() {
        productionDao.deleteAll()
        workerDao.deleteAll()
        attendanceDao.deleteAll()
        expenseDao.deleteAll()
    }

    // Purge any pre-seeded sample data so only real user data remains
    suspend fun purgeSampleData() {
        val samplePhones = setOf("9876543210", "9845123456", "9900112233", "9448123789")
        val sampleBatches = setOf("B-104", "P-202", "B-103", "AL-55", "P-201", "SB-89")

        // Find sample workers and remove them + their attendance
        val currentWorkers = workerDao.getAllWorkers().first()
        val sampleWorkerIds = mutableSetOf<Long>()
        for (w in currentWorkers) {
            if (samplePhones.contains(w.phone) || w.name.contains("Raju M.") || w.name.contains("Manjunath K.") || w.name.contains("Suresh Gowda") || w.name.contains("Basavaraj")) {
                sampleWorkerIds.add(w.id)
                workerDao.deleteById(w.id)
            }
        }

        val currentAtts = attendanceDao.getAllAttendance().first()
        for (att in currentAtts) {
            if (sampleWorkerIds.contains(att.workerId)) {
                attendanceDao.deleteById(att.id)
            }
        }

        val currentProds = productionDao.getAllProductions().first()
        for (p in currentProds) {
            if (sampleBatches.contains(p.batchNumber)) {
                productionDao.deleteById(p.id)
            }
        }
    }

    // Report computation for any date range
    fun getReportSummary(startDate: String, endDate: String, title: String, dateRangeText: String): Flow<ReportSummary> {
        val productionsFlow = if (startDate.isEmpty() || endDate.isEmpty()) {
            productionDao.getAllProductions()
        } else {
            productionDao.getProductionsBetweenDates(startDate, endDate)
        }

        val attendanceFlow = if (startDate.isEmpty() || endDate.isEmpty()) {
            attendanceDao.getAllAttendance()
        } else {
            attendanceDao.getAttendanceBetweenDates(startDate, endDate)
        }

        val expensesFlow = if (startDate.isEmpty() || endDate.isEmpty()) {
            expenseDao.getAllExpenses()
        } else {
            expenseDao.getExpensesBetweenDates(startDate, endDate)
        }

        return combine(productionsFlow, attendanceFlow, expensesFlow) { prods, atts, exps ->
            val totalProductionValue = prods.sumOf { it.totalValue }
            val totalUnitsProduced = prods.sumOf { it.quantity }
            val totalWages = atts.sumOf { it.wageCalculated }
            val totalAdvance = atts.sumOf { it.advancePaid }
            val totalExpenses = exps.sumOf { it.amount }
            val totalOverallCost = totalWages + totalExpenses
            val netProfitLoss = totalProductionValue - totalOverallCost
            val margin = if (totalProductionValue > 0) (netProfitLoss / totalProductionValue) * 100.0 else 0.0

            val expenseCategoryMap = mutableMapOf<String, Double>()
            for (exp in exps) {
                val current = expenseCategoryMap[exp.category] ?: 0.0
                expenseCategoryMap[exp.category] = current + exp.amount
            }

            val prodMap = mutableMapOf<String, Double>()
            for (p in prods) {
                val current = prodMap[p.itemName] ?: 0.0
                prodMap[p.itemName] = current + p.totalValue
            }

            ReportSummary(
                title = title,
                dateRangeText = dateRangeText,
                totalProductionValue = totalProductionValue,
                totalProductionCount = prods.size,
                totalUnitsProduced = totalUnitsProduced,
                totalWages = totalWages,
                totalAdvancePaid = totalAdvance,
                totalOtherExpenses = totalExpenses,
                totalOverallCost = totalOverallCost,
                netProfitOrLoss = netProfitLoss,
                profitMarginPercent = margin,
                isProfitable = netProfitLoss >= 0,
                expenseCategoryBreakdown = expenseCategoryMap,
                productionItemBreakdown = prodMap
            )
        }
    }
}
