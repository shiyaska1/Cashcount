package com.jenson.upitracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.jenson.upitracker.data.TxnType
import com.jenson.upitracker.repository.TransactionRepository

class ReportViewModelFactory(
    private val repo: TransactionRepository,
    private val type: TxnType
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ReportViewModel::class.java)) {
            return ReportViewModel(repo, type) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
    }
}
