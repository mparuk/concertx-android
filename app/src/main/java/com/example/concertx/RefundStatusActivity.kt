package com.example.concertx

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.concertx.databinding.ActivityRefundStatusBinding
import com.example.concertx.utils.ThemeManager
import java.text.NumberFormat
import java.util.Locale

class RefundStatusActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRefundStatusBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityRefundStatusBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val isFullCancel = intent.getBooleanExtra(EXTRA_IS_FULL_CANCEL, true)
        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        val netRefund = intent.getLongExtra(EXTRA_NET_REFUND, 0L)
        val method = intent.getStringExtra(EXTRA_METHOD).orEmpty()
        val maskedAccount = intent.getStringExtra(EXTRA_MASKED_ACCOUNT).orEmpty()

        val formatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID")).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }

        binding.refundStatusTitle.text = if (isFullCancel) "Cancellation Confirmed" else "Refund Submitted"
        binding.refundStatusSubtitle.text = subtitle
        binding.refundStep1Title.text = if (isFullCancel) "Ticket Cancelled & Seat Released" else "Ticket Quantity Updated"
        binding.refundStep2Title.text = "Refund of ${formatter.format(netRefund)} Sent to $method ($maskedAccount)"

        binding.btnBackToMyTransactions.setOnClickListener { finish() }
    }

    companion object {
        const val EXTRA_IS_FULL_CANCEL = "IS_FULL_CANCEL"
        const val EXTRA_SUBTITLE = "SUBTITLE"
        const val EXTRA_NET_REFUND = "NET_REFUND"
        const val EXTRA_METHOD = "METHOD"
        const val EXTRA_MASKED_ACCOUNT = "MASKED_ACCOUNT"
    }
}
