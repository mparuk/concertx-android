package com.example.concertx

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.ActivityPaymentSuccessBinding
import com.example.concertx.utils.ThemeManager
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PaymentSuccessActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPaymentSuccessBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentSuccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val concertId = intent.getIntExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, -1)
        val quantity = intent.getIntExtra(ConcertDetailActivity.EXTRA_QUANTITY, 1).coerceAtLeast(1)
        val concert = DatabaseHelper(this).getConcertById(concertId)

        if (concert != null) {
            val totalPaid = concert.price.toLong() * quantity
            val formatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID")).apply {
                maximumFractionDigits = 0
                minimumFractionDigits = 0
            }
            binding.successConcertText.text = "${concert.artist} – ${concert.title}"
            binding.successVenueText.text = concert.venue
            binding.successDateText.text = formatDate(concert.date)
            binding.successTicketsText.text = "$quantity ${if (quantity == 1) "Pass" else "Passes"}"
            binding.successPaidAmountText.text = formatter.format(totalPaid)
        }

        binding.viewETicketButton.setOnClickListener {
            startActivity(
                Intent(this, ETicketActivity::class.java).apply {
                    putExtras(intent)
                },
            )
            finish()
        }

        binding.backToHomeButton.setOnClickListener {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                },
            )
            finish()
        }
    }

    private fun formatDate(value: String): String = try {
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
        outFmt.format(inFmt.parse(value) ?: Date())
    } catch (_: Exception) {
        value
    }
}
