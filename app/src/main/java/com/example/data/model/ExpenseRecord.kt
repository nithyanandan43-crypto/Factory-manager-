package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expense_records")
data class ExpenseRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // YYYY-MM-DD
    val category: String, // e.g., "Raw Material", "Electricity", "Machine Maintenance", etc.
    val amount: Double,
    val paidTo: String = "",
    val paymentMode: String = "CASH", // CASH, UPI, BANK
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
