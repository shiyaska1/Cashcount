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
 * Like [DrillDownBottomSheet] but for the "Balance" tab: shows every
 * transaction for the day — both money in and money out together,
 * newest first, colour-coded (green = in, red = out) — plus the net
 * balance for that day.
 */
class BalanceDrillDownBottomSheet : BottomSheetDialogFragment() {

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

        val day = requireArguments().getString(ARG_DAY)!!

        binding.textDay.text = DateUtils.formatDisplayDay(day)
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        val adapter = TransactionAdapter()
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            val dao = AppDatabase.getInstance(requireContext()).transactionDao()
            val (start, end) = DateUtils.localDayStringToBounds(day)
            val list = withContext(Dispatchers.IO) {
                dao.getAllTransactionsForDay(start, end)
            }
            adapter.submitList(list)

            val inTotal = list.filter { it.type == TxnType.CREDIT }.sumOf { it.amount }
            val outTotal = list.filter { it.type == TxnType.DEBIT }.sumOf { it.amount }
            binding.textDayTotal.text = CurrencyUtils.format(inTotal - outTotal)
            binding.textCount.text = "${list.size} transaction${if (list.size == 1) "" else "s"}  ·  In ${CurrencyUtils.format(inTotal)}  ·  Out ${CurrencyUtils.format(outTotal)}"
            binding.emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_DAY = "day"

        fun newInstance(day: String): BalanceDrillDownBottomSheet =
            BalanceDrillDownBottomSheet().apply {
                arguments = Bundle().apply { putString(ARG_DAY, day) }
            }
    }
}
