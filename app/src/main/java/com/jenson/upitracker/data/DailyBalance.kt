package com.jenson.upitracker.data

/**
 * Combined in/out totals for a single calendar day (device-local timezone),
 * produced by [TransactionDao.getDailyBalances]. Used by the "Balance" tab,
 * which shows In, Out and Balance side by side for the same day.
 */
data class DailyBalance(
    val day: String,   // "yyyy-MM-dd" in device-local timezone
    val totalIn: Double,
    val totalOut: Double,
    val count: Int
) {
    val balance: Double get() = totalIn - totalOut
}
