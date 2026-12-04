package com.jenson.upitracker.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jenson.upitracker.data.DailyTotal
import com.jenson.upitracker.data.TxnType
import com.jenson.upitracker.repository.TransactionRepository
import com.jenson.upitracker.util.DateUtils
import kotlinx.coroutines.launch

class ReportViewModel(
    private val repo: TransactionRepository,
    private val type: TxnType
) : ViewModel() {

    private val _dailyTotals = MutableLiveData<List<DailyTotal>>(emptyList())
    val dailyTotals: LiveData<List<DailyTotal>> = _dailyTotals

    private val _grandTotal = MutableLiveData(0.0)
    val grandTotal: LiveData<Double> = _grandTotal

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    // Default range: last 30 days including today.
    private var range: Pair<Long, Long> = DateUtils.last30DaysBounds()
    val rangeStart: Long get() = range.first
    val rangeEnd: Long get() = range.second

    fun setRange(start: Long, end: Long) {
        range = start to end
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _loading.value = true
            _dailyTotals.value = repo.dailyTotals(type, range.first, range.second)
            _grandTotal.value = repo.grandTotal(type, range.first, range.second)
            _loading.value = false
        }
    }
}
