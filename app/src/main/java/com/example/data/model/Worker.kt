package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workers")
data class Worker(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val phone: String = "",
    val role: String = "Operator",
    val dailyWage: Double = 600.0,
    val overtimeHourlyRate: Double = 80.0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
