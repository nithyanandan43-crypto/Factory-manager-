package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    // Thread-safe formatter creators with explicit Locale.US for ISO dates
    private fun getIsoFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun getDisplayFormat() = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private fun getDisplayDateWithDayFormat() = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
    private fun getMonthYearFormat() = SimpleDateFormat("MMMM yyyy", Locale.getDefault())

    fun getTodayDate(): String {
        return synchronized(this) {
            getIsoFormat().format(Date())
        }
    }

    fun getFormattedDate(isoDate: String): String {
        if (isoDate.isBlank()) return ""
        return try {
            val date = synchronized(this) { getIsoFormat().parse(isoDate) }
            if (date != null) synchronized(this) { getDisplayFormat().format(date) } else isoDate
        } catch (e: Exception) {
            isoDate
        }
    }

    fun getDisplayDateWithDay(isoDate: String): String {
        if (isoDate.isBlank()) return ""
        return try {
            val date = synchronized(this) { getIsoFormat().parse(isoDate) }
            if (date != null) synchronized(this) { getDisplayDateWithDayFormat().format(date) } else isoDate
        } catch (e: Exception) {
            isoDate
        }
    }

    fun getDaysAgo(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return synchronized(this) {
            getIsoFormat().format(cal.time)
        }
    }

    fun getStartOfWeek(): String {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        return synchronized(this) {
            getIsoFormat().format(cal.time)
        }
    }

    fun getEndOfWeek(): String {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        cal.add(Calendar.DAY_OF_WEEK, 6)
        return synchronized(this) {
            getIsoFormat().format(cal.time)
        }
    }

    fun getStartOfMonth(): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return synchronized(this) {
            getIsoFormat().format(cal.time)
        }
    }

    fun getEndOfMonth(): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        return synchronized(this) {
            getIsoFormat().format(cal.time)
        }
    }

    fun getStartOfLastMonth(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return synchronized(this) {
            getIsoFormat().format(cal.time)
        }
    }

    fun getEndOfLastMonth(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -1)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        return synchronized(this) {
            getIsoFormat().format(cal.time)
        }
    }

    fun getCurrentMonthName(): String {
        return synchronized(this) {
            getMonthYearFormat().format(Date())
        }
    }
}
