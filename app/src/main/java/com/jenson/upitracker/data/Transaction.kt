package com.jenson.upitracker.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A single UPI credit/debit event extracted from a bank SMS.
 *
 * [uniqueKey] is used purely to avoid inserting the same SMS twice: for a
 * historical inbox scan it is "inbox_<sms _id>", for a live broadcast it is
 * a hash built from sender+timestamp+body. It carries a UNIQUE index, and
 * inserts use IGNORE conflict strategy, so re-scanning the inbox is always
 * safe and never creates duplicates.
 */
@Entity(
    tableName = "transactions",
    indices = [Index(value = ["uniqueKey"], unique = true)]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val uniqueKey: String,

    val type: TxnType,

    /** Amount in rupees, e.g. 1500.00 */
    val amount: Double,

    /** Epoch millis of the SMS (used for both date-range filtering and day grouping). */
    val timestamp: Long,

    /** UPI VPA or payee/payer name parsed from the message body, if any. */
    val counterparty: String?,

    /** UPI reference / transaction number parsed from the message body, if any. */
    val upiRef: String?,

    /** Best-effort bank name guessed from the SMS sender id. */
    val bank: String?,

    /** The original SMS text, kept so the user can always verify/inspect it. */
    val rawMessage: String,

    /** Raw SMS sender address (e.g. "VM-HDFCBK"). */
    val sender: String
)
