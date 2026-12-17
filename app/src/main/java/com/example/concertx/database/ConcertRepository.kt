package com.example.concertx.database

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.example.concertx.model.Concert
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONArray

class ConcertRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dbHelper = DatabaseHelper(appContext)

    fun count(): Int {
        dbHelper.readableDatabase
            .rawQuery("SELECT COUNT(*) FROM Concerts", null).use { c ->
                return if (c.moveToFirst()) c.getInt(0) else 0
            }
    }

    fun insertAll(list: List<Concert>) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            for (c in list) {
                val cv = ContentValues().apply {
                    put("ConcertID", c.concertId)
                    put("Title", c.title)
                    put("Artist", c.artist)
                    put("Venue", c.venue)
                    put("City", c.city)
                    put("Latitude", c.latitude)
                    put("Longitude", c.longitude)
                    put("Date", c.date)
                    put("Price", c.price)
                    put("Image", c.image)
                    put("Description", c.description)
                    put("Stock", c.stock)
                }
                db.insertWithOnConflict("Concerts", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        const val API_URL =
            "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
    }

    private val queue by lazy { Volley.newRequestQueue(appContext) }

    fun ensureConcerts(onResult: (success: Boolean) -> Unit) {
        if (count() > 0) {
            onResult(true)
            return
        }
        val request = StringRequest(
            Request.Method.GET, API_URL,
            { response ->
                try {
                    insertAll(parseConcerts(response))
                    onResult(true)
                } catch (e: Exception) {
                    e.printStackTrace()
                    onResult(false)
                }
            },
            { error ->
                error.printStackTrace()
                onResult(false)
            }
        )
        queue.add(request)
    }
    private fun parseConcerts(raw: String): List<Concert> {
        val array = JSONArray(raw)
        val list = mutableListOf<Concert>()
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            list.add(
                Concert(
                    concertId = o.getInt("concertId"),
                    title = o.getString("title"),
                    artist = o.getString("artist"),
                    venue = o.getString("venue"),
                    city = o.getString("city"),
                    latitude = o.getDouble("latitude"),
                    longitude = o.getDouble("longitude"),
                    date = o.getString("date"),
                    price = o.getInt("price"),
                    image = o.getString("image"),
                    description = o.getString("description"),
                    stock = o.getInt("stock")
                )
            )
        }
        return list
    }

    fun getAll(): List<Concert> =
        query("SELECT * FROM Concerts ORDER BY ConcertID", null)




    fun search(keyword: String): List<Concert> {
        val searchKeyword = keyword.trim()

        if (searchKeyword.isEmpty()) return getAll()

        return getAll().filter { concert ->

            val titleMatch = concert.title.contains(
                searchKeyword, ignoreCase = true
            )

            val artistMatch = concert.artist.contains(
                searchKeyword, ignoreCase = true
            )

            val cityMatch = when {
                "jakarta".startsWith(searchKeyword, ignoreCase = true) ->
                    concert.city.equals("Jakarta", true)

                "jogjakarta".startsWith(searchKeyword, ignoreCase = true) ||
                        "yogyakarta".startsWith(searchKeyword, ignoreCase = true) ->
                    concert.city.equals("Jogjakarta", true) ||
                            concert.city.equals("Yogyakarta", true)

                "surabaya".startsWith(searchKeyword, ignoreCase = true) ->
                    concert.city.equals("Surabaya", true)

                else -> false
            }

            titleMatch || artistMatch || cityMatch
        }
    }

    private fun query(sql: String, args: Array<String>?): List<Concert> {
        val result = mutableListOf<Concert>()
        dbHelper.readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) result.add(c.toConcert())
        }
        return result
    }

    private fun Cursor.toConcert() = Concert(
        concertId = getInt(getColumnIndexOrThrow("ConcertID")),
        title = getString(getColumnIndexOrThrow("Title")) ?: "",
        artist = getString(getColumnIndexOrThrow("Artist")) ?: "",
        venue = getString(getColumnIndexOrThrow("Venue")) ?: "",
        city = getString(getColumnIndexOrThrow("City")) ?: "",
        latitude = getDouble(getColumnIndexOrThrow("Latitude")),
        longitude = getDouble(getColumnIndexOrThrow("Longitude")),
        date = getString(getColumnIndexOrThrow("Date")) ?: "",
        price = getInt(getColumnIndexOrThrow("Price")),
        image = getString(getColumnIndexOrThrow("Image")) ?: "",
        description = getString(getColumnIndexOrThrow("Description")) ?: "",
        stock = getInt(getColumnIndexOrThrow("Stock"))
    )
}