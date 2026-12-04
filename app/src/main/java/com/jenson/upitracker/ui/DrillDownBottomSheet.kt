package com.jenson.upitracker.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.jenson.upitracker.data.AppDatabase
import com.jenson.upitracker.data.TxnType
import com.jenson.upitracker.databinding.BottomsheetDrilldownBinding
import com.jenson.upitracker.util.CurrencyUtils
import com.jenson.upitracker.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Shows the individual transactions that make up one day's total — tapped
 * from a row in [ReportFragment]'s daily-totals list.
 */
class DrillDownBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomsheetDrilldownBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = BottomsheetDrilldownBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val type = TxnType.valueOf(requireArguments().getString(ARG_TYPE)!!)
        val day = requireArguments().getString(ARG_DAY)!!

        binding.textDay.text = DateUtils.formatDisplayDay(day)
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        val adapter = TransactionAdapter()
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            val dao = AppDatabase.getInstance(requireContext()).transactionDao()
            val (start, end) = DateUtils.localDayStringToBounds(day)
            val list = withContext(Dispatchers.IO) {
                dao.getTransactionsForDay(type, start, end)
            }
            adapter.submitList(list)
            binding.textDayTotal.text = CurrencyUtils.format(list.sumOf { it.amount })
            binding.textCount.text = "${list.size} transaction${if (list.size == 1) "" else "s"}"
            binding.emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_TYPE = "type"
        private const val ARG_DAY = "day"

        fun newInstance(type: TxnType, day: String): DrillDownBottomSheet =
            DrillDownBottomSheet().apply {
                arguments = Bundle().apply {
                    putString(ARG_TYPE, type.name)
                    putString(ARG_DAY, day)
                }
            }
    }
}
