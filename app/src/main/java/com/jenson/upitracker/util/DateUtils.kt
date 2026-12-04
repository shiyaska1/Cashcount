package com.jenson.upitracker.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * All day-bucketing here is consistently in the DEVICE's default (local)
 * timezone, to match the 'localtime' modifier used in the Room queries.
 * The one exception is reading the MaterialDatePicker's selection, which the
 * picker returns as UTC-midnight millis for the calendar day the user tapped
 * — [localDayBoundsFromPickerUtcMillis] extracts just the Y/M/D from that
 * and rebuilds local start/end-of-day bounds from it.
 */
object DateUtils {

    private val DAY_FORMAT = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val DISPLAY_DAY_FORMAT = SimpleDateFormat("dd MMM yyyy (EEE)", Locale.getDefault())
    private val DISPLAY_RANGE_FORMAT = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val DISPLAY_TIME_FORMAT = SimpleDateFormat("hh:mm a", Locale.getDefault())

    fun todayBounds(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        val start = startOfDay(cal)
        val end = endOfDay(cal)
        return start to end
    }

    /** Local start/end-of-day bounds for the last 30 days including today. */
    fun last30DaysBounds(): Pair<Long, Long> {
        val end = endOfDay(Calendar.getInstance())
        val startCal = Calendar.getInstance()
        startCal.add(Calendar.DAY_OF_YEAR, -29)
        val start = startOfDay(startCal)
        return start to end
    }

    /**
     * Converts a MaterialDatePicker dateRangePicker() selection (UTC-midnight
     * millis) into local start-of-day / end-of-day epoch millis, for the
     * same calendar date.
     */
    fun localDayBoundsFromPickerUtcMillis(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utcCal.timeInMillis = utcMillis
        val localCal = Calendar.getInstance()
        localCal.set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
        localCal.set(Calendar.MILLISECOND, 0)
        return localCal.timeInMillis
    }

    fun startOfDayMillis(utcPickerMillis: Long): Long = localDayBoundsFromPickerUtcMillis(utcPickerMillis)

    fun endOfDayMillis(utcPickerMillis: Long): Long {
        val start = localDayBoundsFromPickerUtcMillis(utcPickerMillis)
        val cal = Calendar.getInstance()
        cal.timeInMillis = start
        return endOfDay(cal)
    }

    /** Parses a "yyyy-MM-dd" (local) day string from the DB into local start/end-of-day bounds. */
    fun localDayStringToBounds(day: String): Pair<Long, Long> {
        val parts = day.split("-").map { it.toInt() }
        val cal = Calendar.getInstance()
        cal.set(parts[0], parts[1] - 1, parts[2], 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        val end = endOfDay(cal)
        return start to end
    }

    fun formatDisplayDay(day: String): String {
        val (start, _) = localDayStringToBounds(day)
        return DISPLAY_DAY_FORMAT.format(start)
    }

    fun formatRangeLabel(start: Long, end: Long): String =
        "${DISPLAY_RANGE_FORMAT.format(start)}  –  ${DISPLAY_RANGE_FORMAT.format(end)}"

    fun formatTime(millis: Long): String = DISPLAY_TIME_FORMAT.format(millis)

    private fun startOfDay(cal: Calendar): Long {
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun endOfDay(cal: Calendar): Long {
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }
}
