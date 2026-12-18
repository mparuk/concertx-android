package com.example.concertx

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.ActivityPaymentBinding
import com.example.concertx.model.Concert
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

class PaymentActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPaymentBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var concert: Concert
    private lateinit var orderId: String
    private var timer: CountDownTimer? = null
    private var transactionId: Long = -1L
    private val concertId get() = intent.getIntExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, 1)
    private val quantity get() = intent.getIntExtra(ConcertDetailActivity.EXTRA_QUANTITY, 1)
    private val userId get() = intent.getIntExtra(CheckoutActivity.EXTRA_USER_ID, 1)
    private val zone get() = intent.getStringExtra(ConcertDetailActivity.EXTRA_SELECTED_ZONE).orEmpty()
    private val method get() = intent.getStringExtra(CheckoutActivity.EXTRA_PAYMENT_METHOD) ?: CheckoutActivity.METHOD_GOPAY
    private val isUpdateMode get() = intent.getBooleanExtra(EXTRA_IS_UPDATE_MODE, false)
    private val updateTransactionId get() = intent.getIntExtra(EXTRA_UPDATE_TRANSACTION_ID, -1)
    private val newQuantity get() = intent.getIntExtra(EXTRA_NEW_QUANTITY, 1)
    private val additionalQty get() = intent.getIntExtra(EXTRA_ADDITIONAL_QTY, 1)
    private val updateTotalPrice get() = intent.getLongExtra(EXTRA_TOTAL_PRICE, 0L)
    private val updateConcertTitle get() = intent.getStringExtra(EXTRA_CONCERT_TITLE).orEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)
        com.example.concertx.ui.AuthUi.configureEdgeToEdge(window, binding.root, binding.paymentHeader, 48)
        dbHelper = DatabaseHelper(this)
        concert = dbHelper.getConcertById(concertId) ?: run {
            Toast.makeText(this, "Concert not found", Toast.LENGTH_SHORT).show(); finish(); return
        }
        orderId = "#TRX-${UUID.randomUUID().toString().replace("-", "").take(10).uppercase(Locale.ROOT)}"
        showPaymentDetails()
        startPaymentTimer()
        binding.paymentBack.setOnClickListener { finish() }
        binding.paymentCompletedButton.setOnClickListener { completePayment() }
        binding.copyAccountButton.setOnClickListener { copyAccountNumber() }
    }

    private fun showPaymentDetails() {
        val total = if (isUpdateMode) updateTotalPrice else concert.price.toLong() * quantity
        val displayQty = if (isUpdateMode) additionalQty else quantity
        binding.paymentOrderId.text = orderId
        binding.paymentTotal.text = formatRupiah(total)
        binding.paymentMethodTitle.text = if (isUpdateMode) "Additional Payment · $method" else method
        val account = "88012${userId.toString().padStart(4, '0')}${concertId.toString().padStart(4, '0')}${displayQty.toString().padStart(3, '0')}"
        binding.virtualAccountNumber.text = account.chunked(4).joinToString(" ")
        when {
            isUpdateMode -> {
                val title = updateConcertTitle.ifBlank { concert.title }
                binding.instructionLabel.text = "Additional Payment for $additionalQty ticket(s) · $title"
                binding.paymentInstructions.text = "How to Pay\n\n1. Open $method or your supported e-wallet / m-Banking app.\n2. Pay ${formatRupiah(total)} for $additionalQty additional ticket(s).\n3. Tap Confirm Payment Completed to update your ticket quantity to $newQuantity."
            }
            method == CheckoutActivity.METHOD_BCA -> {
                binding.virtualAccountPanel.visibility = android.view.View.VISIBLE
                binding.instructionLabel.text = "Automatic verification · BCA Virtual Account"
                binding.paymentInstructions.text = "How to Pay\n\n1. Open m-Banking or an ATM and choose m-Transfer.\n2. Enter the Virtual Account number above.\n3. Check the amount and complete your payment."
            }
            method == CheckoutActivity.METHOD_QRIS -> {
                binding.qrisPanel.visibility = android.view.View.VISIBLE
                binding.instructionLabel.text = "QRIS order code · Demo"
                binding.qrisCode.setImageBitmap(createQr("ConcertX|$orderId|${formatRupiah(total)}|$displayQty"))
                binding.paymentInstructions.text = "QR code order ini hanya untuk identifikasi pesanan pada demo lokal dan belum dapat dipindai sebagai QR pembayaran bank atau e-wallet. Konfirmasi pembayaran di layar ini mensimulasikan pembayaran berhasil."
            }
            else -> {
                binding.instructionLabel.text = "GoPay · E-Wallet"
                binding.paymentInstructions.text = "How to Pay\n\n1. Open GoPay or a supported e-wallet app.\n2. Choose transfer or payment.\n3. Pay ${formatRupiah(total)} before the timer ends."
            }
        }
    }

    private fun startPaymentTimer() {
        timer = object : CountDownTimer(PAYMENT_WINDOW_MS, 1_000L) {
            override fun onTick(millisUntilFinished: Long) {
                val minutes = millisUntilFinished / 60_000
                val seconds = (millisUntilFinished % 60_000) / 1_000
                binding.countdownText.text = "%02d:%02d".format(minutes, seconds)
            }
            override fun onFinish() {
                binding.countdownText.text = "Expired"
                binding.paymentCompletedButton.isEnabled = false
                Toast.makeText(this@PaymentActivity, "Payment time expired", Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun copyAccountNumber() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Virtual Account", binding.virtualAccountNumber.text))
        Toast.makeText(this, "Virtual Account copied", Toast.LENGTH_SHORT).show()
    }

    private fun createQr(value: String): Bitmap {
        val size = 360
        val matrix = QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, size, size)
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until size) for (y in 0 until size) {
                setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
    }

    private fun completePayment() {
        if (isUpdateMode) {
            if (updateTransactionId <= 0 || newQuantity <= 0) {
                Toast.makeText(this, "Invalid ticket update data", Toast.LENGTH_SHORT).show()
                return
            }
            val updated = dbHelper.updateTransactionQuantity(updateTransactionId, newQuantity)
            if (!updated) {
                Toast.makeText(this, "Failed to update ticket quantity", Toast.LENGTH_SHORT).show()
                return
            }
            timer?.cancel()
            binding.paymentCompletedButton.isEnabled = false
            Toast.makeText(
                this,
                "Additional payment successful! Ticket updated to $newQuantity tickets.",
                Toast.LENGTH_SHORT,
            ).show()
            finish()
            return
        }

        if (transactionId != -1L) return
        if (quantity <= 0) {
            Toast.makeText(this, "Invalid ticket quantity", Toast.LENGTH_SHORT).show(); return
        }
        try {
            transactionId = dbHelper.purchaseTicket(userId, concertId, quantity)
        } catch (_: Exception) {
            transactionId = -1L
        }
        if (transactionId < 0L) {
            Toast.makeText(this, "Purchase failed. Check attendee and available stock.", Toast.LENGTH_LONG).show()
            return
        }
        timer?.cancel()
        binding.paymentCompletedButton.isEnabled = false
        Toast.makeText(this, "Ticket purchased successfully!", Toast.LENGTH_SHORT).show()
        startActivity(Intent(this, PaymentSuccessActivity::class.java).apply { putOrderExtras() })
        finish()
    }

    private fun showSuccessDialog() {
        AlertDialog.Builder(this)
            .setTitle("Payment Successful!")
            .setMessage("${concert.title}\n${concert.venue}\n${quantity} ticket(s) · $zone\nPaid ${formatRupiah(concert.price.toLong() * quantity)}")
            .setPositiveButton("View E-Ticket & QR") { _, _ ->
                startActivity(Intent(this, ETicketActivity::class.java).apply { putOrderExtras() })
                finish()
            }
            .setNegativeButton("Back to Home") { _, _ ->
                startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK))
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun Intent.putOrderExtras() {
        putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concertId)
        putExtra(ConcertDetailActivity.EXTRA_QUANTITY, quantity)
        putExtra(ConcertDetailActivity.EXTRA_SELECTED_ZONE, zone)
        putExtra(CheckoutActivity.EXTRA_USER_ID, userId)
        putExtra(CheckoutActivity.EXTRA_PAYMENT_METHOD, method)
        putExtra(EXTRA_ORDER_ID, orderId)
        putExtra(EXTRA_TRANSACTION_ID, transactionId)
    }

    private fun formatRupiah(value: Number) = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        .apply { maximumFractionDigits = 0; minimumFractionDigits = 0 }.format(value)

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ORDER_ID = "ORDER_ID"
        const val EXTRA_TRANSACTION_ID = "TRANSACTION_ID"
        const val EXTRA_IS_UPDATE_MODE = "isUpdateMode"
        const val EXTRA_UPDATE_TRANSACTION_ID = "transactionId"
        const val EXTRA_CONCERT_TITLE = "concertTitle"
        const val EXTRA_NEW_QUANTITY = "newQuantity"
        const val EXTRA_ADDITIONAL_QTY = "additionalQty"
        const val EXTRA_TOTAL_PRICE = "totalPrice"
        private const val PAYMENT_WINDOW_MS = 15 * 60 * 1_000L
    }
}
