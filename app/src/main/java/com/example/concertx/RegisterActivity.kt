package com.example.concertx

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.ActivityRegisterBinding
import com.example.concertx.ui.AuthUi

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding
    private lateinit var database: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        AuthUi.configureEdgeToEdge(window, binding.root, binding.registerHeader, 40)
        database = DatabaseHelper(this)

        binding.registerButton.setOnClickListener { register() }
        binding.registerBackButton.setOnClickListener { finish() }
        binding.loginLink.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
        AuthUi.setPrompt(binding.loginLink, getString(R.string.login_prompt), "Login") {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
        binding.passwordVisibilityButton.setOnClickListener { togglePasswordVisibility() }
    }

    private fun togglePasswordVisibility() {
        val cursorPosition = binding.passwordInput.selectionStart.coerceAtLeast(0)
        val isVisible = binding.passwordInput.transformationMethod !is PasswordTransformationMethod
        binding.passwordInput.transformationMethod = if (isVisible) {
            PasswordTransformationMethod.getInstance()
        } else {
            HideReturnsTransformationMethod.getInstance()
        }
        binding.passwordInput.setSelection(cursorPosition.coerceAtMost(binding.passwordInput.length()))
        binding.passwordVisibilityButton.setImageResource(
            if (isVisible) R.drawable.ic_visibility else R.drawable.ic_visibility_off,
        )
        binding.passwordVisibilityButton.contentDescription = getString(
            if (isVisible) R.string.show_password else R.string.hide_password,
        )
    }

    private fun register() {
        val username = binding.usernameInput.text.toString().trim()
        val password = binding.passwordInput.text.toString()
        val email = binding.emailInput.text.toString().trim()
        val phone = binding.phoneInput.text.toString().trim()

        when {
            username.isEmpty() || password.isEmpty() || email.isEmpty() || phone.isEmpty() ->
                return showToast(R.string.error_all_fields_required)
            database.isUsernameTaken(username) -> return showToast(R.string.error_username_taken)
            password.length < MIN_PASSWORD_LENGTH -> return showToast(R.string.error_password_too_short)
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> return showToast(R.string.error_email_invalid)
            !PHONE_PATTERN.matches(phone) -> return showToast(R.string.error_phone_invalid)
        }

        val userId = database.registerUser(username, password, email, phone)
        if (userId == -1L) {
            showToast(R.string.error_registration_failed)
            return
        }

        showToast(R.string.registration_success)
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        })
        finish()
    }

    private fun showToast(messageId: Int) =
        Toast.makeText(this, messageId, Toast.LENGTH_SHORT).show()

    companion object {
        private const val MIN_PASSWORD_LENGTH = 5
        private val PHONE_PATTERN = Regex("^\\d{10,13}$")
    }
}
