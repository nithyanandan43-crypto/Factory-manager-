package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.ProductionRecord
import com.example.data.model.Worker

@Database(
    entities = [
        ProductionRecord::class,
        Worker::class,
        AttendanceRecord::class,
        ExpenseRecord::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productionDao(): ProductionDao
    abstract fun workerDao(): WorkerDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "factory_manager.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
