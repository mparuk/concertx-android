package com.example.concertx.fragment

import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.concertx.ConcertDetailActivity
import com.example.concertx.PaymentActivity
import com.example.concertx.R
import com.example.concertx.RefundStatusActivity
import com.example.concertx.TicketCancellationActivity
import com.example.concertx.adapter.RefundHistoryAdapter
import com.example.concertx.adapter.TransactionAdapter
import com.example.concertx.auth.SessionManager
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.DialogCancelRefundBinding
import com.example.concertx.databinding.DialogProceedPaymentBinding
import com.example.concertx.databinding.DialogRefundDestinationBinding
import com.example.concertx.databinding.DialogUpdateQuantityBinding
import com.example.concertx.databinding.FragmentTransactionBinding
import com.example.concertx.model.TransactionItem
import com.example.concertx.ui.AuthUi
import com.example.concertx.utils.RefundHistoryManager
import com.example.concertx.utils.RefundRecord
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TransactionFragment : Fragment(R.layout.fragment_transaction) {
    private var _binding: FragmentTransactionBinding? = null
    private val binding get() = requireNotNull(_binding)

    private lateinit var database: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var adapter: TransactionAdapter
    private lateinit var refundAdapter: RefundHistoryAdapter
    private var showingRefundHistory = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentTransactionBinding.bind(view)
        AuthUi.applyHeaderTopInset(binding.transactionHeader, 40)

        database = DatabaseHelper(requireContext())
        sessionManager = SessionManager(requireContext())

        adapter = TransactionAdapter(
            items = emptyList(),
            onUpdateClick = { item -> showUpdateQuantityBottomSheet(item) },
            onDeleteClick = { item -> confirmDelete(item) },
        )
        refundAdapter = RefundHistoryAdapter(emptyList())

        binding.transactionRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.transactionRecyclerView.adapter = adapter

        binding.tabActiveTickets.setOnClickListener { switchTab(false) }
        binding.tabRefundHistory.setOnClickListener { switchTab(true) }

        loadTransactions()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) {
            loadTransactions()
        }
    }

    private fun switchTab(showRefunds: Boolean) {
        showingRefundHistory = showRefunds
        val context = requireContext()
        if (showRefunds) {
            binding.tabRefundHistory.setBackgroundResource(R.drawable.bg_zone_active)
            binding.tabRefundHistory.setTextColor(ContextCompat.getColor(context, R.color.white))
            binding.tabActiveTickets.setBackgroundResource(R.drawable.bg_zone_inactive)
            binding.tabActiveTickets.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            binding.transactionRecyclerView.adapter = refundAdapter
        } else {
            binding.tabActiveTickets.setBackgroundResource(R.drawable.bg_zone_active)
            binding.tabActiveTickets.setTextColor(ContextCompat.getColor(context, R.color.white))
            binding.tabRefundHistory.setBackgroundResource(R.drawable.bg_zone_inactive)
            binding.tabRefundHistory.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            binding.transactionRecyclerView.adapter = adapter
        }
        loadTransactions()
    }

    private fun loadTransactions() {
        val userId = sessionManager.getLoggedInUserId()
        if (showingRefundHistory) {
            val refunds = if (userId != -1) RefundHistoryManager.getRefundRecords(requireContext(), userId) else emptyList()
            refundAdapter.updateData(refunds)
            if (refunds.isEmpty()) {
                binding.transactionRecyclerView.visibility = View.GONE
                binding.transactionEmptyText.text = "You don't have any refund history yet."
                binding.transactionEmptyText.visibility = View.VISIBLE
            } else {
                binding.transactionRecyclerView.visibility = View.VISIBLE
                binding.transactionEmptyText.visibility = View.GONE
            }
            return
        }

        val list = if (userId != -1) database.getTransactionsByUser(userId) else emptyList()
        adapter.updateData(list)

        if (list.isEmpty()) {
            binding.transactionRecyclerView.visibility = View.GONE
            binding.transactionEmptyText.text = "You don't have any transactions yet."
            binding.transactionEmptyText.visibility = View.VISIBLE
        } else {
            binding.transactionRecyclerView.visibility = View.VISIBLE
            binding.transactionEmptyText.visibility = View.GONE
        }
    }

    private fun showUpdateQuantityBottomSheet(item: TransactionItem) {
        val context = requireContext()
        val sheet = BottomSheetDialog(context)
        val sheetBinding = DialogUpdateQuantityBinding.inflate(layoutInflater)
        sheet.setContentView(sheetBinding.root)

        val formatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID")).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }

        val oldQty = item.quantity
        val unitPrice = item.price.toLong()
        val oldTotal = unitPrice * oldQty

        sheetBinding.sheetTitle.text = item.title
        sheetBinding.sheetVenueDate.text = "${item.venue} · ${formatSheetDate(item.date)}"
        sheetBinding.sheetUnitPrice.text = "${formatter.format(unitPrice)} / ticket"

        val imageName = item.image.trim().substringAfterLast('/').substringBeforeLast('.').lowercase(Locale.ROOT)
        val imageId = if (imageName.isNotEmpty()) resources.getIdentifier(imageName, "drawable", context.packageName) else 0
        if (imageId != 0) {
            sheetBinding.sheetPoster.setImageResource(imageId)
        } else {
            sheetBinding.sheetPoster.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        sheetBinding.tvPreviousTotalLabel.text = "Previous Total ($oldQty ${if (oldQty == 1) "ticket" else "tickets"})"
        sheetBinding.tvPreviousTotal.text = formatter.format(oldTotal)
        sheetBinding.tvPreviousTotal.paintFlags = sheetBinding.tvPreviousTotal.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG

        fun updatePricePreview(qty: Int?) {
            if (qty == null || qty <= 0) {
                sheetBinding.tvNewTotal.text = formatter.format(0)
                sheetBinding.rowPriceDifference.visibility = View.GONE
                sheetBinding.tvPriceDifferenceNote.visibility = View.GONE
                return
            }
            val newTotal = unitPrice * qty
            sheetBinding.tvNewTotal.text = formatter.format(newTotal)
            when {
                qty > oldQty -> {
                    val diff = newTotal - oldTotal
                    sheetBinding.rowPriceDifference.visibility = View.VISIBLE
                    sheetBinding.tvPriceDifferenceNote.visibility = View.GONE
                    sheetBinding.tvPriceDifferenceLabel.text = "Additional Payment"
                    sheetBinding.tvPriceDifference.text = "+${formatter.format(diff)}"
                    sheetBinding.tvPriceDifference.setTextColor(ContextCompat.getColor(context, R.color.soft_green_text))
                }
                qty < oldQty -> {
                    val reducedQty = oldQty - qty
                    val baseRefund = reducedQty * unitPrice
                    val adminFee = (baseRefund * 0.10).toLong()
                    val netRefund = baseRefund - adminFee
                    sheetBinding.rowPriceDifference.visibility = View.VISIBLE
                    sheetBinding.tvPriceDifferenceNote.visibility = View.VISIBLE
                    sheetBinding.tvPriceDifferenceLabel.text = "Estimated Refund (after 10% fee)"
                    sheetBinding.tvPriceDifference.text = "-${formatter.format(netRefund)}"
                    sheetBinding.tvPriceDifference.setTextColor(Color.parseColor("#D97706"))
                    sheetBinding.tvPriceDifferenceNote.text = "10% cancellation fee: ${formatter.format(adminFee)}"
                }
                else -> {
                    sheetBinding.rowPriceDifference.visibility = View.GONE
                    sheetBinding.tvPriceDifferenceNote.visibility = View.GONE
                }
            }
        }

        sheetBinding.etSheetQuantity.setText(oldQty.toString())
        updatePricePreview(oldQty)

        sheetBinding.etSheetQuantity.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                sheetBinding.etSheetQuantity.error = null
                updatePricePreview(s?.toString()?.trim()?.toIntOrNull())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        sheetBinding.btnDecrementQty.setOnClickListener {
            val current = sheetBinding.etSheetQuantity.text.toString().trim().toIntOrNull() ?: oldQty
            if (current > 1) {
                val next = current - 1
                sheetBinding.etSheetQuantity.setText(next.toString())
                sheetBinding.etSheetQuantity.setSelection(sheetBinding.etSheetQuantity.length())
            }
        }

        sheetBinding.btnIncrementQty.setOnClickListener {
            val current = sheetBinding.etSheetQuantity.text.toString().trim().toIntOrNull() ?: 0
            val next = current + 1
            sheetBinding.etSheetQuantity.setText(next.toString())
            sheetBinding.etSheetQuantity.setSelection(sheetBinding.etSheetQuantity.length())
        }

        sheetBinding.btnCloseSheet.setOnClickListener { sheet.dismiss() }
        sheetBinding.btnCancelSheet.setOnClickListener { sheet.dismiss() }

        sheetBinding.btnConfirmUpdate.setOnClickListener {
            val raw = sheetBinding.etSheetQuantity.text.toString().trim()
            val newQty = raw.toIntOrNull()
            if (raw.isEmpty() || newQty == null || newQty <= 0) {
                sheetBinding.etSheetQuantity.error = "Minimum 1 ticket"
                return@setOnClickListener
            }
            if (newQty == oldQty) {
                Toast.makeText(context, "Quantity unchanged", Toast.LENGTH_SHORT).show()
                sheet.dismiss()
                return@setOnClickListener
            }

            if (newQty > oldQty) {
                val additionalQty = newQty - oldQty
                val additionalAmount = additionalQty * unitPrice
                val proceedBinding = DialogProceedPaymentBinding.inflate(layoutInflater)
                proceedBinding.dialogProceedMessage.text =
                    "You are adding $additionalQty ticket(s). Additional payment of ${formatter.format(additionalAmount)} is required before your ticket quantity is updated."
                proceedBinding.dialogAdditionalTickets.text = "+$additionalQty ${if (additionalQty == 1) "Ticket" else "Tickets"}"
                proceedBinding.dialogAdditionalAmount.text = formatter.format(additionalAmount)

                val proceedDialog = AlertDialog.Builder(context)
                    .setView(proceedBinding.root)
                    .create()
                proceedDialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

                proceedBinding.dialogProceedCancelButton.setOnClickListener { proceedDialog.dismiss() }
                proceedBinding.dialogProceedConfirmButton.setOnClickListener {
                    proceedDialog.dismiss()
                    sheet.dismiss()
                    startActivity(
                        Intent(context, PaymentActivity::class.java).apply {
                            putExtra(PaymentActivity.EXTRA_IS_UPDATE_MODE, true)
                            putExtra(PaymentActivity.EXTRA_UPDATE_TRANSACTION_ID, item.transactionId)
                            putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, item.concertId)
                            putExtra(PaymentActivity.EXTRA_CONCERT_TITLE, item.title)
                            putExtra(PaymentActivity.EXTRA_NEW_QUANTITY, newQty)
                            putExtra(PaymentActivity.EXTRA_ADDITIONAL_QTY, additionalQty)
                            putExtra(PaymentActivity.EXTRA_TOTAL_PRICE, additionalAmount)
                        },
                    )
                }
                proceedDialog.show()
            } else {
                showRefundDialog(
                    item = item,
                    newQty = newQty,
                    onPartialConfirmed = { sheet.dismiss() },
                )
            }
        }

        sheet.show()
    }

    private fun formatSheetDate(dateString: String): String = try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
        outputFormat.format(inputFormat.parse(dateString) ?: Date())
    } catch (_: Exception) {
        dateString
    }

    private fun confirmDelete(item: TransactionItem) {
        startActivity(
            Intent(requireContext(), TicketCancellationActivity::class.java).apply {
                putExtra(TicketCancellationActivity.EXTRA_TRANSACTION_ID, item.transactionId)
                putExtra(TicketCancellationActivity.EXTRA_CONCERT_ID, item.concertId)
                putExtra(TicketCancellationActivity.EXTRA_QUANTITY, item.quantity)
            },
        )
    }

    private fun showRefundDialog(
        item: TransactionItem,
        newQty: Int?,
        onPartialConfirmed: () -> Unit,
    ) {
        val context = requireContext()
        val isPartial = newQty != null && newQty < item.quantity
        val targetQty = if (isPartial) (item.quantity - newQty!!) else item.quantity
        val baseRefund = item.price.toLong() * targetQty
        val adminFee = (baseRefund * 0.10).toLong()
        val netRefund = baseRefund - adminFee

        val formatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID")).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }

        val dialogBinding = DialogCancelRefundBinding.inflate(layoutInflater)
        dialogBinding.dialogOriginalAmount.text = formatter.format(baseRefund)
        dialogBinding.dialogFeeAmount.text = "- ${formatter.format(adminFee)}"
        dialogBinding.dialogRefundAmount.text = formatter.format(netRefund)

        val dialog = AlertDialog.Builder(context)
            .setView(dialogBinding.root)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        dialogBinding.dialogKeepTicketButton.setOnClickListener { dialog.dismiss() }
        dialogBinding.dialogConfirmCancelButton.setOnClickListener {
            dialog.dismiss()
            showRefundDestinationDialog(
                item = item,
                netRefund = netRefund,
                isFullCancel = !isPartial,
                newQty = newQty,
                onPartialConfirmed = onPartialConfirmed,
            )
        }
        dialog.show()
    }

    private fun showRefundDestinationDialog(
        item: TransactionItem,
        netRefund: Long,
        isFullCancel: Boolean,
        newQty: Int?,
        onPartialConfirmed: () -> Unit,
    ) {
        val context = requireContext()
        val destSheet = BottomSheetDialog(context)
        val destBinding = DialogRefundDestinationBinding.inflate(layoutInflater)
        destSheet.setContentView(destBinding.root)

        val formatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID")).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }

        destBinding.tvNetRefundSubtitle.text = "Net Refund: ${formatter.format(netRefund)}"

        val user = database.getUserById(sessionManager.getLoggedInUserId())
        if (user != null) {
            destBinding.etRefundAccount.setText(user.phoneNumber)
            destBinding.etAccountHolder.setText(user.username)
        }

        destBinding.rgRefundMethod.setOnCheckedChangeListener { _, checkedId ->
            destBinding.etRefundAccount.error = null
            if (checkedId == R.id.rbBankTransfer) {
                destBinding.etRefundAccount.hint = "Enter bank account number"
            } else {
                destBinding.etRefundAccount.hint = "Enter registered phone number (e.g., 0812...)"
            }
        }

        destBinding.btnCloseRefundDest.setOnClickListener { destSheet.dismiss() }
        destBinding.btnCancelRefundDest.setOnClickListener { destSheet.dismiss() }

        destBinding.btnConfirmRefundDest.setOnClickListener {
            val checkedId = destBinding.rgRefundMethod.checkedRadioButtonId
            if (checkedId == -1) {
                Toast.makeText(context, "Please select a refund method", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isBank = checkedId == R.id.rbBankTransfer
            val methodName = when (checkedId) {
                R.id.rbGopay -> "GoPay"
                R.id.rbDana -> "DANA"
                R.id.rbOvo -> "OVO"
                else -> "Bank Transfer"
            }

            val account = destBinding.etRefundAccount.text.toString().trim()
            val holder = destBinding.etAccountHolder.text.toString().trim()

            val minDigits = if (isBank) 8 else 10
            if (account.isEmpty() || !account.all(Char::isDigit) || account.length < minDigits) {
                destBinding.etRefundAccount.error = "Enter a valid number (min $minDigits digits)"
                return@setOnClickListener
            }

            if (holder.isEmpty()) {
                destBinding.etAccountHolder.error = "Account holder name is required"
                return@setOnClickListener
            }

            val maskedAccount = if (account.length >= 4) {
                "••••${account.takeLast(4)}"
            } else {
                account
            }

            val userId = sessionManager.getLoggedInUserId()
            if (isFullCancel) {
                if (database.deleteTransaction(item.transactionId)) {
                    destSheet.dismiss()
                    val subtitle = "${item.title} · ${item.quantity} ${if (item.quantity == 1) "Ticket" else "Tickets"}"
                    RefundHistoryManager.addRefundRecord(
                        context,
                        userId,
                        RefundRecord(
                            concertTitle = item.title,
                            date = formatSheetDate(item.date),
                            method = methodName,
                            maskedAccount = maskedAccount,
                            netRefund = netRefund,
                            isFullCancel = true,
                        ),
                    )
                    loadTransactions()
                    startActivity(
                        Intent(context, RefundStatusActivity::class.java).apply {
                            putExtra(RefundStatusActivity.EXTRA_IS_FULL_CANCEL, true)
                            putExtra(RefundStatusActivity.EXTRA_SUBTITLE, subtitle)
                            putExtra(RefundStatusActivity.EXTRA_NET_REFUND, netRefund)
                            putExtra(RefundStatusActivity.EXTRA_METHOD, methodName)
                            putExtra(RefundStatusActivity.EXTRA_MASKED_ACCOUNT, maskedAccount)
                        },
                    )
                } else {
                    Toast.makeText(context, "Failed to cancel order", Toast.LENGTH_SHORT).show()
                }
            } else {
                val targetQty = newQty ?: return@setOnClickListener
                if (database.updateTransactionQuantity(item.transactionId, targetQty)) {
                    destSheet.dismiss()
                    onPartialConfirmed()
                    val subtitle = "${item.title} · Reduced from ${item.quantity} to $targetQty Tickets"
                    RefundHistoryManager.addRefundRecord(
                        context,
                        userId,
                        RefundRecord(
                            concertTitle = item.title,
                            date = formatSheetDate(item.date),
                            method = methodName,
                            maskedAccount = maskedAccount,
                            netRefund = netRefund,
                            isFullCancel = false,
                        ),
                    )
                    loadTransactions()
                    startActivity(
                        Intent(context, RefundStatusActivity::class.java).apply {
                            putExtra(RefundStatusActivity.EXTRA_IS_FULL_CANCEL, false)
                            putExtra(RefundStatusActivity.EXTRA_SUBTITLE, subtitle)
                            putExtra(RefundStatusActivity.EXTRA_NET_REFUND, netRefund)
                            putExtra(RefundStatusActivity.EXTRA_METHOD, methodName)
                            putExtra(RefundStatusActivity.EXTRA_MASKED_ACCOUNT, maskedAccount)
                        },
                    )
                } else {
                    Toast.makeText(context, "Failed to update quantity", Toast.LENGTH_SHORT).show()
                }
            }
        }

        destSheet.show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
