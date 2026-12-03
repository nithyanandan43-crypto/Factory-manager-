package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.ProductionRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductionDao {
    @Query("SELECT * FROM production_records ORDER BY date DESC, timestamp DESC")
    fun getAllProductions(): Flow<List<ProductionRecord>>

    @Query("SELECT * FROM production_records WHERE date = :date ORDER BY timestamp DESC")
    fun getProductionsByDate(date: String): Flow<List<ProductionRecord>>

    @Query("SELECT * FROM production_records WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC")
    fun getProductionsBetweenDates(startDate: String, endDate: String): Flow<List<ProductionRecord>>

    @Query("SELECT SUM(totalValue) FROM production_records WHERE date BETWEEN :startDate AND :endDate")
    fun getTotalValueBetweenDates(startDate: String, endDate: String): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduction(record: ProductionRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<ProductionRecord>)

    @Update
    suspend fun updateProduction(record: ProductionRecord)

    @Delete
    suspend fun deleteProduction(record: ProductionRecord)

    @Query("DELETE FROM production_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM production_records")
    suspend fun getCount(): Int

    @Query("DELETE FROM production_records")
    suspend fun deleteAll()
}
