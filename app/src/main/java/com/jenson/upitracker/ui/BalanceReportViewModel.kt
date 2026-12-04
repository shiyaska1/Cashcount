package com.jenson.upitracker.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jenson.upitracker.data.DailyBalance
import com.jenson.upitracker.data.TxnType
import com.jenson.upitracker.repository.TransactionRepository
import com.jenson.upitracker.util.DateUtils
import kotlinx.coroutines.launch

/**
 * Backs the "Balance" tab: In, Out and Balance (In − Out) together,
 * day-by-day and as grand totals, for the selected date range.
 */
class BalanceReportViewModel(private val repo: TransactionRepository) : ViewModel() {

    private val _dailyBalances = MutableLiveData<List<DailyBalance>>(emptyList())
    val dailyBalances: LiveData<List<DailyBalance>> = _dailyBalances

    private val _grandIn = MutableLiveData(0.0)
    val grandIn: LiveData<Double> = _grandIn

    private val _grandOut = MutableLiveData(0.0)
    val grandOut: LiveData<Double> = _grandOut

    private val _grandBalance = MutableLiveData(0.0)
    val grandBalance: LiveData<Double> = _grandBalance

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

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
            _dailyBalances.value = repo.dailyBalances(range.first, range.second)
            val inTotal = repo.grandTotal(TxnType.CREDIT, range.first, range.second)
            val outTotal = repo.grandTotal(TxnType.DEBIT, range.first, range.second)
            _grandIn.value = inTotal
            _grandOut.value = outTotal
            _grandBalance.value = inTotal - outTotal
            _loading.value = false
        }
    }
}

class BalanceReportViewModelFactory(
    private val repo: TransactionRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BalanceReportViewModel::class.java)) {
            return BalanceReportViewModel(repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
    }
}
