package com.example.concertx

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.ActivityCheckoutBinding
import com.example.concertx.model.Concert
import com.example.concertx.model.User
import java.text.NumberFormat
import java.util.Locale

class CheckoutActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCheckoutBinding
    private lateinit var concert: Concert
    private lateinit var attendee: User
    private val concertId get() = intent.getIntExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, 1)
    private val quantity get() = intent.getIntExtra(ConcertDetailActivity.EXTRA_QUANTITY, 1)
    private val zone get() = intent.getStringExtra(ConcertDetailActivity.EXTRA_SELECTED_ZONE).orEmpty()
    private val userId: Int get() = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        .getInt(KEY_USER_ID, 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        com.example.concertx.ui.AuthUi.configureEdgeToEdge(window, binding.root, binding.checkoutHeader, 48)
        if (quantity <= 0) { finish(); return }

        val db = DatabaseHelper(this)
        db.seedDummyConcertIfEmpty()
        concert = db.getConcertById(concertId) ?: run {
            Toast.makeText(this, "Concert not found", Toast.LENGTH_SHORT).show(); finish(); return
        }
        attendee = db.getUserById(userId) ?: run {
            Toast.makeText(this, "Attendee details not found", Toast.LENGTH_SHORT).show(); finish(); return
        }
        showSummary()
        binding.checkoutBack.setOnClickListener { finish() }
        binding.paymentMethodGroup.check(R.id.paymentGopay)
        binding.confirmPayButton.setOnClickListener { confirmAndPay() }
    }

    private fun showSummary() {
        binding.checkoutTitle.text = "${concert.artist} – ${concert.title}"
        binding.checkoutVenueDate.text = "${concert.venue}, ${concert.city} · ${concert.date}"
        binding.checkoutQuantityZone.text = "$quantity ${if (quantity == 1) "Ticket" else "Tickets"} · $zone"
        posterId(concert.image)?.let(binding.checkoutPoster::setImageResource)
        binding.attendeeName.text = attendee.username
        binding.attendeeEmail.text = attendee.email
        binding.attendeePhone.text = attendee.phoneNumber
        val total = concert.price.toLong() * quantity
        binding.ticketBreakdown.text = "Ticket Price ($quantity × ${formatRupiah(concert.price)})"
        binding.ticketBreakdownAmount.text = formatRupiah(total)
        binding.serviceFee.text = "Service Fee"
        binding.checkoutTotal.text = formatRupiah(total)
        binding.bottomTotal.text = "Total Amount\n${formatRupiah(total)}"
    }

    private fun confirmAndPay() {
        val method = when (binding.paymentMethodGroup.checkedRadioButtonId) {
            R.id.paymentGopay -> METHOD_GOPAY
            R.id.paymentBca -> METHOD_BCA
            R.id.paymentQris -> METHOD_QRIS
            else -> null
        }
        if (method == null) {
            Toast.makeText(this, "Choose a payment method", Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(Intent(this, PaymentActivity::class.java).apply {
            putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.concertId)
            putExtra(ConcertDetailActivity.EXTRA_QUANTITY, quantity)
            putExtra(ConcertDetailActivity.EXTRA_SELECTED_ZONE, zone)
            putExtra(EXTRA_USER_ID, userId)
            putExtra(EXTRA_PAYMENT_METHOD, method)
        })
    }

    private fun posterId(image: String): Int? {
        val name = image.trim().substringAfterLast('/').substringBeforeLast('.').lowercase(Locale.ROOT)
        return if (name in setOf("lany", "niki", "tulus")) resources.getIdentifier(name, "drawable", packageName).takeIf { it != 0 } else null
    }

    private fun formatRupiah(value: Number) = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        .apply { maximumFractionDigits = 0; minimumFractionDigits = 0 }.format(value)

    companion object {
        const val EXTRA_USER_ID = "USER_ID"
        const val EXTRA_PAYMENT_METHOD = "PAYMENT_METHOD"
        const val METHOD_GOPAY = "GoPay"
        const val METHOD_BCA = "BCA Virtual Account"
        const val METHOD_QRIS = "QRIS"
        private const val PREFERENCES = "concertx_session"
        private const val KEY_USER_ID = "USER_ID"
    }
}
