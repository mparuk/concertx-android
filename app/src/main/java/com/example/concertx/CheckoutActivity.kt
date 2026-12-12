package com.example.concertx

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Minimal destination scaffold for the concert detail purchase handoff. */
class CheckoutActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val concertId = intent.getIntExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, 1)
        val quantity = intent.getIntExtra(ConcertDetailActivity.EXTRA_QUANTITY, 1)
        val zone = intent.getStringExtra(ConcertDetailActivity.EXTRA_SELECTED_ZONE).orEmpty()
        setContentView(TextView(this).apply {
            text = "Checkout\nConcert: $concertId\nQuantity: $quantity\nZone: $zone"
            textSize = 20f
            setPadding(32, 48, 32, 32)
        })
    }
}
