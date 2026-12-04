package com.jenson.upitracker.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.jenson.upitracker.data.AppDatabase
import com.jenson.upitracker.data.DailyBalance
import com.jenson.upitracker.databinding.FragmentBalanceReportBinding
import com.jenson.upitracker.repository.TransactionRepository
import com.jenson.upitracker.util.CurrencyUtils
import com.jenson.upitracker.util.DateUtils

/**
 * The "Balance" tab: In, Out and Balance (In − Out) side by side, day by
 * day, for the selected date range — with a combined drill-down per day.
 */
class BalanceReportFragment : Fragment() {

    private var _binding: FragmentBalanceReportBinding? = null
    private val binding get() = _binding!!

    private val viewModel: BalanceReportViewModel by viewModels {
        BalanceReportViewModelFactory(
            TransactionRepository(AppDatabase.getInstance(requireContext()).transactionDao())
        )
    }

    private val syncSignal: SyncSignal by activityViewModels()

    private lateinit var adapter: DailyBalanceAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBalanceReportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = DailyBalanceAdapter { dailyBalance -> showDrillDown(dailyBalance) }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        binding.btnDateRange.setOnClickListener { showDateRangePicker() }
        binding.swipeRefresh.setOnRefreshListener { viewModel.refresh() }

        viewModel.dailyBalances.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            binding.emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
        viewModel.grandIn.observe(viewLifecycleOwner) { binding.textGrandIn.text = CurrencyUtils.format(it) }
        viewModel.grandOut.observe(viewLifecycleOwner) { binding.textGrandOut.text = CurrencyUtils.format(it) }
        viewModel.grandBalance.observe(viewLifecycleOwner) { binding.textGrandBalance.text = CurrencyUtils.format(it) }
        viewModel.loading.observe(viewLifecycleOwner) { loading -> binding.swipeRefresh.isRefreshing = loading }

        syncSignal.ticks.observe(viewLifecycleOwner) { viewModel.refresh() }

        updateRangeLabel()
        viewModel.refresh()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun showDateRangePicker() {
        val constraints = CalendarConstraints.Builder()
            .setValidator(DateValidatorPointBackward.now())
            .build()

        val picker = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText("Select date range")
            .setCalendarConstraints(constraints)
            .build()

        picker.addOnPositiveButtonClickListener { selection ->
            val start = DateUtils.startOfDayMillis(selection.first)
            val end = DateUtils.endOfDayMillis(selection.second)
            viewModel.setRange(start, end)
            updateRangeLabel()
        }
        picker.show(childFragmentManager, "date_range_picker")
    }

    private fun updateRangeLabel() {
        binding.btnDateRange.text = DateUtils.formatRangeLabel(viewModel.rangeStart, viewModel.rangeEnd)
    }

    private fun showDrillDown(dailyBalance: DailyBalance) {
        BalanceDrillDownBottomSheet.newInstance(dailyBalance.day)
            .show(childFragmentManager, "balance_drilldown")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance(): BalanceReportFragment = BalanceReportFragment()
    }
}
