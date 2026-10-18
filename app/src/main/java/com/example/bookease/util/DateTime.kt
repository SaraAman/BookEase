package com.example.bookease.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateTime {

    private val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    private val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val dayNumFmt = SimpleDateFormat("d", Locale.getDefault())
    private val dayNameFmt = SimpleDateFormat("EEE", Locale.getDefault())
    private val monthFmt = SimpleDateFormat("MMM", Locale.getDefault())
    private val fullFmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())

    const val SLOT_MS = 30 * 60 * 1000L

    fun startOfDay(millis: Long): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return c.timeInMillis
    }

    fun nextDays(count: Int): List<Long> {
        val today = startOfDay(System.currentTimeMillis())
        val c = Calendar.getInstance()
        return (0 until count).map {
            c.timeInMillis = today
            c.add(Calendar.DAY_OF_YEAR, it)
            c.timeInMillis
        }
    }

    fun atTime(dayMillis: Long, hour: Int, minute: Int): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = dayMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return c.timeInMillis
    }

    fun daysFromNow(days: Int): Long {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, days)
        return c.timeInMillis
    }

    fun formatDate(millis: Long) = dateFmt.format(Date(millis))
    fun formatFull(millis: Long) = fullFmt.format(Date(millis))
    fun formatTime(millis: Long) = timeFmt.format(Date(millis))
    fun dayNumber(millis: Long) = dayNumFmt.format(Date(millis))
    fun dayName(millis: Long) = dayNameFmt.format(Date(millis))
    fun monthName(millis: Long) = monthFmt.format(Date(millis))

    fun isSameDay(a: Long, b: Long) = startOfDay(a) == startOfDay(b)
}
