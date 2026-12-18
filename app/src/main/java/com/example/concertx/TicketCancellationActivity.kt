package com.example.concertx

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.concertx.auth.SessionManager
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.ActivityTicketCancellationBinding
import com.example.concertx.ui.AuthUi
import com.example.concertx.utils.RefundHistoryManager
import com.example.concertx.utils.RefundRecord
import com.example.concertx.utils.ThemeManager
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TicketCancellationActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTicketCancellationBinding
    private lateinit var database: DatabaseHelper
    private var transactionId = -1
    private var concertId = -1
    private var quantity = 1
    private var netRefund = 0L
    private var isEWallet = true

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityTicketCancellationBinding.inflate(layoutInflater)
        setContentView(binding.root)
        AuthUi.configureEdgeToEdge(window, binding.root, binding.cancelHeader, 16)

        database = DatabaseHelper(this)
        transactionId = intent.getIntExtra(EXTRA_TRANSACTION_ID, -1)
        concertId = intent.getIntExtra(EXTRA_CONCERT_ID, -1)
        quantity = intent.getIntExtra(EXTRA_QUANTITY, 1).coerceAtLeast(1)

        val concert = database.getConcertById(concertId) ?: run {
            Toast.makeText(this, "Ticket not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        val user = database.getUserById(SessionManager(this).getLoggedInUserId())

        val totalPaid = concert.price.toLong() * quantity
        val adminFee = totalPaid / 10L
        netRefund = totalPaid - adminFee

        val formatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID")).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }

        binding.cancelConcertTitle.text = "${concert.artist} – ${concert.title}"
        binding.cancelVenueDate.text = "${concert.venue} · ${concert.date}"
        binding.cancelTicketCount.text = "$quantity ${if (quantity == 1) "Ticket" else "Tickets"}"

        val imageName = concert.image.trim().substringAfterLast('/').substringBeforeLast('.').lowercase(Locale.ROOT)
        val imageId = resources.getIdentifier(imageName, "drawable", packageName)
        if (imageId != 0) binding.cancelPoster.setImageResource(imageId)

        binding.cancelTotalPaid.text = formatter.format(totalPaid)
        binding.cancelAdminFee.text = "- ${formatter.format(adminFee)}"
        binding.cancelNetRefund.text = formatter.format(netRefund)
        binding.submitCancelButton.text = "Submit Cancellation & Claim ${formatter.format(netRefund)}"

        binding.refundProviderInput.setText("GoPay")
        binding.refundAccountNumberInput.setText(user?.phoneNumber.orEmpty())
        binding.refundHolderNameInput.setText(user?.username.orEmpty())

        binding.tabEWallet.setOnClickListener { selectRefundType(true) }
        binding.tabBankTransfer.setOnClickListener { selectRefundType(false) }
        binding.cancelBackButton.setOnClickListener { finish() }
        binding.submitCancelButton.setOnClickListener {
            submitCancellation(concert.title, concert.artist, concert.date)
        }
    }

    private fun selectRefundType(eWallet: Boolean) {
        isEWallet = eWallet
        if (eWallet) {
            binding.tabEWallet.setBackgroundResource(R.drawable.bg_zone_active)
            binding.tabEWallet.setTextColor(ContextCompat.getColor(this, R.color.white))
            binding.tabBankTransfer.setBackgroundResource(R.drawable.bg_zone_inactive)
            binding.tabBankTransfer.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            binding.refundProviderInput.setText("GoPay")
        } else {
            binding.tabBankTransfer.setBackgroundResource(R.drawable.bg_zone_active)
            binding.tabBankTransfer.setTextColor(ContextCompat.getColor(this, R.color.white))
            binding.tabEWallet.setBackgroundResource(R.drawable.bg_zone_inactive)
            binding.tabEWallet.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            binding.refundProviderInput.setText("BCA")
        }
    }

    private fun submitCancellation(title: String, artist: String, date: String) {
        val provider = binding.refundProviderInput.text.toString().trim()
        val account = binding.refundAccountNumberInput.text.toString().trim()
        val holder = binding.refundHolderNameInput.text.toString().trim()

        if (provider.isEmpty()) {
            binding.refundProviderInput.error = "Provider / Bank Name is required"
            return
        }
        val minDigits = if (isEWallet) 10 else 8
        if (account.isEmpty() || !account.all(Char::isDigit) || account.length < minDigits) {
            binding.refundAccountNumberInput.error = "Enter a valid number (min $minDigits digits)"
            return
        }
        if (holder.isEmpty()) {
            binding.refundHolderNameInput.error = "Account holder name is required"
            return
        }

        val maskedAccount = if (account.length >= 4) {
            "••••${account.takeLast(4)}"
        } else {
            account
        }

        AlertDialog.Builder(this)
            .setTitle("Confirm Cancellation")
            .setMessage("Cancel all $quantity ticket(s) permanently?")
            .setPositiveButton("Confirm") { _, _ ->
                if (!database.deleteTransaction(transactionId)) {
                    Toast.makeText(this, "Failed to cancel transaction", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val userId = SessionManager(this).getLoggedInUserId()
                val formattedDate = try {
                    val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val outFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
                    outFmt.format(inFmt.parse(date) ?: Date())
                } catch (_: Exception) {
                    date
                }

                RefundHistoryManager.addRefundRecord(
                    this,
                    userId,
                    RefundRecord(
                        concertTitle = title,
                        date = formattedDate,
                        method = provider,
                        maskedAccount = maskedAccount,
                        netRefund = netRefund,
                        isFullCancel = true,
                        status = "In Progress",
                    ),
                )

                startActivity(
                    Intent(this, RefundStatusActivity::class.java).apply {
                        putExtra(RefundStatusActivity.EXTRA_IS_FULL_CANCEL, true)
                        putExtra(
                            RefundStatusActivity.EXTRA_SUBTITLE,
                            "$artist – $title · $quantity ${if (quantity == 1) "Ticket" else "Tickets"}",
                        )
                        putExtra(RefundStatusActivity.EXTRA_NET_REFUND, netRefund)
                        putExtra(RefundStatusActivity.EXTRA_METHOD, provider)
                        putExtra(RefundStatusActivity.EXTRA_MASKED_ACCOUNT, maskedAccount)
                    },
                )
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    companion object {
        const val EXTRA_TRANSACTION_ID = "TRANSACTION_ID"
        const val EXTRA_CONCERT_ID = "CONCERT_ID"
        const val EXTRA_QUANTITY = "QUANTITY"
    }
}
