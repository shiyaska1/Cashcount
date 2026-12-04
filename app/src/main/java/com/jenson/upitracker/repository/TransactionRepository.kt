package com.jenson.upitracker.repository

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
}
