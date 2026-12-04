package com.jenson.upitracker.data

/**
 * Aggregated total for a single calendar day (device-local timezone),
 * produced by [TransactionDao.getDailyTotals].
 */
data class DailyTotal(
    val day: String,   // "yyyy-MM-dd" in device-local timezone
    val total: Double,
    val count: Int
)
