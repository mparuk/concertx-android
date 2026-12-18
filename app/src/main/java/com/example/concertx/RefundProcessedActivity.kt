package com.example.concertx

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.concertx.databinding.ActivityRefundProcessedBinding
import com.example.concertx.utils.ThemeManager

class RefundProcessedActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRefundProcessedBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityRefundProcessedBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val summary = intent.getStringExtra(EXTRA_CONCERT_SUMMARY).orEmpty()
        val amount = intent.getStringExtra(EXTRA_REFUND_AMOUNT).orEmpty()
        val provider = intent.getStringExtra(EXTRA_PROVIDER).orEmpty()
        val account = intent.getStringExtra(EXTRA_ACCOUNT_MASKED).orEmpty()

        binding.refundConcertSummary.text = summary
        binding.refundDestinationText.text = "Refund of $amount Sent to $provider ($account)"
        binding.backToTransactionsButton.setOnClickListener { finish() }
    }

    companion object {
        const val EXTRA_CONCERT_SUMMARY = "CONCERT_SUMMARY"
        const val EXTRA_REFUND_AMOUNT = "REFUND_AMOUNT"
        const val EXTRA_PROVIDER = "PROVIDER"
        const val EXTRA_ACCOUNT_MASKED = "ACCOUNT_MASKED"
    }
}
