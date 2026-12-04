package com.jenson.upitracker.data

/**
 * Direction of a UPI transaction as detected from an SMS.
 * CREDIT  = money received (came in) via UPI.
 * DEBIT   = money sent / paid out via UPI.
 */
enum class TxnType {
    CREDIT,
    DEBIT
}
