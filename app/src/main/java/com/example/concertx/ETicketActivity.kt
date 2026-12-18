package com.example.concertx

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.concertx.auth.SessionManager
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.databinding.ActivityETicketBinding
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ETicketActivity : AppCompatActivity() {
    private lateinit var binding: ActivityETicketBinding
    private var codeValue = ""
    private var orderCode = ""
    private var qrMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityETicketBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.getInsetsController(window, binding.root).isAppearanceLightStatusBars = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(binding.root)

        val concertId = intent.getIntExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, -1)
        val quantity = intent.getIntExtra(ConcertDetailActivity.EXTRA_QUANTITY, 1).coerceAtLeast(1)
        val zone = intent.getStringExtra(ConcertDetailActivity.EXTRA_SELECTED_ZONE).orEmpty().ifBlank { "Festival" }
        val transactionId = intent.getLongExtra(PaymentActivity.EXTRA_TRANSACTION_ID, -1L)
        val userId = intent.getIntExtra(CheckoutActivity.EXTRA_USER_ID, SessionManager(this).getLoggedInUserId())
        val database = DatabaseHelper(this)
        val concert = database.getConcertById(concertId) ?: run {
            Toast.makeText(this, "Ticket details not found", Toast.LENGTH_SHORT).show(); finish(); return
        }
        val user = database.getUserById(userId)
        val username = user?.username?.ifBlank { "ConcertX Guest" } ?: "ConcertX Guest"
        val orderId = intent.getStringExtra(PaymentActivity.EXTRA_ORDER_ID).orEmpty()
        orderCode = orderId.takeIf { it.isNotBlank() } ?: "CX-${concert.artist.filter(Char::isLetterOrDigit).uppercase().take(4)}-${transactionId.toString().takeLast(5)}"
        codeValue = "ConcertX|$orderCode|TX:$transactionId|C:$concertId|Q:$quantity|Z:$zone"

        binding.ticketArtist.text = concert.artist.uppercase(Locale.getDefault())
        binding.ticketConcert.text = concert.title
        binding.ticketDate.text = formatDate(concert.date)
        binding.ticketVenue.text = concert.venue
        binding.ticketCity.text = concert.city
        binding.ticketQuantity.text = "$quantity ${if (quantity == 1) "Ticket" else "Tickets"}"
        binding.ticketZone.text = "Gate B · $zone"
        binding.ticketOrderId.text = orderCode
        binding.tvOrderCodeBottom.text = orderCode
        binding.ticketAvatar.text = username.take(1).uppercase(Locale.getDefault())
        binding.ticketHolder.text = username.replaceFirstChar { it.uppercase() }
        binding.ticketHolderHandle.text = "@${username.lowercase().replace(" ", "")} · Ticket Holder"
        val imageName = concert.image.trim().substringAfterLast('/').substringBeforeLast('.').lowercase(Locale.ROOT)
        val imageId = resources.getIdentifier(imageName, "drawable", packageName)
        val fallbackId = resources.getIdentifier("niki", "drawable", packageName)
        binding.ticketPoster.setImageResource(if (imageId != 0) imageId else fallbackId)

        renderCode(BarcodeFormat.CODE_128, false)
        binding.topBar.bringToFront()
        binding.btnBack.setOnClickListener { finish() }
        binding.btnShare.setOnClickListener { shareTicket(concert.title, concert.venue, concert.date, quantity) }
        val toggle = View.OnClickListener { toggleCode() }
        binding.ticketToggleButton.setOnClickListener(toggle)
        binding.ticketToggleLabel.setOnClickListener(toggle)
        binding.bottomActionBar.setOnClickListener(toggle)
        binding.ticketDownloadButton.setOnClickListener { saveTicketImage() }
    }

    private fun formatDate(value: String) = try {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(value) ?: Date())
    } catch (_: Exception) { value }

    private fun toggleCode() {
        qrMode = !qrMode
        binding.ivCode.animate().alpha(0f).setDuration(100).withEndAction {
            renderCode(if (qrMode) BarcodeFormat.QR_CODE else BarcodeFormat.CODE_128, qrMode)
            binding.ticketToggleLabel.text = if (qrMode) "Show Barcode" else "Show QR Code"
            binding.ivCode.animate().alpha(1f).setDuration(140).start()
        }.start()
    }

    private fun renderCode(format: BarcodeFormat, square: Boolean) {
        val density = resources.displayMetrics.density
        val targetHeight = ((if (square) 200 else 110) * density).toInt()
        val params = binding.ivCode.layoutParams
        if (params.height != targetHeight) {
            params.height = targetHeight
            binding.ivCode.layoutParams = params
        }
        val qrSize = (200 * density).toInt().coerceAtLeast(360)
        val width = if (square) qrSize else 800
        val height = if (square) qrSize else 220
        val matrix = MultiFormatWriter().encode(codeValue, format, width, height)
        binding.ivCode.setImageBitmap(Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until width) for (y in 0 until height) setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        })
    }

    private fun shareTicket(title: String, venue: String, date: String, quantity: Int) {
        val text = "ConcertX E-Ticket\n$title\n$venue · ${formatDate(date)}\n$quantity ticket(s)\nOrder: $orderCode"
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Share ticket"))
    }

    private fun saveTicketImage() {
        try {
            val bitmap = Bitmap.createBitmap(binding.ticketCard.width, binding.ticketCard.height, Bitmap.Config.ARGB_8888)
            binding.ticketCard.draw(android.graphics.Canvas(bitmap))
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "ConcertX-$orderCode.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ConcertX")
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("Storage unavailable")
            contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: error("Storage unavailable")
            Toast.makeText(this, "Ticket saved to gallery", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Could not save ticket", Toast.LENGTH_SHORT).show()
        }
    }
}
