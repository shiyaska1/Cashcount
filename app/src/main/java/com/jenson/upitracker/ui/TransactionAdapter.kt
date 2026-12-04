package com.jenson.upitracker.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.jenson.upitracker.data.Transaction
import com.jenson.upitracker.databinding.ItemTransactionBinding
import com.jenson.upitracker.util.CurrencyUtils
import com.jenson.upitracker.util.DateUtils

class TransactionAdapter : ListAdapter<Transaction, TransactionAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    class VH(private val binding: ItemTransactionBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: Transaction) {
            binding.textTime.text = DateUtils.formatTime(item.timestamp)
            binding.textAmount.text = CurrencyUtils.format(item.amount)
            binding.textCounterparty.text = item.counterparty
                ?: item.bank
                ?: "Unknown"
            binding.textRef.text = item.upiRef?.let { "Ref: $it" } ?: "Ref: —"
            binding.textBank.text = item.bank ?: item.sender
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Transaction>() {
            override fun areItemsTheSame(old: Transaction, new: Transaction) = old.id == new.id
            override fun areContentsTheSame(old: Transaction, new: Transaction) = old == new
        }
    }
}
