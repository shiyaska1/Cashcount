package com.jenson.upitracker.util

import android.content.Context

object Prefs {
    private const val FILE = "upi_tracker_prefs"
    private const val KEY_INITIAL_SCAN_DONE = "initial_scan_done"
    private const val KEY_MONITORING_ENABLED = "monitoring_enabled"
    private const val KEY_VOICE_ENABLED = "voice_enabled"

    fun isInitialScanDone(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean(KEY_INITIAL_SCAN_DONE, false)

    fun setInitialScanDone(context: Context, done: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_INITIAL_SCAN_DONE, done)
            .apply()
    }

    /**
     * Whether the always-on foreground monitoring service (voice alerts +
     * live notification) should be running. Basic SMS capture into the
     * database happens regardless of this setting — this only controls the
     * heavier, more battery-visible layer on top.
     */
    fun isMonitoringEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean(KEY_MONITORING_ENABLED, false)

    fun setMonitoringEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_MONITORING_ENABLED, enabled)
            .apply()
    }

    /**
     * Whether a payment-received SMS should be read out loud. Independent
     * of [isMonitoringEnabled] — e.g. the shop owner can keep background
     * monitoring (and the notification totals) running, but mute the voice
     * while they're out of the shop carrying the phone with them.
     * Defaults to true (same default experience as before this toggle existed).
     */
    fun isVoiceEnabled(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean(KEY_VOICE_ENABLED, true)

    fun setVoiceEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_VOICE_ENABLED, enabled)
            .apply()
    }
}
