package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attendance_records")
data class AttendanceRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // YYYY-MM-DD
    val workerId: Long,
    val workerName: String,
    val status: String, // "PRESENT", "HALF_DAY", "ABSENT"
    val overtimeHours: Double = 0.0,
    val wageCalculated: Double = 0.0, // (wage * factor) + (otHours * otRate)
    val advancePaid: Double = 0.0,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
