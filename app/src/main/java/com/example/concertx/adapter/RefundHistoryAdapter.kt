package com.example.concertx.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.databinding.ItemRefundHistoryBinding
import com.example.concertx.utils.RefundRecord
import java.text.NumberFormat
import java.util.Locale

class RefundHistoryAdapter(
    private var items: List<RefundRecord>,
) : RecyclerView.Adapter<RefundHistoryAdapter.RefundViewHolder>() {

    private val formatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    class RefundViewHolder(val binding: ItemRefundHistoryBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RefundViewHolder {
        val binding = ItemRefundHistoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return RefundViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RefundViewHolder, position: Int) {
        val record = items[position]
        val b = holder.binding
        b.refundItemTitle.text = record.concertTitle
        b.refundItemDate.text = record.date
        b.refundItemDestination.text = "${record.method} (${record.maskedAccount})"
        b.refundItemAmount.text = formatter.format(record.netRefund)
        b.refundItemStatus.text = record.status
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<RefundRecord>) {
        items = newItems
        notifyDataSetChanged()
    }
}
