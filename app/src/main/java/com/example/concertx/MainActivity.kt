package com.example.concertx

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.auth.SessionManager
import com.example.concertx.databinding.ActivityMainBinding
import com.example.concertx.fragment.HomeFragment
import com.example.concertx.fragment.ProfileFragment
import com.example.concertx.fragment.TransactionFragment
import com.example.concertx.ui.AuthUi

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!SessionManager(this).isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        AuthUi.configureMainEdgeToEdge(window, binding.root)
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            val fragment = when (item.itemId) {
                R.id.navHome -> HomeFragment()
                R.id.navTransaction -> TransactionFragment()
                R.id.navProfile -> ProfileFragment()
                else -> return@setOnItemSelectedListener false
            }
            AuthUi.setLightStatusBar(window, item.itemId != R.id.navProfile)
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit()
            true
        }

        if (savedInstanceState == null) {
            binding.bottomNavigation.selectedItemId = R.id.navHome
        }
        AuthUi.setLightStatusBar(window, binding.bottomNavigation.selectedItemId != R.id.navProfile)
    }
}
