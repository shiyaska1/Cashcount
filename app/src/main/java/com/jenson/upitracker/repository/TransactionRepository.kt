package com.jenson.upitracker.repository

import com.jenson.upitracker.data.DailyBalance
import com.jenson.upitracker.data.DailyTotal
import com.jenson.upitracker.data.Transaction
import com.jenson.upitracker.data.TransactionDao
import com.jenson.upitracker.data.TxnType

class TransactionRepository(private val dao: TransactionDao) {

    suspend fun dailyTotals(type: TxnType, start: Long, end: Long): List<DailyTotal> =
        dao.getDailyTotals(type, start, end)

    suspend fun grandTotal(type: TxnType, start: Long, end: Long): Double =
        dao.getGrandTotal(type, start, end)

    suspend fun transactionsForDay(type: TxnType, dayStart: Long, dayEnd: Long): List<Transaction> =
        dao.getTransactionsForDay(type, dayStart, dayEnd)

    suspend fun dailyBalances(start: Long, end: Long): List<DailyBalance> =
        dao.getDailyBalances(start, end)

    suspend fun allTransactionsForDay(dayStart: Long, dayEnd: Long): List<Transaction> =
        dao.getAllTransactionsForDay(dayStart, dayEnd)

    /**
     * Inserts [transaction] unless it's a duplicate. A row is treated as a
     * duplicate in two ways:
     *  1. Same exact SMS seen again (same [Transaction.uniqueKey]) — e.g. a
     *     re-run of the inbox scan.
     *  2. Same UPI reference number (RRN) + same direction already recorded
     *     — this is what stops one real payment from being counted twice
     *     when it generates two SMS: e.g. Paytm/a wallet app's instant
     *     "payment received" message, and then the bank's own SMS once the
     *     money actually settles into the account (sometimes next day).
     *     Both carry the same UPI RRN, so whichever SMS arrives first is
     *     the one that gets counted and voice-announced; the later one is
     *     silently skipped.
     *
     * Returns true if a new row was actually inserted (i.e. not a duplicate).
     */
    suspend fun insertDeduped(transaction: Transaction): Boolean {
        val ref = transaction.upiRef
        if (!ref.isNullOrBlank() && dao.countByUpiRef(ref, transaction.type) > 0) {
            return false
        }
        return dao.insertIgnore(transaction) != -1L
    }
}
