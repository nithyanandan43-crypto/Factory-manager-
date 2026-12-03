package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.ProductionRecord
import com.example.data.model.ReportSummary
import com.example.ui.ScreenTab
import com.example.ui.components.MetricStatCard
import com.example.ui.theme.FactoryAmber
import com.example.ui.theme.FactoryAmberLight
import com.example.ui.theme.LossRed
import com.example.ui.theme.LossRedLight
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenLight
import com.example.ui.theme.SteelBlue
import com.example.ui.theme.SteelBlueLight
import com.example.util.DateUtils
import java.util.Locale

@Composable
fun DashboardScreen(
    summary: ReportSummary,
    productions: List<ProductionRecord>,
    attendances: List<AttendanceRecord>,
    expenses: List<ExpenseRecord>,
    onNavigateTab: (ScreenTab) -> Unit,
    onQuickAddProduction: () -> Unit,
    onQuickMarkAttendance: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onShareReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = DateUtils.getTodayDate()
    var statsMode by remember { mutableStateOf("ALL") } // "ALL" or "TODAY"

    val todayProds = productions.filter { it.date == today }
    val todayAtts = attendances.filter { it.date == today }
    val todayExps = expenses.filter { it.date == today }

    val displayProdValue = if (statsMode == "ALL") productions.sumOf { it.totalValue } else todayProds.sumOf { it.totalValue }
    val displayWages = if (statsMode == "ALL") attendances.sumOf { it.wageCalculated } else todayAtts.sumOf { it.wageCalculated }
    val displayExpTotal = if (statsMode == "ALL") expenses.sumOf { it.amount } else todayExps.sumOf { it.amount }
    val displayProdCount = if (statsMode == "ALL") productions.size else todayProds.size
    val displayAttCount = if (statsMode == "ALL") attendances.size else todayAtts.size
    val displayExpCount = if (statsMode == "ALL") expenses.size else todayExps.size

    val hasAnyUserData = productions.isNotEmpty() || attendances.isNotEmpty() || expenses.isNotEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("dashboard_list"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            // Date & Status Banner
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFF1F5F9),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today: ${DateUtils.getDisplayDateWithDay(today)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF334155)
                        )
                    )
                    Text(
                        text = if (hasAnyUserData) {
                            "${productions.size} prods • ${attendances.size} att"
                        } else {
                            "Clean DB"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (hasAnyUserData) SteelBlue else Color(0xFF64748B),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        // Grand Profit & Loss Highlight Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pnl_overview_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (summary.isProfitable) Color(0xFF0F2E23) else Color(0xFF2E1111)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Monthly Net Profit / Loss",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 13.sp
                                )
                            )
                            Text(
                                text = summary.dateRangeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color(0xFF94A3B8)
                                )
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (summary.isProfitable) ProfitGreen else LossRed
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (summary.isProfitable) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (summary.isProfitable) "PROFIT" else "LOSS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = (if (summary.isProfitable) "+₹ " else "-₹ ") +
                                String.format(Locale.getDefault(), "%,.0f", Math.abs(summary.netProfitOrLoss)),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = if (summary.isProfitable) Color(0xFF34D399) else Color(0xFFF87171)
                        )
                    )

                    Text(
                        text = "Profit Margin: ${String.format(Locale.US, "%.1f", summary.profitMarginPercent)}%",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Progress Comparison
                    val totalRev = summary.totalProductionValue
                    val totalCost = summary.totalOverallCost
                    val maxVal = maxOf(totalRev, totalCost, 1.0)
                    val progressFraction = (totalCost / maxVal).coerceIn(0.0, 1.0).toFloat()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Revenue: ₹${String.format(Locale.getDefault(), "%,.0f", totalRev)}",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF93C5FD))
                        )
                        Text(
                            text = "Cost: ₹${String.format(Locale.getDefault(), "%,.0f", totalCost)}",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFFCA5A5))
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Color(0xFFEF4444),
                        trackColor = Color(0xFF3B82F6)
                    )
                }
            }
        }

        // Period Switcher & 3 Metric Stats
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (statsMode == "ALL") "All Recorded Data" else "Today's Highlights",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                )

                // Toggle Pills
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFE2E8F0)
                ) {
                    Row(modifier = Modifier.padding(2.dp)) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (statsMode == "ALL") SteelBlue else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { statsMode = "ALL" }
                        ) {
                            Text(
                                text = "All",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (statsMode == "ALL") Color.White else Color(0xFF475569),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (statsMode == "TODAY") SteelBlue else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { statsMode = "TODAY" }
                        ) {
                            Text(
                                text = "Today",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (statsMode == "TODAY") Color.White else Color(0xFF475569),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    title = "Production",
                    value = "₹" + String.format(Locale.getDefault(), "%,.0f", displayProdValue),
                    subtitle = "$displayProdCount items",
                    icon = Icons.Default.Factory,
                    accentColor = SteelBlue,
                    bgColor = SteelBlueLight,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(ScreenTab.PRODUCTION) }
                )

                MetricStatCard(
                    title = "Wages",
                    value = "₹" + String.format(Locale.getDefault(), "%,.0f", displayWages),
                    subtitle = "$displayAttCount records",
                    icon = Icons.Default.Engineering,
                    accentColor = FactoryAmber,
                    bgColor = FactoryAmberLight,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(ScreenTab.ATTENDANCE) }
                )

                MetricStatCard(
                    title = "Expenses",
                    value = "₹" + String.format(Locale.getDefault(), "%,.0f", displayExpTotal),
                    subtitle = "$displayExpCount bills",
                    icon = Icons.Default.Payments,
                    accentColor = LossRed,
                    bgColor = LossRedLight,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(ScreenTab.EXPENSES) }
                )
            }
        }

        // Quick Action Buttons
        item {
            Text(
                text = "Quick Actions",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onQuickAddProduction,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_production_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = SteelBlue),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Production", fontSize = 12.sp)
                }

                Button(
                    onClick = onQuickMarkAttendance,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_mark_attendance_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = FactoryAmber),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Engineering, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Attendance", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onQuickAddExpense,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_expense_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = LossRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Expense", fontSize = 12.sp)
                }

                Button(
                    onClick = onShareReport,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_share_report_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "WhatsApp", fontSize = 12.sp)
                }
            }
        }

        // Recent Production Entries Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Production",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                )
                if (productions.isNotEmpty()) {
                    Text(
                        text = "View All >",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = SteelBlue,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.clickable { onNavigateTab(ScreenTab.PRODUCTION) }
                    )
                }
            }
        }

        val recentProds = productions.take(6)
        if (recentProds.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No production records yet",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF64748B)
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap 'Production' button above to add your first entry",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
                        )
                    }
                }
            }
        } else {
            items(recentProds) { prod ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prod.itemName,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${prod.date} • ${prod.quantity} ${prod.unit} @ ₹${prod.unitPrice}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color(0xFF64748B),
                                    fontSize = 11.sp
                                )
                            )
                        }

                        Text(
                            text = "₹" + String.format(Locale.getDefault(), "%,.0f", prod.totalValue),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = SteelBlue
                            )
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
