package com.jenson.upitracker.ui

import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.jenson.upitracker.data.TxnType

class ReportPagerAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {
    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int) = when (position) {
        0 -> ReportFragment.newInstance(TxnType.CREDIT)
        1 -> ReportFragment.newInstance(TxnType.DEBIT)
        else -> BalanceReportFragment.newInstance()
    }
}
