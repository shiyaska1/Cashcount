package com.jenson.upitracker.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.jenson.upitracker.MainActivity
import com.jenson.upitracker.R
import com.jenson.upitracker.data.AppDatabase
import com.jenson.upitracker.data.TxnType
import com.jenson.upitracker.util.CurrencyUtils
import com.jenson.upitracker.util.DateUtils
import com.jenson.upitracker.util.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Always-on foreground service, started only while the user has turned the
 * "Background voice monitoring" switch ON (see [Prefs.isMonitoringEnabled]).
 *
 * Responsibilities:
 *  - Shows a persistent low-priority notification (so Android/OEMs are far
 *    less likely to kill the process), displaying today's running In/Out
 *    totals, updated every time a new transaction is detected.
 *  - Speaks a short voice announcement via TextToSpeech whenever a UPI
 *    CREDIT (money received) SMS is detected — similar to a payment
 *    "soundbox" device, but running on the phone itself for free.
 *
 * Basic SMS capture into the Room database keeps working via the manifest
 * BroadcastReceiver even when this service is not running — this service is
 * purely the "stay-alive + announce it out loud" layer on top.
 */
class UpiMonitorService : Service() {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val serviceJob: Job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + serviceJob)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(getString(R.string.monitoring_on_desc)))
        tts = TextToSpeech(applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.language = Locale("en", "IN")
            }
        }
        refreshNotificationContent()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_NEW_TRANSACTION -> {
                val typeStr = intent.getStringExtra(EXTRA_TYPE)
                val amount = intent.getDoubleExtra(EXTRA_AMOUNT, 0.0)
                if (typeStr == TxnType.CREDIT.name && Prefs.isVoiceEnabled(applicationContext)) {
                    announcePaymentReceived(amount)
                }
                refreshNotificationContent()
            }
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun announcePaymentReceived(amount: Double) {
        if (!ttsReady) return
        val text = "Payment received. ${formatAmountForSpeech(amount)} rupees."
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {}
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {}
        })
        tts?.speak(text, TextToSpeech.QUEUE_ADD, null, "txn_${System.currentTimeMillis()}")
    }

    private fun formatAmountForSpeech(amount: Double): String {
        val rounded = amount.roundToLong()
        return if (rounded.toDouble() == amount) rounded.toString() else String.format(Locale.US, "%.2f", amount)
    }

    private fun refreshNotificationContent() {
        scope.launch {
            val dao = AppDatabase.getInstance(applicationContext).transactionDao()
            val (start, end) = DateUtils.todayBounds()
            val inTotal = dao.getGrandTotal(TxnType.CREDIT, start, end)
            val outTotal = dao.getGrandTotal(TxnType.DEBIT, start, end)
            val content = "Today — In ${CurrencyUtils.format(inTotal)}  ·  Out ${CurrencyUtils.format(outTotal)}"
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, buildNotification(content))
        }
    }

    private fun buildNotification(content: String): Notification {
        val stopIntent = Intent(this, UpiMonitorService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val openIntent = Intent(this, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_sync)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, "Stop monitoring", stopPending)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "UPI Monitoring", NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing UPI SMS monitoring status and voice alerts"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "upi_monitor_channel"
        private const val NOTIFICATION_ID = 42

        const val ACTION_NEW_TRANSACTION = "com.jenson.upitracker.ACTION_NEW_TRANSACTION"
        const val ACTION_STOP = "com.jenson.upitracker.ACTION_STOP"
        private const val EXTRA_TYPE = "extra_type"
        private const val EXTRA_AMOUNT = "extra_amount"

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, UpiMonitorService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, UpiMonitorService::class.java))
        }

        /**
         * Called by [com.jenson.upitracker.sms.SmsReceiver] whenever a new UPI
         * transaction is captured, but only if monitoring is currently enabled.
         * Starting the service (if not already running) and delivering this
         * intent are the same call, so a CREDIT SMS speaks out loud even if the
         * service had somehow stopped.
         */
        fun notifyNewTransaction(context: Context, type: TxnType, amount: Double) {
            val intent = Intent(context, UpiMonitorService::class.java).apply {
                action = ACTION_NEW_TRANSACTION
                putExtra(EXTRA_TYPE, type.name)
                putExtra(EXTRA_AMOUNT, amount)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
