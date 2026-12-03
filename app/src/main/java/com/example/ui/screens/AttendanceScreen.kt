package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AttendanceRecord
import com.example.data.model.Worker
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.FactoryAmber
import com.example.ui.theme.FactoryAmberLight
import com.example.ui.theme.LossRed
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SteelBlue
import com.example.util.DateUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun AttendanceScreen(
    workers: List<Worker>,
    attendances: List<AttendanceRecord>,
    selectedDate: String,
    onSelectDate: (String) -> Unit,
    onMarkAttendance: (worker: Worker, date: String, status: String, overtimeHours: Double, advancePaid: Double, notes: String) -> Unit,
    onAddWorker: (name: String, phone: String, role: String, dailyWage: Double, otRate: Double) -> Unit,
    onDeleteWorker: (Long) -> Unit,
    onExportExcel: (records: List<AttendanceRecord>, periodLabel: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var showAddWorkerDialog by remember { mutableStateOf(false) }
    var workerToManage by remember { mutableStateOf<Worker?>(null) }

    val dateAttendances = attendances.filter { it.date == selectedDate }
    val attMap = remember(dateAttendances) {
        dateAttendances.associateBy { it.workerId }
    }

    val presentCount = dateAttendances.count { it.status == "PRESENT" }
    val halfDayCount = dateAttendances.count { it.status == "HALF_DAY" }
    val absentCount = dateAttendances.count { it.status == "ABSENT" }
    val totalDailyWages = dateAttendances.sumOf { it.wageCalculated }
    val totalAdvance = dateAttendances.sumOf { it.advancePaid }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddWorkerDialog = true },
                containerColor = FactoryAmber,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_worker_fab")
            ) {
                Icon(imageVector = Icons.Default.PersonAdd, contentDescription = "Add Worker")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Date Navigation Row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val prevDate = getShiftedDate(selectedDate, -1)
                            onSelectDate(prevDate)
                        }
                    ) {
                        Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = "Previous Day")
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = DateUtils.getDisplayDateWithDay(selectedDate),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                        )
                        if (selectedDate == DateUtils.getTodayDate()) {
                            Text(
                                text = "(Today)",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.sp,
                                    color = FactoryAmber,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val nextDate = getShiftedDate(selectedDate, 1)
                            onSelectDate(nextDate)
                        }
                    ) {
                        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "Next Day")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Scrollable Summary + Workers List
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("attendance_list"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    // Attendance Summary Banner
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attendance_summary_card"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = FactoryAmberLight)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Today's Total Wages",
                                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF78350F))
                                    )
                                    Text(
                                        text = "₹ " + String.format(Locale.getDefault(), "%,.0f", totalDailyWages),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF78350F)
                                        )
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (totalAdvance > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.White
                                        ) {
                                            Text(
                                                text = "Adv: ₹${String.format("%.0f", totalAdvance)}",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = LossRed,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color(0xFFDCFCE7),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                onExportExcel(attendances, "All Attendance ($selectedDate)")
                                            }
                                            .testTag("att_export_excel_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.TableChart,
                                                contentDescription = "Download Attendance Excel",
                                                tint = Color(0xFF107C41),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Excel",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = Color(0xFF107C41),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusCounterChip(
                                    label = "Present",
                                    count = presentCount,
                                    bgColor = Color(0xFFDCFCE7),
                                    textColor = ProfitGreen,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusCounterChip(
                                    label = "Half Day",
                                    count = halfDayCount,
                                    bgColor = Color(0xFFFEF3C7),
                                    textColor = FactoryAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusCounterChip(
                                    label = "Absent",
                                    count = absentCount,
                                    bgColor = Color(0xFFFEE2E2),
                                    textColor = LossRed,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (workers.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Workers Added",
                            subtitle = "Tap '+' button to add factory staff and workers",
                            icon = Icons.Default.Group
                        )
                    }
                } else {
                    items(workers, key = { it.id }) { worker ->
                        val record = attMap[worker.id]
                        WorkerAttendanceCard(
                            worker = worker,
                            record = record,
                            onStatusChange = { newStatus ->
                                val curOT = record?.overtimeHours ?: 0.0
                                val curAdv = record?.advancePaid ?: 0.0
                                onMarkAttendance(worker, selectedDate, newStatus, curOT, curAdv, record?.notes ?: "")
                            },
                            onOvertimeChange = { newOT ->
                                val curStatus = record?.status ?: "PRESENT"
                                val curAdv = record?.advancePaid ?: 0.0
                                onMarkAttendance(worker, selectedDate, curStatus, newOT, curAdv, record?.notes ?: "")
                            },
                            onAdvanceChange = { newAdv ->
                                val curStatus = record?.status ?: "PRESENT"
                                val curOT = record?.overtimeHours ?: 0.0
                                onMarkAttendance(worker, selectedDate, curStatus, curOT, newAdv, record?.notes ?: "")
                            },
                            onManageWorker = { workerToManage = worker }
                        )
                    }

                    item {
                        Spacer(
                            modifier = Modifier
                                .height(72.dp)
                                .testTag("attendance_bottom_spacer")
                        )
                    }
                }
            }
        }
    }

    // Add Worker Dialog
    if (showAddWorkerDialog) {
        AddWorkerDialog(
            onDismiss = { showAddWorkerDialog = false },
            onSave = { name, phone, role, wage, otRate ->
                onAddWorker(name, phone, role, wage, otRate)
                showAddWorkerDialog = false
            }
        )
    }

    // Worker Details / Delete Dialog
    if (workerToManage != null) {
        AlertDialog(
            onDismissRequest = { workerToManage = null },
            title = {
                Text(
                    text = workerToManage?.name ?: "",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "Role: ${workerToManage?.role}")
                    Text(text = "Phone: ${workerToManage?.phone?.ifEmpty { "N/A" } ?: "N/A"}")
                    Text(text = "Daily Wage: ₹${workerToManage?.dailyWage}")
                    Text(text = "OT Rate: ₹${workerToManage?.overtimeHourlyRate}/hr")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        workerToManage?.let { onDeleteWorker(it.id) }
                        workerToManage = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LossRed)
                ) {
                    Text(text = "Delete Worker")
                }
            },
            dismissButton = {
                TextButton(onClick = { workerToManage = null }) {
                    Text(text = "Close")
                }
            }
        )
    }
}

@Composable
fun WorkerAttendanceCard(
    worker: Worker,
    record: AttendanceRecord?,
    onStatusChange: (String) -> Unit,
    onOvertimeChange: (Double) -> Unit,
    onAdvanceChange: (Double) -> Unit,
    onManageWorker: () -> Unit
) {
    val currentStatus = record?.status ?: "ABSENT"
    val overtimeHours = record?.overtimeHours ?: 0.0
    val advancePaid = record?.advancePaid ?: 0.0
    val wageCalculated = record?.wageCalculated ?: 0.0

    var showAdvanceDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("worker_attendance_card_${worker.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.clickable { onManageWorker() }) {
                    Text(
                        text = worker.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    )
                    Text(
                        text = "${worker.role} • Daily Wage: ₹${worker.dailyWage}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF64748B),
                            fontSize = 11.sp
                        )
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Wage Today",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF64748B))
                    )
                    Text(
                        text = "₹ " + String.format(Locale.getDefault(), "%,.0f", wageCalculated),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (wageCalculated > 0) FactoryAmber else Color(0xFF94A3B8)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Attendance Status Toggle Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Present (Full Day)
                StatusChoiceChip(
                    text = "✓ Present",
                    isSelected = currentStatus == "PRESENT",
                    activeColor = ProfitGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onStatusChange("PRESENT") }
                )

                // Half Day
                StatusChoiceChip(
                    text = "½ Half Day",
                    isSelected = currentStatus == "HALF_DAY",
                    activeColor = FactoryAmber,
                    modifier = Modifier.weight(1f),
                    onClick = { onStatusChange("HALF_DAY") }
                )

                // Absent
                StatusChoiceChip(
                    text = "✗ Absent",
                    isSelected = currentStatus == "ABSENT",
                    activeColor = LossRed,
                    modifier = Modifier.weight(1f),
                    onClick = { onStatusChange("ABSENT") }
                )
            }

            if (currentStatus != "ABSENT") {
                Spacer(modifier = Modifier.height(10.dp))
                // Overtime and Advance Row
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF8FAFC),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // OT Counter
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Overtime:",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))

                            IconButton(
                                onClick = {
                                    val newOt = (overtimeHours - 1.0).coerceAtLeast(0.0)
                                    onOvertimeChange(newOt)
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Text("-", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }

                            Text(
                                text = "${overtimeHours.toInt()} hrs",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = SteelBlue
                                ),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )

                            IconButton(
                                onClick = {
                                    val newOt = overtimeHours + 1.0
                                    onOvertimeChange(newOt)
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Text("+", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }

                        // Advance Paid Button
                        Text(
                            text = if (advancePaid > 0) "Adv: ₹${String.format("%.0f", advancePaid)}" else "+ Advance",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (advancePaid > 0) LossRed else SteelBlue,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier
                                .clickable { showAdvanceDialog = true }
                                .padding(4.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAdvanceDialog) {
        var inputAdv by remember { mutableStateOf(if (advancePaid > 0) advancePaid.toString() else "") }
        AlertDialog(
            onDismissRequest = { showAdvanceDialog = false },
            title = { Text(text = "${worker.name} - Advance") },
            text = {
                OutlinedTextField(
                    value = inputAdv,
                    onValueChange = { inputAdv = it },
                    label = { Text("Amount ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val advVal = inputAdv.toDoubleOrNull() ?: 0.0
                        onAdvanceChange(advVal)
                        showAdvanceDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdvanceDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun StatusChoiceChip(
    text: String,
    isSelected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() },
        color = if (isSelected) activeColor else Color(0xFFF1F5F9),
        shape = RoundedCornerShape(8.dp)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) Color.White else Color(0xFF475569)
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun StatusCounterChip(
    label: String,
    count: Int,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$label: ",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, color = textColor)
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            )
        }
    }
}

@Composable
fun AddWorkerDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, role: String, dailyWage: Double, otRate: Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Operator") }
    var dailyWageText by remember { mutableStateOf("600") }
    var otRateText by remember { mutableStateOf("80") }

    val wage = dailyWageText.toDoubleOrNull() ?: 0.0
    val ot = otRateText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.PersonAdd, contentDescription = null, tint = FactoryAmber)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Add New Worker",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Worker Name *") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_input_name"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Role / Designation") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = dailyWageText,
                        onValueChange = { dailyWageText = it },
                        label = { Text("Daily Wage ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("worker_input_wage"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = otRateText,
                        onValueChange = { otRateText = it },
                        label = { Text("OT Rate ₹/hr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && wage > 0) {
                        onSave(name, phone, role, wage, ot)
                    }
                },
                enabled = name.isNotBlank() && wage > 0,
                colors = ButtonDefaults.buttonColors(containerColor = FactoryAmber),
                modifier = Modifier.testTag("worker_save_btn")
            ) {
                Text(text = "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}

private fun getShiftedDate(currentIsoDate: String, days: Int): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return try {
        val date = sdf.parse(currentIsoDate) ?: return currentIsoDate
        val cal = Calendar.getInstance()
        cal.time = date
        cal.add(Calendar.DAY_OF_YEAR, days)
        sdf.format(cal.time)
    } catch (e: Exception) {
        currentIsoDate
    }
}
