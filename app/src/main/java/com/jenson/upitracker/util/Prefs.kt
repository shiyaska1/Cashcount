package com.jenson.upitracker.util

import android.content.Context

object Prefs {
    private const val FILE = "upi_tracker_prefs"
    private const val KEY_INITIAL_SCAN_DONE = "initial_scan_done"

    fun isInitialScanDone(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean(KEY_INITIAL_SCAN_DONE, false)

    fun setInitialScanDone(context: Context, done: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_INITIAL_SCAN_DONE, done)
            .apply()
    }
}
