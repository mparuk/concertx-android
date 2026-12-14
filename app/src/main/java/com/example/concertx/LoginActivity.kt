package com.example.concertx

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.concertx.auth.OtpManager
import com.example.concertx.auth.SessionManager
import com.example.concertx.auth.SmsSender
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private lateinit var database: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private var pendingUserId = NO_USER_ID

    private val smsPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) sendLoginOtp() else showToast(R.string.sms_permission_required)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionManager = SessionManager(this)
        if (sessionManager.isLoggedIn()) {
            openHome()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        database = DatabaseHelper(this)
        binding.loginButton.setOnClickListener { login() }
        binding.registerLink.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun login() {
        val username = binding.usernameInput.text.toString().trim()
        val password = binding.passwordInput.text.toString()

        when {
            username.isEmpty() -> return showToast(R.string.error_username_required)
            password.isEmpty() -> return showToast(R.string.error_password_required)
        }

        pendingUserId = database.loginUser(username, password)
            ?: return showToast(R.string.error_invalid_credentials)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
            sendLoginOtp()
        } else {
            smsPermissionRequest.launch(Manifest.permission.SEND_SMS)
        }
    }

    private fun sendLoginOtp() {
        if (pendingUserId == NO_USER_ID) return
        val user = database.getUserById(pendingUserId)
        if (user == null) {
            pendingUserId = NO_USER_ID
            showToast(R.string.error_user_not_found)
            return
        }

        try {
            val otpManager = OtpManager(this)
            val code = otpManager.createCode()
            SmsSender(this).sendOtp(user.phoneNumber, code)
            otpManager.startLogin(pendingUserId, code)
            startActivity(Intent(this, OtpActivity::class.java).putExtra(EXTRA_PENDING_USER_ID, pendingUserId))
            finish()
        } catch (_: Exception) {
            showToast(R.string.error_sms_send_failed)
        }
    }

    private fun openHome() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun showToast(messageId: Int) =
        Toast.makeText(this, messageId, Toast.LENGTH_SHORT).show()

    companion object {
        const val EXTRA_PENDING_USER_ID = "PENDING_USER_ID"
        private const val NO_USER_ID = -1
    }
}
