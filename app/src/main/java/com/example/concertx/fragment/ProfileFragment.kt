package com.example.concertx.fragment

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.concertx.LoginActivity
import com.example.concertx.R
import com.example.concertx.auth.SessionManager
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.FragmentProfileBinding

class ProfileFragment : Fragment(R.layout.fragment_profile) {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = requireNotNull(_binding)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProfileBinding.bind(view)
        val sessionManager = SessionManager(requireContext())
        val user = DatabaseHelper(requireContext()).getUserById(sessionManager.getLoggedInUserId())

        if (user == null) {
            binding.profileUsername.setText(R.string.error_user_not_found)
            binding.profileEmail.text = ""
            binding.profilePhone.text = ""
        } else {
            binding.profileUsername.text = user.username
            binding.profileEmail.text = user.email
            binding.profilePhone.text = user.phoneNumber
        }

        binding.logoutButton.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout) { _, _ ->
                    sessionManager.clearSession()
                    startActivity(Intent(requireContext(), LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    })
                    requireActivity().finish()
                }
                .show()
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
