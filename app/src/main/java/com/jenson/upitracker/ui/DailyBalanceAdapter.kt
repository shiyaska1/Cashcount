package com.jenson.upitracker.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.jenson.upitracker.R
import com.jenson.upitracker.data.DailyBalance
import com.jenson.upitracker.databinding.ItemDailyBalanceBinding
import com.jenson.upitracker.util.CurrencyUtils
import com.jenson.upitracker.util.DateUtils

class DailyBalanceAdapter(
    private val onClick: (DailyBalance) -> Unit
) : ListAdapter<DailyBalance, DailyBalanceAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemDailyBalanceBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position), onClick)
    }

    class VH(private val binding: ItemDailyBalanceBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: DailyBalance, onClick: (DailyBalance) -> Unit) {
            val context = binding.root.context
            binding.textDate.text = DateUtils.formatDisplayDay(item.day)
            binding.textCount.text = "${item.count} txn${if (item.count == 1) "" else "s"}"
            binding.textIn.text = CurrencyUtils.format(item.totalIn)
            binding.textOut.text = CurrencyUtils.format(item.totalOut)
            binding.textBalance.text = CurrencyUtils.format(item.balance)
            binding.textBalance.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (item.balance >= 0) R.color.credit_green else R.color.debit_red
                )
            )
            binding.root.setOnClickListener { onClick(item) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<DailyBalance>() {
            override fun areItemsTheSame(old: DailyBalance, new: DailyBalance) = old.day == new.day
            override fun areContentsTheSame(old: DailyBalance, new: DailyBalance) = old == new
        }
    }
}
