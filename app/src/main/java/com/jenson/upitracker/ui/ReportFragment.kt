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
import com.jenson.upitracker.data.DailyTotal
import com.jenson.upitracker.data.TxnType
import com.jenson.upitracker.databinding.FragmentReportBinding
import com.jenson.upitracker.repository.TransactionRepository
import com.jenson.upitracker.util.CurrencyUtils
import com.jenson.upitracker.util.DateUtils

/**
 * One report screen: either "money received via UPI" or "money sent via
 * UPI", depending on [TxnType] passed to [newInstance]. Shows a date-range
 * picker, a grand total, and a day-by-day list; tapping a day opens
 * [DrillDownBottomSheet] with the individual transactions for that day.
 */
class ReportFragment : Fragment() {

    private var _binding: FragmentReportBinding? = null
    private val binding get() = _binding!!

    private val type: TxnType by lazy {
        TxnType.valueOf(requireArguments().getString(ARG_TYPE)!!)
    }

    private val viewModel: ReportViewModel by viewModels {
        ReportViewModelFactory(
            TransactionRepository(AppDatabase.getInstance(requireContext()).transactionDao()),
            type
        )
    }

    private val syncSignal: SyncSignal by activityViewModels()

    private lateinit var adapter: DailyTotalAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = DailyTotalAdapter { dailyTotal -> showDrillDown(dailyTotal) }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        binding.btnDateRange.setOnClickListener { showDateRangePicker() }
        binding.swipeRefresh.setOnRefreshListener { viewModel.refresh() }

        viewModel.dailyTotals.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            binding.emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
        viewModel.grandTotal.observe(viewLifecycleOwner) { total ->
            binding.textGrandTotal.text = CurrencyUtils.format(total)
        }
        viewModel.loading.observe(viewLifecycleOwner) { loading ->
            binding.swipeRefresh.isRefreshing = loading
        }

        syncSignal.ticks.observe(viewLifecycleOwner) { viewModel.refresh() }

        updateRangeLabel()
        viewModel.refresh()
    }

    override fun onResume() {
        super.onResume()
        // Picks up anything the SMS receiver or a manual sync inserted while
        // this fragment wasn't actively observing.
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

    private fun showDrillDown(dailyTotal: DailyTotal) {
        DrillDownBottomSheet.newInstance(type, dailyTotal.day)
            .show(childFragmentManager, "drilldown")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_TYPE = "type"

        fun newInstance(type: TxnType): ReportFragment = ReportFragment().apply {
            arguments = Bundle().apply { putString(ARG_TYPE, type.name) }
        }
    }
}
