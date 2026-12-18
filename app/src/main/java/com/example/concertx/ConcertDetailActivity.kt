package com.example.concertx

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.ActivityConcertDetailBinding
import com.example.concertx.model.Concert
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.text.NumberFormat
import java.util.Locale

class ConcertDetailActivity : AppCompatActivity(), OnMapReadyCallback {
    private lateinit var binding: ActivityConcertDetailBinding
    private lateinit var database: DatabaseHelper
    private var concert: Concert? = null
    private var selectedZone = ZONE_CAT_1A

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityConcertDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = DatabaseHelper(this)
        database.seedDummyConcertIfEmpty()
        val concertId = intent.getIntExtra(EXTRA_CONCERT_ID, 1)
        concert = database.getConcertById(concertId)
        if (concert == null) {
            Toast.makeText(this, "Concert not found", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        showConcert(concert!!)
        setupZones()
        setupQuantityInput()
        binding.backButton.setOnClickListener { finish() }
        binding.buyTicketButton.setOnClickListener { buyTicket() }
        (supportFragmentManager.findFragmentById(R.id.locationMap) as? SupportMapFragment)
            ?.getMapAsync(this)
    }

    private fun showConcert(item: Concert) {
        binding.concertTitle.text = item.title
        binding.concertArtist.text = "${item.artist} · Live in ${item.city}"
        binding.concertVenue.text = item.venue
        binding.concertCity.text = item.city
        binding.concertLocationCity.text = item.city
        binding.concertDate.text = item.date
        binding.concertPrice.text = "${formatRupiah(item.price)} / ticket"
        binding.concertStock.text = "${item.stock} tickets left"
        binding.concertDescription.text = item.description

        val resourceName = item.image.trim().substringAfterLast('/').substringBeforeLast('.')
            .lowercase(Locale.ROOT)
        if (resourceName in setOf("lany", "niki", "tulus")) {
            val posterId = resources.getIdentifier(resourceName, "drawable", packageName)
            if (posterId != 0) binding.concertPoster.setImageResource(posterId)
        }
    }

    private fun setupZones() {
        val zones = listOf(
            binding.zoneCat1a to ZONE_CAT_1A,
            binding.zoneFestival to ZONE_FESTIVAL,
            binding.zoneCat1b to ZONE_CAT_1B,
            binding.zoneSeatedTribune to ZONE_SEATED_TRIBUNE,
        )
        fun applySelection() {
            zones.forEach { (view, zone) ->
                val active = zone == selectedZone
                view.setBackgroundResource(if (active) R.drawable.bg_zone_active else R.drawable.bg_zone_inactive)
                (view as TextView).setTextColor(getColor(if (active) android.R.color.white else R.color.royal_blue))
            }
        }
        zones.forEach { (view, zone) -> view.setOnClickListener { selectedZone = zone; applySelection() } }
        applySelection()
    }

    private fun setupQuantityInput() {
        binding.buyTicketButton.isEnabled = false
        binding.subtotalText.text = "Enter ticket quantity"
        binding.quantityInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val qty = s?.toString()?.toIntOrNull()
                binding.subtotalText.text = if (qty != null && qty > 0) {
                    "${qty} Tickets • Total ${formatRupiah((concert?.price ?: 0).toLong() * qty)}"
                } else {
                    "Enter ticket quantity"
                }
                binding.buyTicketButton.isEnabled = qty != null && qty > 0
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun buyTicket() {
        val item = concert ?: return
        val rawQuantity = binding.quantityInput.text.toString().trim()
        if (rawQuantity.isEmpty()) {
            showError("Enter ticket quantity")
            return
        }
        val quantity = rawQuantity.toIntOrNull()
        if (quantity == null || quantity <= 0) {
            showError("Quantity must be a number greater than 0")
            return
        }
        if (quantity > item.stock) {
            showError("Only ${item.stock} tickets are available")
            return
        }

        startActivity(Intent(this, CheckoutActivity::class.java).apply {
            putExtra(EXTRA_CONCERT_ID, item.concertId)
            putExtra(EXTRA_QUANTITY, quantity)
            putExtra(EXTRA_SELECTED_ZONE, selectedZone)
        })
    }

    private fun showError(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    override fun onMapReady(map: GoogleMap) {
        val item = concert ?: return
        val position = LatLng(item.latitude, item.longitude)
        map.addMarker(MarkerOptions().position(position).title(item.venue))
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(position, 15f))
    }

    private fun formatRupiah(amount: Number): String = NumberFormat
        .getCurrencyInstance(Locale("id", "ID"))
        .apply { maximumFractionDigits = 0; minimumFractionDigits = 0 }
        .format(amount)

    companion object {
        const val EXTRA_CONCERT_ID = "CONCERT_ID"
        const val EXTRA_QUANTITY = "QUANTITY"
        const val EXTRA_SELECTED_ZONE = "SELECTED_ZONE"
        const val ZONE_CAT_1A = "CAT 1A"
        const val ZONE_FESTIVAL = "FESTIVAL"
        const val ZONE_CAT_1B = "CAT 1B"
        const val ZONE_SEATED_TRIBUNE = "SEATED TRIBUNE"
    }
}
