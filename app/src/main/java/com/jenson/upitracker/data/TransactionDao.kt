package com.jenson.upitracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TransactionDao {

    /** Returns the new row id, or -1 if ignored because [Transaction.uniqueKey] already exists. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(transaction: Transaction): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(transactions: List<Transaction>): List<Long>

    /**
     * Day-by-day totals for [type] within [start]..[end] (inclusive, epoch millis).
     * Grouping uses SQLite's 'localtime' modifier, i.e. the device's current
     * default timezone — matching the "yyyy-MM-dd" day keys used elsewhere.
     */
    @Query(
        """
        SELECT date(timestamp / 1000, 'unixepoch', 'localtime') AS day,
               SUM(amount) AS total,
               COUNT(*) AS count
        FROM transactions
        WHERE type = :type AND timestamp BETWEEN :start AND :end
        GROUP BY day
        ORDER BY day DESC
        """
    )
    suspend fun getDailyTotals(type: TxnType, start: Long, end: Long): List<DailyTotal>

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0.0)
        FROM transactions
        WHERE type = :type AND timestamp BETWEEN :start AND :end
        """
    )
    suspend fun getGrandTotal(type: TxnType, start: Long, end: Long): Double

    @Query(
        """
        SELECT *
        FROM transactions
        WHERE type = :type AND timestamp BETWEEN :dayStart AND :dayEnd
        ORDER BY timestamp DESC
        """
    )
    suspend fun getTransactionsForDay(type: TxnType, dayStart: Long, dayEnd: Long): List<Transaction>

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun totalRowCount(): Int
}
