package com.example.data.model

data class ReportSummary(
    val title: String,
    val dateRangeText: String,
    val totalProductionValue: Double,
    val totalProductionCount: Int,
    val totalUnitsProduced: Double,
    val totalWages: Double,
    val totalAdvancePaid: Double,
    val totalOtherExpenses: Double,
    val totalOverallCost: Double, // totalWages + totalOtherExpenses
    val netProfitOrLoss: Double, // totalProductionValue - totalOverallCost
    val profitMarginPercent: Double,
    val isProfitable: Boolean,
    val expenseCategoryBreakdown: Map<String, Double>,
    val productionItemBreakdown: Map<String, Double>
)

enum class DateFilterType {
    TODAY,
    THIS_WEEK,
    THIS_MONTH,
    LAST_MONTH,
    ALL_TIME
}
