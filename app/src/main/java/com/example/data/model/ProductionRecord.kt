package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "production_records")
data class ProductionRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // YYYY-MM-DD
    val itemName: String,
    val quantity: Double,
    val unit: String, // e.g., "Pieces", "Kg", "Meters", "Boxes", "Liters"
    val unitPrice: Double, // Price per unit
    val totalValue: Double, // quantity * unitPrice
    val batchNumber: String = "",
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
