package com.example.concertx.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.databinding.ItemTransactionBinding
import com.example.concertx.model.TransactionItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TransactionAdapter(
    private var items: List<TransactionItem>,
    private val onUpdateClick: (TransactionItem) -> Unit,
    private val onDeleteClick: (TransactionItem) -> Unit,
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    class TransactionViewHolder(val binding: ItemTransactionBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val binding = ItemTransactionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return TransactionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val item = items[position]
        val b = holder.binding

        b.transactionTitle.text = item.title
        b.transactionVenue.text = item.venue
        b.transactionDate.text = formatDate(item.date)
        b.transactionQuantity.text = "Quantity: ${item.quantity}"
        b.transactionPaidBadge.text = "PAID  ·  ${item.quantity} ${if (item.quantity == 1) "Ticket" else "Tickets"}"
        b.editQuantityInput.setText(item.quantity.toString())
        b.editQuantityInput.error = null

        val imageName = item.image.trim()
            .substringAfterLast('/')
            .substringBeforeLast('.')
            .lowercase(Locale.ROOT)
        val imageId = if (imageName.isNotEmpty()) {
            b.root.context.resources.getIdentifier(imageName, "drawable", b.root.context.packageName)
        } else {
            0
        }
        if (imageId != 0) {
            b.transactionPoster.setImageResource(imageId)
        } else {
            b.transactionPoster.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        b.updateTransactionButton.setOnClickListener {
            onUpdateClick(item)
        }

        b.deleteTransactionButton.setOnClickListener {
            onDeleteClick(item)
        }
        b.viewTransactionTicketButton.setOnClickListener {
            b.root.context.startActivity(android.content.Intent(b.root.context, com.example.concertx.ETicketActivity::class.java).apply {
                putExtra(com.example.concertx.ConcertDetailActivity.EXTRA_CONCERT_ID, item.concertId)
                putExtra(com.example.concertx.ConcertDetailActivity.EXTRA_QUANTITY, item.quantity)
                putExtra(com.example.concertx.ConcertDetailActivity.EXTRA_SELECTED_ZONE, "Festival")
                putExtra(com.example.concertx.CheckoutActivity.EXTRA_USER_ID, item.userId)
                putExtra(com.example.concertx.PaymentActivity.EXTRA_TRANSACTION_ID, item.transactionId.toLong())
            })
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<TransactionItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    private fun formatDate(dateString: String): String = try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
        outputFormat.format(inputFormat.parse(dateString) ?: Date())
    } catch (_: Exception) {
        dateString
    }
}
