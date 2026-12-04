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

    /**
     * Day-by-day In (CREDIT) / Out (DEBIT) totals combined, for the "Balance" tab.
     */
    @Query(
        """
        SELECT date(timestamp / 1000, 'unixepoch', 'localtime') AS day,
               SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE 0 END) AS totalIn,
               SUM(CASE WHEN type = 'DEBIT' THEN amount ELSE 0 END) AS totalOut,
               COUNT(*) AS count
        FROM transactions
        WHERE timestamp BETWEEN :start AND :end
        GROUP BY day
        ORDER BY day DESC
        """
    )
    suspend fun getDailyBalances(start: Long, end: Long): List<DailyBalance>

    /** All transactions (both CREDIT and DEBIT) for one day, used by the Balance tab's drill-down. */
    @Query(
        """
        SELECT *
        FROM transactions
        WHERE timestamp BETWEEN :dayStart AND :dayEnd
        ORDER BY timestamp DESC
        """
    )
    suspend fun getAllTransactionsForDay(dayStart: Long, dayEnd: Long): List<Transaction>

    /**
     * How many existing rows already carry this UPI reference number (RRN)
     * for this direction. The RRN is the one number that stays identical
     * across every SMS for the same real-world UPI transaction — the
     * paying app/PSP's instant notification AND the bank's own (sometimes
     * next-day) settlement SMS both carry it — so this is used to stop the
     * same payment being counted twice just because two different senders
     * reported it.
     */
    @Query("SELECT COUNT(*) FROM transactions WHERE upiRef = :upiRef AND type = :type")
    suspend fun countByUpiRef(upiRef: String, type: TxnType): Int
}
