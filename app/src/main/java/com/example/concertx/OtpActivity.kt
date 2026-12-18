package com.example.concertx

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.concertx.auth.OtpManager
import com.example.concertx.auth.SessionManager
import com.example.concertx.auth.SmsSender
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.ActivityOtpBinding
import com.example.concertx.ui.AuthUi

class OtpActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOtpBinding
    private lateinit var otpManager: OtpManager
    private var cooldownTimer: CountDownTimer? = null
    private var expiryTimer: CountDownTimer? = null

    private val smsPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) resendOtp() else showToast(R.string.sms_permission_required)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        otpManager = OtpManager(this)
        binding = ActivityOtpBinding.inflate(layoutInflater)
        setContentView(binding.root)
        AuthUi.configureEdgeToEdge(window, binding.root, binding.otpHeader, 40)

        val pendingId = intent.getIntExtra(LoginActivity.EXTRA_PENDING_USER_ID, NO_USER_ID)
        if (pendingId == NO_USER_ID || otpManager.getPendingUserId() != pendingId) {
            openLogin()
            return
        }

        val phoneNumber = DatabaseHelper(this).getUserById(pendingId)?.phoneNumber.orEmpty()
        binding.otpSubtitle.text = getString(R.string.otp_sent_to, maskPhoneNumber(phoneNumber))
        binding.otpBackButton.setOnClickListener { finish() }
        binding.submitOtpButton.setOnClickListener { submitOtp() }
        binding.resendCodeLink.setOnClickListener { requestResend() }
    }

    override fun onStart() {
        super.onStart()
        updateCooldown()
        startExpiryCountdown()
    }

    private fun submitOtp() {
        val enteredCode = binding.otpInput.text.toString().trim()
        when {
            enteredCode.isEmpty() -> return showToast(R.string.error_otp_required)
            otpManager.isExpired() -> return showToast(R.string.error_otp_expired)
            enteredCode != otpManager.getCode() -> return showToast(R.string.error_otp_incorrect)
        }

        val userId = otpManager.getPendingUserId()
        if (userId == NO_USER_ID) {
            showToast(R.string.error_otp_expired)
            openLogin()
            return
        }

        SessionManager(this).startSession(userId)
        otpManager.clearPendingOtp()
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun requestResend() {
        if (!otpManager.canResendMore()) {
            showToast(R.string.error_otp_resend_limit)
            return
        }
        if (!otpManager.canResendNow()) {
            showToast(R.string.error_otp_cooldown)
            updateCooldown()
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
            resendOtp()
        } else {
            smsPermissionRequest.launch(Manifest.permission.SEND_SMS)
        }
    }

    private fun resendOtp() {
        if (!otpManager.canResendMore()) {
            showToast(R.string.error_otp_resend_limit)
            return
        }
        if (!otpManager.canResendNow()) {
            showToast(R.string.error_otp_cooldown)
            updateCooldown()
            return
        }

        val userId = otpManager.getPendingUserId()
        val user = DatabaseHelper(this).getUserById(userId)
        if (user == null) {
            showToast(R.string.error_user_not_found)
            openLogin()
            return
        }

        try {
            val newCode = otpManager.createCode()
            SmsSender(this).sendOtp(user.phoneNumber, newCode)
            otpManager.recordResend(newCode)
            updateCooldown()
            startExpiryCountdown()
            showToast(R.string.otp_resent)
        } catch (_: Exception) {
            showToast(R.string.error_sms_send_failed)
        }
    }

    private fun updateCooldown() {
        cooldownTimer?.cancel()
        val remaining = otpManager.millisUntilResend()
        val attemptsLeft = otpManager.getResendsRemaining()
        if (remaining <= 0L) {
            binding.resendCodeLink.isEnabled = otpManager.canResendMore()
            binding.resendCodeLink.setTextColor(getColor(
                if (otpManager.canResendMore()) R.color.concertx_primary else R.color.concertx_on_surface_variant,
            ))
            binding.resendCodeLink.text = getString(R.string.resend_code_with_attempts, attemptsLeft)
            return
        }

        binding.resendCodeLink.isEnabled = false
        binding.resendCodeLink.setTextColor(getColor(R.color.concertx_on_surface_variant))
        cooldownTimer = object : CountDownTimer(remaining, 1_000L) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = ((millisUntilFinished + 999L) / 1_000L).toInt()
                binding.resendCodeLink.text = getString(
                    R.string.resend_code_cooldown_attempts,
                    seconds,
                    otpManager.getResendsRemaining(),
                )
            }

            override fun onFinish() {
                binding.resendCodeLink.isEnabled = otpManager.canResendMore()
                binding.resendCodeLink.setTextColor(getColor(
                    if (otpManager.canResendMore()) R.color.concertx_primary else R.color.concertx_on_surface_variant,
                ))
                binding.resendCodeLink.text = getString(
                    R.string.resend_code_with_attempts,
                    otpManager.getResendsRemaining(),
                )
            }
        }.start()
    }

    private fun startExpiryCountdown() {
        expiryTimer?.cancel()
        val sentAt = otpManager.getSentAt()
        val remaining = (OtpManager.OTP_VALIDITY_MS - (System.currentTimeMillis() - sentAt)).coerceAtLeast(0L)
        if (sentAt == 0L || remaining == 0L) {
            binding.otpExpiryText.setText(R.string.otp_expired_ui)
            return
        }

        expiryTimer = object : CountDownTimer(remaining, 1_000L) {
            override fun onTick(millisUntilFinished: Long) {
                val totalSeconds = ((millisUntilFinished + 999L) / 1_000L).toInt()
                binding.otpExpiryText.text = getString(
                    R.string.otp_expires_in,
                    totalSeconds / 60,
                    totalSeconds % 60,
                )
            }

            override fun onFinish() {
                binding.otpExpiryText.setText(R.string.otp_expired_ui)
            }
        }.start()
    }

    private fun maskPhoneNumber(phoneNumber: String): String {
        if (phoneNumber.length < 6) return "X".repeat(phoneNumber.length.coerceAtLeast(1))
        val visibleStart = 3
        val visibleEnd = 2
        return phoneNumber.take(visibleStart) +
            "X".repeat(phoneNumber.length - visibleStart - visibleEnd) +
            phoneNumber.takeLast(visibleEnd)
    }

    private fun openLogin() {
        otpManager.clearPendingOtp()
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun showToast(messageId: Int) =
        Toast.makeText(this, messageId, Toast.LENGTH_SHORT).show()

    override fun onStop() {
        cooldownTimer?.cancel()
        expiryTimer?.cancel()
        super.onStop()
    }

    override fun onDestroy() {
        cooldownTimer?.cancel()
        expiryTimer?.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NO_USER_ID = -1
    }
}
