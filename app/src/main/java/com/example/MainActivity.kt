package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.FactoryViewModel
import com.example.ui.ScreenTab
import com.example.ui.components.FactoryBottomNavigation
import com.example.ui.components.FactoryTopAppBar
import com.example.ui.screens.AddExpenseDialog
import com.example.ui.screens.AddProductionDialog
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.ProductionScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.ShareHelper

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                FactoryApp()
            }
        }
    }
}

@Composable
fun FactoryApp(factoryViewModel: FactoryViewModel = viewModel()) {
    val context = LocalContext.current

    val currentTab by factoryViewModel.currentTab.collectAsStateWithLifecycle()
    val selectedDate by factoryViewModel.selectedDate.collectAsStateWithLifecycle()
    val reportFilter by factoryViewModel.reportFilter.collectAsStateWithLifecycle()

    val productions by factoryViewModel.productions.collectAsStateWithLifecycle()
    val workers by factoryViewModel.workers.collectAsStateWithLifecycle()
    val attendances by factoryViewModel.attendances.collectAsStateWithLifecycle()
    val expenses by factoryViewModel.expenses.collectAsStateWithLifecycle()
    val reportSummary by factoryViewModel.reportSummary.collectAsStateWithLifecycle()
    val lastPdfFile by factoryViewModel.lastGeneratedPdf.collectAsStateWithLifecycle()
    val isGeneratingPdf by factoryViewModel.isGeneratingPdf.collectAsStateWithLifecycle()
    val lastExcelFile by factoryViewModel.lastGeneratedExcel.collectAsStateWithLifecycle()
    val isGeneratingExcel by factoryViewModel.isGeneratingExcel.collectAsStateWithLifecycle()
    val excelStatusMessage by factoryViewModel.excelStatusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(currentTab) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    LaunchedEffect(excelStatusMessage) {
        val msg = excelStatusMessage ?: return@LaunchedEffect
        val actionLabel = if (lastExcelFile != null) "Open" else null
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            factoryViewModel.openLastExcel(context)
        }
        factoryViewModel.clearExcelStatus()
    }

    var showQuickAddProdDialog by remember { mutableStateOf(false) }
    var showQuickAddExpenseDialog by remember { mutableStateOf(false) }

    val appTitle = "Factory Manager"
    val appSubtitle = when (currentTab) {
        ScreenTab.DASHBOARD -> "Dashboard & Overview"
        ScreenTab.PRODUCTION -> "Daily Production Entry"
        ScreenTab.ATTENDANCE -> "Attendance & Daily Wages"
        ScreenTab.EXPENSES -> "Daily Factory Expenses"
        ScreenTab.REPORTS -> "Cost Reports & Profit/Loss"
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            FactoryTopAppBar(
                title = appTitle,
                subtitle = appSubtitle,
                onClearData = { factoryViewModel.clearAllData() }
            )
        },
        bottomBar = {
            FactoryBottomNavigation(
                currentTab = currentTab,
                onTabSelected = { factoryViewModel.setTab(it) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentTab,
                label = "tab_transition"
            ) { tab ->
                when (tab) {
                    ScreenTab.DASHBOARD -> DashboardScreen(
                        summary = reportSummary,
                        productions = productions,
                        attendances = attendances,
                        expenses = expenses,
                        onNavigateTab = { factoryViewModel.setTab(it) },
                        onQuickAddProduction = { showQuickAddProdDialog = true },
                        onQuickMarkAttendance = { factoryViewModel.setTab(ScreenTab.ATTENDANCE) },
                        onQuickAddExpense = { showQuickAddExpenseDialog = true },
                        onShareReport = { factoryViewModel.shareViaWhatsApp(context) }
                    )

                    ScreenTab.PRODUCTION -> ProductionScreen(
                        productions = productions,
                        onAddProduction = { name, qty, unit, price, batch, notes, date ->
                            factoryViewModel.addProduction(name, qty, unit, price, batch, notes, date)
                        },
                        onDeleteProduction = { factoryViewModel.deleteProduction(it) },
                        onExportExcel = { records, label ->
                            factoryViewModel.exportProductionExcel(context, records, label)
                        }
                    )

                    ScreenTab.ATTENDANCE -> AttendanceScreen(
                        workers = workers,
                        attendances = attendances,
                        selectedDate = selectedDate,
                        onSelectDate = { factoryViewModel.setSelectedDate(it) },
                        onMarkAttendance = { worker, date, status, ot, adv, notes ->
                            factoryViewModel.markAttendance(worker, date, status, ot, adv, notes)
                        },
                        onAddWorker = { name, phone, role, wage, otRate ->
                            factoryViewModel.addWorker(name, phone, role, wage, otRate)
                        },
                        onDeleteWorker = { factoryViewModel.deleteWorker(it) },
                        onExportExcel = { records, label ->
                            factoryViewModel.exportAttendanceExcel(context, records, label)
                        }
                    )

                    ScreenTab.EXPENSES -> ExpensesScreen(
                        expenses = expenses,
                        onAddExpense = { category, amount, paidTo, mode, notes, date ->
                            factoryViewModel.addExpense(category, amount, paidTo, mode, notes, date)
                        },
                        onDeleteExpense = { factoryViewModel.deleteExpense(it) },
                        onExportExcel = { records, label ->
                            factoryViewModel.exportExpensesExcel(context, records, label)
                        }
                    )

                    ScreenTab.REPORTS -> ReportsScreen(
                        summary = reportSummary,
                        selectedFilter = reportFilter,
                        isGeneratingPdf = isGeneratingPdf,
                        lastPdfFile = lastPdfFile,
                        isGeneratingExcel = isGeneratingExcel,
                        lastExcelFile = lastExcelFile,
                        onFilterChange = { factoryViewModel.setReportFilter(it) },
                        onDownloadPdf = { factoryViewModel.downloadPdfReport(context) },
                        onShareWhatsApp = { factoryViewModel.shareViaWhatsApp(context) },
                        onViewPdf = {
                            lastPdfFile?.let { ShareHelper.openPdfFile(context, it) }
                        },
                        onDownloadExcel = { factoryViewModel.downloadFullExcelReport(context) },
                        onSaveExcelAs = { uri -> factoryViewModel.saveFullExcelToUri(context, uri) },
                        onOpenExcel = { factoryViewModel.openLastExcel(context) },
                        onShareExcel = { factoryViewModel.shareLastExcel(context) }
                    )
                }
            }
        }
    }

    // Quick Action Dialogs accessible from Dashboard
    if (showQuickAddProdDialog) {
        AddProductionDialog(
            onDismiss = { showQuickAddProdDialog = false },
            onSave = { name, qty, unit, price, batch, notes, date ->
                factoryViewModel.addProduction(name, qty, unit, price, batch, notes, date)
                showQuickAddProdDialog = false
            }
        )
    }

    if (showQuickAddExpenseDialog) {
        AddExpenseDialog(
            onDismiss = { showQuickAddExpenseDialog = false },
            onSave = { category, amount, paidTo, mode, notes, date ->
                factoryViewModel.addExpense(category, amount, paidTo, mode, notes, date)
                showQuickAddExpenseDialog = false
            }
        )
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(text = "Factory Manager: $name", modifier = modifier)
}

@Preview(showBackground = true)
@Composable
fun FactoryAppPreview() {
    MyApplicationTheme {
        Greeting("Factory Manager")
    }
}
