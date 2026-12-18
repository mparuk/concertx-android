package com.example.concertx.fragment

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.concertx.EditProfileActivity
import com.example.concertx.LoginActivity
import com.example.concertx.R
import com.example.concertx.auth.SessionManager
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.FragmentProfileBinding
import com.example.concertx.databinding.DialogLogoutBinding
import com.example.concertx.ui.AuthUi
import com.example.concertx.utils.ThemeManager
import java.util.Locale

class ProfileFragment : Fragment(R.layout.fragment_profile) {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = requireNotNull(_binding)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProfileBinding.bind(view)
        AuthUi.applyHeaderTopInset(binding.profileHeader, 40)
        val sessionManager = SessionManager(requireContext())
        loadProfile(sessionManager)

        binding.editProfileButton.setOnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java))
        }

        binding.darkModeSwitch.isChecked = ThemeManager.isDarkMode(requireContext())
        binding.darkModeSwitch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked != ThemeManager.isDarkMode(requireContext())) {
                ThemeManager.setDarkMode(requireContext(), isChecked)
            }
        }

        binding.logoutButton.setOnClickListener {
            val context = requireContext()
            val dialogBinding = DialogLogoutBinding.inflate(layoutInflater)
            val dialog = AlertDialog.Builder(context)
                .setView(dialogBinding.root)
                .create()
            dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            dialogBinding.dialogCancelButton.setOnClickListener { dialog.dismiss() }
            dialogBinding.dialogConfirmButton.setOnClickListener {
                    sessionManager.clearSession()
                    dialog.dismiss()
                    startActivity(Intent(context, LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    })
                    requireActivity().finish()
                }
            dialog.show()
            dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) {
            loadProfile(SessionManager(requireContext()))
        }
    }

    private fun loadProfile(sessionManager: SessionManager) {
        val user = DatabaseHelper(requireContext()).getUserById(sessionManager.getLoggedInUserId())
        if (user == null) {
            binding.profileUsername.setText(R.string.error_user_not_found)
            binding.profileInitials.setText(R.string.profile_initials_empty)
            binding.profileUsernameInfo.setText(R.string.profile_initials_empty)
            binding.profileEmail.text = ""
            binding.profilePhone.text = ""
        } else {
            binding.profileUsername.text = user.username
            binding.profileUsernameInfo.text = user.username
            binding.profileInitials.text = user.username.take(2).uppercase(Locale.ROOT)
            binding.profileEmail.text = user.email
            binding.profilePhone.text = user.phoneNumber
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
