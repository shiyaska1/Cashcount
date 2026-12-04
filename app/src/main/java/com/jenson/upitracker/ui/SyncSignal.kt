package com.jenson.upitracker.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

/**
 * Tiny activity-scoped ViewModel used only to tell both [ReportFragment]
 * instances "a sync just finished, re-query now" without wiring up a
 * broadcast receiver or a shared event bus for something this small.
 */
class SyncSignal : ViewModel() {
    private val _ticks = MutableLiveData(0L)
    val ticks: LiveData<Long> = _ticks

    fun notifySynced() {
        _ticks.value = System.currentTimeMillis()
    }
}
