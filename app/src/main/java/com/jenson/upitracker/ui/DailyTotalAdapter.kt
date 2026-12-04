package com.jenson.upitracker.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.jenson.upitracker.data.DailyTotal
import com.jenson.upitracker.databinding.ItemDailyTotalBinding
import com.jenson.upitracker.util.CurrencyUtils
import com.jenson.upitracker.util.DateUtils

class DailyTotalAdapter(
    private val onClick: (DailyTotal) -> Unit
) : ListAdapter<DailyTotal, DailyTotalAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemDailyTotalBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position), onClick)
    }

    class VH(private val binding: ItemDailyTotalBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: DailyTotal, onClick: (DailyTotal) -> Unit) {
            binding.textDate.text = DateUtils.formatDisplayDay(item.day)
            binding.textCount.text = "${item.count} txn${if (item.count == 1) "" else "s"}"
            binding.textAmount.text = CurrencyUtils.format(item.total)
            binding.root.setOnClickListener { onClick(item) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<DailyTotal>() {
            override fun areItemsTheSame(old: DailyTotal, new: DailyTotal) = old.day == new.day
            override fun areContentsTheSame(old: DailyTotal, new: DailyTotal) = old == new
        }
    }
}
