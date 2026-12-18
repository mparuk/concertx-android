package com.example.concertx.fragment

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.R
import com.example.concertx.adapter.ConcertAdapter
import com.example.concertx.database.ConcertRepository
import com.example.concertx.model.Concert
import java.text.SimpleDateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale
import android.content.Intent
import com.example.concertx.ConcertDetailActivity
import com.example.concertx.ui.SearchActivity

class HomeFragment : Fragment(R.layout.fragment_home) {

    private lateinit var repository: ConcertRepository
    private lateinit var concertAdapter: ConcertAdapter

    private lateinit var concertRecyclerView: RecyclerView
    private lateinit var homeConcertCount: TextView
    private lateinit var homeEmptyText: TextView

    private var allConcerts: List<Concert> = emptyList()

    private lateinit var featuredBanner: View
    private lateinit var featuredConcertDate: TextView
    private lateinit var featuredConcertTitle: TextView
    private lateinit var featuredConcertInfo: TextView

    private var selectedFeaturedConcert: Concert? = null

    private lateinit var tvGreeting: TextView
    private val greetingHandler = Handler(Looper.getMainLooper())
    private val greetings = listOf(
        "Hello! 👋",
        "Halo! 👋",
        "こんにちは! 👋",
        "안녕하세요! 👋",
        "你好! 👋",
        "¡Hola! 👋",
        "Bonjour! 👋",
        "Ciao! 👋",
        "Hallo! 👋",
    )
    private var greetingIndex = 0
    private val greetingRunnable = object : Runnable {
        override fun run() {
            if (!isAdded) return
            greetingIndex = (greetingIndex + 1) % greetings.size
            tvGreeting.animate()
                .alpha(0f)
                .translationY(-14f)
                .setDuration(220L)
                .withEndAction {
                    if (!isAdded) return@withEndAction
                    tvGreeting.text = greetings[greetingIndex]
                    tvGreeting.translationY = 14f
                    tvGreeting.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(260L)
                        .start()
                }
                .start()
            greetingHandler.postDelayed(this, 2500L)
        }
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = ConcertRepository(requireContext())

        concertRecyclerView = view.findViewById(R.id.concertRecyclerView)
        homeConcertCount = view.findViewById(R.id.homeConcertCount)
        homeEmptyText = view.findViewById(R.id.homeEmptyText)

        featuredBanner = view.findViewById(R.id.featuredBanner)
        featuredConcertDate = view.findViewById(R.id.featuredConcertDate)
        featuredConcertTitle = view.findViewById(R.id.featuredConcertTitle)
        featuredConcertInfo = view.findViewById(R.id.featuredConcertInfo)
        tvGreeting = view.findViewById(R.id.tvGreeting)
        greetingHandler.postDelayed(greetingRunnable, 2500L)

        view.findViewById<View>(R.id.homeSearchButton).setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }

        concertAdapter = ConcertAdapter(emptyList()) { concert ->
            openConcertDetail(concert)
        }

        concertRecyclerView.layoutManager =
            LinearLayoutManager(requireContext())

        concertRecyclerView.adapter = concertAdapter
        concertRecyclerView.isNestedScrollingEnabled = false

        featuredBanner.setOnClickListener {
            selectedFeaturedConcert?.let { concert ->
                openConcertDetail(concert)
            }
        }

        setupCityFilters(view)

        loadConcerts()
    }

    private fun loadConcerts() {
        repository.ensureConcerts { success ->

            if (!isAdded) return@ensureConcerts

            allConcerts = repository.getAll()
            updateFeaturedConcert(allConcerts)

            if (success) {
                showConcerts(allConcerts)
            } else {
                Toast.makeText(
                    requireContext(),
                    "Failed to load concert data",
                    Toast.LENGTH_LONG
                ).show()

                showConcerts(allConcerts)
            }
        }
    }

    private fun showConcerts(concerts: List<Concert>) {
        concertAdapter.updateData(concerts)

        homeConcertCount.text = "${concerts.size} concerts"

        if (concerts.isEmpty()) {
            homeEmptyText.visibility = View.VISIBLE
            concertRecyclerView.visibility = View.GONE
        } else {
            homeEmptyText.visibility = View.GONE
            concertRecyclerView.visibility = View.VISIBLE
        }
    }

    private fun setupCityFilters(view: View) {
        val filterAll = view.findViewById<TextView>(R.id.filterAllCities)
        val filterJakarta = view.findViewById<TextView>(R.id.filterJakarta)
        val filterJogjakarta = view.findViewById<TextView>(R.id.filterJogjakarta)
        val filterSurabaya = view.findViewById<TextView>(R.id.filterSurabaya)

        filterAll.setOnClickListener {
            updateFilterStyle(filterAll)
            showConcerts(allConcerts)
        }

        filterJakarta.setOnClickListener {
            updateFilterStyle(filterJakarta)
            filterByCity("Jakarta")
        }

        filterJogjakarta.setOnClickListener {
            updateFilterStyle(filterJogjakarta)
            filterByCity("Jogjakarta")
        }

        filterSurabaya.setOnClickListener {
            updateFilterStyle(filterSurabaya)
            filterByCity("Surabaya")
        }

        updateFilterStyle(filterAll)
    }

    private fun filterByCity(city: String) {
        val filteredConcerts = allConcerts.filter {
            when (city) {
                "Jogjakarta" -> it.city.equals("Jogjakarta", true) ||
                        it.city.equals("Yogyakarta", true)
                else -> it.city.equals(city, true)
            }
        }
        showConcerts(filteredConcerts)
    }

    private fun updateFilterStyle(selectedFilter: TextView) {
        val filters = listOf(
            view?.findViewById<TextView>(R.id.filterAllCities),
            view?.findViewById<TextView>(R.id.filterJakarta),
            view?.findViewById<TextView>(R.id.filterJogjakarta),
            view?.findViewById<TextView>(R.id.filterSurabaya)
        )

        filters.forEach { filter ->
            filter?.setBackgroundResource(R.drawable.bg_auth_card)
            filter?.setTextColor(
                androidx.core.content.ContextCompat.getColor(requireContext(), R.color.text_primary),
            )
        }

        selectedFilter.setBackgroundResource(R.drawable.bg_home_bluecard)
        selectedFilter.setTextColor(android.graphics.Color.WHITE)
    }

    private fun updateFeaturedConcert(concerts: List<Concert>) {

        if (concerts.isEmpty()) {
            featuredBanner.visibility = View.GONE
            return
        }

        val featured = concerts.sortedBy { it.date }.first()
        selectedFeaturedConcert = featured

        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)

        val formattedDate = try {
            outputFormat.format(inputFormat.parse(featured.date)!!)
                .uppercase(Locale.US)
        } catch (e: Exception) {
            featured.date
        }

        val formattedPrice = NumberFormat
            .getNumberInstance(Locale.forLanguageTag("id-ID"))
            .format(featured.price)

        featuredConcertDate.text = formattedDate
        featuredConcertTitle.text = featured.title
        featuredConcertInfo.text =
            "${featured.artist} • ${featured.venue}, ${featured.city}\n" +
                    "Starting from Rp $formattedPrice"

        featuredBanner.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        greetingHandler.removeCallbacks(greetingRunnable)
        tvGreeting.animate().cancel()
        super.onDestroyView()
    }

    private fun openConcertDetail(concert: Concert) {
        startActivity(
            Intent(requireContext(), ConcertDetailActivity::class.java).apply {
                putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.concertId)
            },
        )
    }


}
