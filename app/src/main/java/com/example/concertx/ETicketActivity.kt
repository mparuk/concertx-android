package com.example.concertx

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.ActivityETicketBinding
import com.example.concertx.model.Concert
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.text.NumberFormat
import java.util.Locale

class ETicketActivity : AppCompatActivity() {
    private lateinit var binding: ActivityETicketBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityETicketBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val concertId = intent.getIntExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, 1)
        val quantity = intent.getIntExtra(ConcertDetailActivity.EXTRA_QUANTITY, 1)
        val zone = intent.getStringExtra(ConcertDetailActivity.EXTRA_SELECTED_ZONE).orEmpty()
        val orderId = intent.getStringExtra(PaymentActivity.EXTRA_ORDER_ID).orEmpty()
        val transactionId = intent.getLongExtra(PaymentActivity.EXTRA_TRANSACTION_ID, -1L)
        val concert: Concert = DatabaseHelper(this).getConcertById(concertId) ?: run {
            Toast.makeText(this, "Ticket details not found", Toast.LENGTH_SHORT).show(); finish(); return
        }

        binding.ticketOrderId.text = "$orderId · Transaction #$transactionId"
        binding.ticketConcert.text = "Concert: ${concert.artist} – ${concert.title}"
        binding.ticketVenue.text = "Venue: ${concert.venue}, ${concert.city}"
        binding.ticketDate.text = "Date: ${concert.date}"
        binding.ticketQuantityZone.text = "Tickets: $quantity · $zone"
        binding.ticketPaidAmount.text = "Paid: ${formatRupiah(concert.price.toLong() * quantity)}"
        binding.ticketQr.setImageBitmap(createQr("ConcertX|$orderId|TX:$transactionId|C:$concertId|Q:$quantity|Z:$zone"))
        binding.ticketHomeButton.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK))
            finish()
        }
    }

    private fun createQr(value: String): Bitmap {
        val matrix = QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, 420, 420)
        return Bitmap.createBitmap(420, 420, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until 420) for (y in 0 until 420) {
                setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
    }

    private fun formatRupiah(value: Number) = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        .apply { maximumFractionDigits = 0; minimumFractionDigits = 0 }.format(value)
}
