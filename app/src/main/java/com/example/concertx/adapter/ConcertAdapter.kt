package com.example.concertx.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.R
import com.example.concertx.model.Concert
import java.text.NumberFormat
import java.util.Locale
import android.graphics.drawable.BitmapDrawable
import androidx.palette.graphics.Palette
import java.text.SimpleDateFormat
import java.util.Date

class ConcertAdapter(
    private var concertList: List<Concert>,
    private val onConcertClick: (Concert) -> Unit
) : RecyclerView.Adapter<ConcertAdapter.ConcertViewHolder>() {

    class ConcertViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val concertImage: ImageView =
            itemView.findViewById(R.id.concertImage)

        val concertTitle: TextView =
            itemView.findViewById(R.id.concertTitle)

        val concertArtist: TextView =
            itemView.findViewById(R.id.concertArtist)

        val concertVenue: TextView =
            itemView.findViewById(R.id.concertVenue)

        val concertDate: TextView =
            itemView.findViewById(R.id.concertDate)

        val concertPrice: TextView =
            itemView.findViewById(R.id.concertPrice)

        val concertStock: TextView =
            itemView.findViewById(R.id.concertStock)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ConcertViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_concert, parent, false)

        return ConcertViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ConcertViewHolder,
        position: Int
    ) {
        val concert = concertList[position]

        holder.concertTitle.text = concert.title
        holder.concertArtist.text = concert.artist
        holder.concertVenue.text = "${concert.venue} • ${concert.city}"
        holder.concertDate.text = formatConcertDate(concert.date)

        val formattedPrice = NumberFormat.getNumberInstance(
            Locale("id", "ID")
        ).format(concert.price)

        holder.concertPrice.text = "Rp $formattedPrice"

        holder.concertStock.text = "${concert.stock} tickets left"

        val imageName = concert.image.trim().lowercase()

        val imageId = holder.itemView.context.resources.getIdentifier(
            imageName,
            "drawable",
            holder.itemView.context.packageName
        )

        if (imageId != 0) {
            holder.concertImage.setImageResource(imageId)

            val drawable = holder.concertImage.drawable
            if (drawable is BitmapDrawable) {
                Palette.from(drawable.bitmap).generate { palette ->
                    val dominantColor = palette?.getDominantColor(
                        android.graphics.Color.DKGRAY
                    ) ?: android.graphics.Color.DKGRAY

                    holder.concertImage.setBackgroundColor(dominantColor)
                }
            }
        } else {
            holder.concertImage.setImageResource(android.R.drawable.ic_menu_gallery)
            holder.concertImage.setBackgroundColor(android.graphics.Color.DKGRAY)
        }

        holder.itemView.setOnClickListener {
            onConcertClick(concert)
        }
    }

    private fun formatConcertDate(dateString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)

            val date = inputFormat.parse(dateString)
            outputFormat.format(date ?: Date())
        } catch (e: Exception) {
            dateString
        }
    }

    override fun getItemCount(): Int {
        return concertList.size
    }

    fun updateData(newList: List<Concert>) {
        concertList = newList
        notifyDataSetChanged()
    }
}
