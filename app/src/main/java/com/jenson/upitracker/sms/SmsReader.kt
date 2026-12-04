package com.jenson.upitracker.sms

import android.content.Context
import android.provider.Telephony
import com.jenson.upitracker.data.AppDatabase
import com.jenson.upitracker.repository.TransactionRepository
import kotlinx.coroutines.runBlocking

/**
 * One-shot (and safely re-runnable) scan of the device's SMS inbox, used to
 * backfill transactions that arrived before this app was installed, or to
 * manually re-sync. Each row is deduplicated using "inbox_<sms _id>" as the
 * unique key, so running this repeatedly never creates duplicate entries —
 * and also by UPI reference number (see [TransactionRepository.insertDeduped])
 * so a payment reported by two different SMS (e.g. a wallet/PSP app's
 * instant notice, then the bank's own settlement SMS a day later) is only
 * counted once.
 *
 * Must be called from a background thread/coroutine — it does blocking
 * ContentResolver + database work.
 */
object SmsReader {

    /** Returns the number of newly-inserted UPI transactions. */
    fun scanInbox(context: Context): Int {
        var inserted = 0
        val uri = Telephony.Sms.Inbox.CONTENT_URI
        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )

        val repo = TransactionRepository(AppDatabase.getInstance(context).transactionDao())

        // Oldest first: when the same UPI ref number shows up on two SMS
        // (e.g. an instant wallet notice followed by the bank's own
        // settlement SMS later), the earliest one is what gets kept.
        context.contentResolver.query(
            uri, projection, null, null, "${Telephony.Sms.DATE} ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(Telephony.Sms._ID)
            val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
            val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
            if (idIdx < 0 || addrIdx < 0 || bodyIdx < 0 || dateIdx < 0) return@use

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIdx)
                val address = cursor.getString(addrIdx) ?: ""
                val body = cursor.getString(bodyIdx) ?: continue
                val date = cursor.getLong(dateIdx)

                val parsed = UpiSmsParser.parse(body, address, date) ?: continue
                val withKey = parsed.copy(uniqueKey = "inbox_$id")

                // runBlocking is safe here because scanInbox() itself is always
                // invoked from a background coroutine (Dispatchers.IO) by its
                // callers, never from the main thread.
                runBlocking {
                    if (repo.insertDeduped(withKey)) inserted++
                }
            }
        }
        return inserted
    }
}
