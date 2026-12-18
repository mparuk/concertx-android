package com.example.concertx.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.ConcertDetailActivity
import com.example.concertx.R
import com.example.concertx.adapter.ConcertAdapter
import com.example.concertx.database.ConcertRepository

class SearchActivity : AppCompatActivity() {

    private lateinit var repository: ConcertRepository
    private lateinit var searchAdapter: ConcertAdapter

    private lateinit var searchInput: EditText
    private lateinit var clearSearchButton: TextView
    private lateinit var searchResultCount: TextView
    private lateinit var searchRecyclerView: RecyclerView
    private lateinit var searchEmptyState: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)

        repository = ConcertRepository(this)

        searchInput = findViewById(R.id.searchInput)
        clearSearchButton = findViewById(R.id.clearSearchButton)
        searchResultCount = findViewById(R.id.searchResultCount)
        searchRecyclerView = findViewById(R.id.searchRecyclerView)
        searchEmptyState = findViewById(R.id.searchEmptyState)

        searchAdapter = ConcertAdapter(emptyList()) { concert ->
            startActivity(
                Intent(this, ConcertDetailActivity::class.java).apply {
                    putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.concertId)
                },
            )
        }

        searchRecyclerView.layoutManager = LinearLayoutManager(this)
        searchRecyclerView.adapter = searchAdapter

        performSearch("")

        searchInput.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                val keyword = s.toString()

                performSearch(keyword)

                clearSearchButton.visibility =
                    if (keyword.isNotEmpty()) View.VISIBLE else View.GONE
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        clearSearchButton.setOnClickListener {
            searchInput.text.clear()
        }

        findViewById<ImageView>(R.id.searchBackButton).setOnClickListener {
            finish()
        }
    }

    private fun performSearch(keyword: String) {
        val results = if (keyword.isBlank()) {
            repository.getAll()
        } else {
            repository.search(keyword.trim())
        }

        searchAdapter.updateData(results)

        searchResultCount.text =
            "${results.size} ${if (results.size == 1) "concert" else "concerts"}"

        if (results.isEmpty()) {
            searchRecyclerView.visibility = View.GONE
            searchEmptyState.visibility = View.VISIBLE
        } else {
            searchRecyclerView.visibility = View.VISIBLE
            searchEmptyState.visibility = View.GONE
        }
    }
}
