package com.jenson.upitracker.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.jenson.upitracker.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives incoming SMS in real time and, if they look like a UPI
 * credit/debit notification, stores them. Uses goAsync() so the (short)
 * database write can finish even though BroadcastReceiver.onReceive itself
 * must return quickly.
 */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getInstance(appContext).transactionDao()
                // A multi-part SMS arrives as several PDUs for the same logical
                // message; concatenate the bodies before parsing so long
                // messages aren't mis-parsed as several fragments.
                val sender = messages.first().originatingAddress ?: ""
                val timestamp = messages.first().timestampMillis
                val body = messages.joinToString(separator = "") { it.messageBody ?: "" }

                val parsed = UpiSmsParser.parse(body, sender, timestamp) ?: return@launch
                val uniqueKey = "bcast_${sender}_${timestamp}_${body.hashCode()}"
                dao.insertIgnore(parsed.copy(uniqueKey = uniqueKey))
            } finally {
                pendingResult.finish()
            }
        }
    }
}
