package com.example.concertx

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.auth.SessionManager
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.ActivityEditProfileBinding
import com.example.concertx.ui.AuthUi
import com.example.concertx.utils.ThemeManager

class EditProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEditProfileBinding
    private lateinit var database: DatabaseHelper
    private var userId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        AuthUi.configureEdgeToEdge(window, binding.root, binding.editProfileHeader, 16)

        database = DatabaseHelper(this)
        userId = SessionManager(this).getLoggedInUserId()
        val user = database.getUserById(userId)
        if (user == null) {
            Toast.makeText(this, R.string.error_user_not_found, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.editUsernameText.text = user.username
        binding.editEmailInput.setText(user.email)
        binding.editPhoneInput.setText(user.phoneNumber)

        binding.editProfileBackButton.setOnClickListener { finish() }
        binding.saveProfileButton.setOnClickListener { saveChanges() }
    }

    private fun saveChanges() {
        val email = binding.editEmailInput.text.toString().trim()
        val phone = binding.editPhoneInput.text.toString().trim()

        when {
            email.isEmpty() || phone.isEmpty() ->
                return showToast(getString(R.string.error_all_fields_required))
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                return showToast(getString(R.string.error_email_invalid))
            !PHONE_PATTERN.matches(phone) ->
                return showToast(getString(R.string.error_phone_invalid))
        }

        if (database.updateUserProfile(userId, email, phone)) {
            showToast("Profile updated successfully")
            finish()
        } else {
            showToast("Failed to update profile")
        }
    }

    private fun showToast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    companion object {
        private val PHONE_PATTERN = Regex("^\\d{10,13}$")
    }
}
