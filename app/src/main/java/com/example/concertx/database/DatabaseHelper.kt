package com.example.concertx.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.concertx.model.Concert
import com.example.concertx.model.TransactionItem
import com.example.concertx.model.User

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE Users (
                UserID INTEGER PRIMARY KEY AUTOINCREMENT,
                Email varchar(255), Username varchar(255), PhoneNumber varchar(255), Password varchar(255)
            )""".trimIndent(),
        )
        db.execSQL(
            """CREATE TABLE Concerts (
                ConcertID integer(10) PRIMARY KEY,
                Title varchar(255), Artist varchar(255), Venue varchar(255), City varchar(255),
                Latitude real(10), Longitude real(10), Date varchar(255), Price integer(10),
                Image varchar(255), Description varchar(255), Stock integer(10)
            )""".trimIndent(),
        )
        db.execSQL(
            """CREATE TABLE "Transaction" (
                TransactionID INTEGER PRIMARY KEY AUTOINCREMENT,
                UserId integer(10), ConcertId integer(10), Quantity integer(10),
                FOREIGN KEY(UserId) REFERENCES Users(UserID),
                FOREIGN KEY(ConcertId) REFERENCES Concerts(ConcertID)
            )""".trimIndent(),
        )
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Increment DATABASE_VERSION and add explicit migrations when the schema changes.
    }

    fun getConcertById(concertId: Int): Concert? = readableDatabase.query(
        TABLE_CONCERTS,
        null,
        "ConcertID = ?",
        arrayOf(concertId.toString()),
        null,
        null,
        null,
    ).use { cursor ->
        if (!cursor.moveToFirst()) return null
        Concert(
            concertId = cursor.getInt(cursor.getColumnIndexOrThrow("ConcertID")),
            title = cursor.getString(cursor.getColumnIndexOrThrow("Title")),
            artist = cursor.getString(cursor.getColumnIndexOrThrow("Artist")),
            venue = cursor.getString(cursor.getColumnIndexOrThrow("Venue")),
            city = cursor.getString(cursor.getColumnIndexOrThrow("City")),
            latitude = cursor.getDouble(cursor.getColumnIndexOrThrow("Latitude")),
            longitude = cursor.getDouble(cursor.getColumnIndexOrThrow("Longitude")),
            date = cursor.getString(cursor.getColumnIndexOrThrow("Date")),
            price = cursor.getInt(cursor.getColumnIndexOrThrow("Price")),
            image = cursor.getString(cursor.getColumnIndexOrThrow("Image")),
            description = cursor.getString(cursor.getColumnIndexOrThrow("Description")),
            stock = cursor.getInt(cursor.getColumnIndexOrThrow("Stock")),
        )
    }

    fun getUserById(userId: Int): User? = readableDatabase.query(
        TABLE_USERS,
        null,
        "UserID = ?",
        arrayOf(userId.toString()),
        null,
        null,
        null,
    ).use { cursor ->
        if (!cursor.moveToFirst()) return null
        User(
            userId = cursor.getInt(cursor.getColumnIndexOrThrow("UserID")),
            email = cursor.getString(cursor.getColumnIndexOrThrow("Email")),
            username = cursor.getString(cursor.getColumnIndexOrThrow("Username")),
            phoneNumber = cursor.getString(cursor.getColumnIndexOrThrow("PhoneNumber")),
            password = cursor.getString(cursor.getColumnIndexOrThrow("Password")),
        )
    }

    /** Inserts a user and returns the new UserID, or -1 if the insert fails. */
    fun registerUser(username: String, password: String, email: String, phone: String): Long {
        val values = ContentValues().apply {
            put("Username", username.trim())
            put("Password", password)
            put("Email", email.trim())
            put("PhoneNumber", phone.trim())
        }
        return writableDatabase.insert(TABLE_USERS, null, values)
    }

    fun updateUserProfile(userId: Int, email: String, phone: String): Boolean {
        val values = ContentValues().apply {
            put("Email", email.trim())
            put("PhoneNumber", phone.trim())
        }
        val rows = writableDatabase.update(
            TABLE_USERS,
            values,
            "UserID = ?",
            arrayOf(userId.toString()),
        )
        return rows > 0
    }

    fun isUsernameTaken(username: String): Boolean = readableDatabase.query(
        TABLE_USERS,
        arrayOf("UserID"),
        "Username = ? COLLATE NOCASE",
        arrayOf(username.trim()),
        null,
        null,
        null,
    ).use { cursor -> cursor.moveToFirst() }

    fun loginUser(username: String, password: String): Int? = readableDatabase.query(
        TABLE_USERS,
        arrayOf("UserID"),
        "Username = ? COLLATE NOCASE AND Password = ?",
        arrayOf(username.trim(), password),
        null,
        null,
        null,
    ).use { cursor ->
        if (cursor.moveToFirst()) cursor.getInt(cursor.getColumnIndexOrThrow("UserID")) else null
    }

    /** Returns the inserted transaction row ID, or -1 when validation/stock checks fail. */
    fun purchaseTicket(userId: Int, concertId: Int, quantity: Int): Long {
        if (quantity <= 0) return -1L
        val db = writableDatabase
        db.beginTransaction()
        try {
            // Use a parameterized update expression to prevent selling beyond available stock.
            val changed = db.compileStatement(
                "UPDATE Concerts SET Stock = Stock - ? WHERE ConcertID = ? AND Stock >= ?",
            ).run {
                bindLong(1, quantity.toLong())
                bindLong(2, concertId.toLong())
                bindLong(3, quantity.toLong())
                executeUpdateDelete()
            }
            if (changed != 1) return -1L

            val values = ContentValues().apply {
                put("UserId", userId)
                put("ConcertId", concertId)
                put("Quantity", quantity)
            }
            val transactionId = db.insert("\"Transaction\"", null, values)
            if (transactionId == -1L) return -1L
            db.setTransactionSuccessful()
            return transactionId
        } finally {
            db.endTransaction()
        }
    }

    fun getTransactionsByUser(userId: Int): List<TransactionItem> {
        val result = mutableListOf<TransactionItem>()
        val sql = """
            SELECT t.TransactionID, t.UserId, t.ConcertId, t.Quantity,
                   c.Price, c.Title, c.Venue, c.Date, c.Image
            FROM "Transaction" t
            INNER JOIN Concerts c ON t.ConcertId = c.ConcertID
            WHERE t.UserId = ?
            ORDER BY t.TransactionID DESC
        """.trimIndent()
        readableDatabase.rawQuery(sql, arrayOf(userId.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    TransactionItem(
                        transactionId = cursor.getInt(cursor.getColumnIndexOrThrow("TransactionID")),
                        userId = cursor.getInt(cursor.getColumnIndexOrThrow("UserId")),
                        concertId = cursor.getInt(cursor.getColumnIndexOrThrow("ConcertId")),
                        quantity = cursor.getInt(cursor.getColumnIndexOrThrow("Quantity")),
                        price = cursor.getInt(cursor.getColumnIndexOrThrow("Price")),
                        title = cursor.getString(cursor.getColumnIndexOrThrow("Title")) ?: "",
                        venue = cursor.getString(cursor.getColumnIndexOrThrow("Venue")) ?: "",
                        date = cursor.getString(cursor.getColumnIndexOrThrow("Date")) ?: "",
                        image = cursor.getString(cursor.getColumnIndexOrThrow("Image")) ?: "",
                    ),
                )
            }
        }
        return result
    }

    fun updateTransactionQuantity(transactionId: Int, newQuantity: Int): Boolean {
        if (newQuantity <= 0) return false
        val values = ContentValues().apply {
            put("Quantity", newQuantity)
        }
        val rows = writableDatabase.update(
            "\"Transaction\"",
            values,
            "TransactionID = ?",
            arrayOf(transactionId.toString()),
        )
        return rows > 0
    }

    fun deleteTransaction(transactionId: Int): Boolean {
        val rows = writableDatabase.delete(
            "\"Transaction\"",
            "TransactionID = ?",
            arrayOf(transactionId.toString()),
        )
        return rows > 0
    }

    fun cancelTransactionAndRestoreStock(transactionId: Int, concertId: Int, quantity: Int): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val deleted = db.delete(
                "\"Transaction\"",
                "TransactionID = ?",
                arrayOf(transactionId.toString()),
            )
            if (deleted <= 0) return false
            db.compileStatement("UPDATE Concerts SET Stock = Stock + ? WHERE ConcertID = ?").run {
                bindLong(1, quantity.toLong())
                bindLong(2, concertId.toLong())
                executeUpdateDelete()
            }
            db.setTransactionSuccessful()
            true
        } finally {
            db.endTransaction()
        }
    }

    /** Inserts local sample data once, when Users or Concerts table is empty. */
    fun seedDummyConcertIfEmpty() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val userCount = db.rawQuery("SELECT COUNT(*) FROM Users", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
            if (userCount == 0) {
                db.execSQL(
                    """INSERT OR IGNORE INTO Users (UserID, Email, Username, PhoneNumber, Password)
                        VALUES (1, 'demo@concertx.test', 'concertx_demo', '081234567890', 'password123')""".trimIndent(),
                )
            }

            val concertCount = db.rawQuery("SELECT COUNT(*) FROM Concerts", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
            if (concertCount == 0) {
                val samples = listOf(
                    Concert(1, "A Beautiful Blur", "LANY", "Indonesia Arena", "Jakarta", -6.2153, 106.8036, "2027-03-14", 850000, "", "LANY live in Jakarta.", 500),
                    Concert(2, "Buzz World Tour", "NIKI", "Indonesia Arena", "Jakarta", -6.2153, 106.8036, "2027-04-18", 950000, "", "NIKI live in Jakarta.", 500),
                    Concert(3, "Tur Manusia", "Tulus", "Indonesia Arena", "Jakarta", -6.2153, 106.8036, "2027-05-23", 650000, "", "Tulus live in Jakarta.", 500),
                )
                samples.forEach { concert ->
                    val values = ContentValues().apply {
                        put("ConcertID", concert.concertId)
                        put("Title", concert.title)
                        put("Artist", concert.artist)
                        put("Venue", concert.venue)
                        put("City", concert.city)
                        put("Latitude", concert.latitude)
                        put("Longitude", concert.longitude)
                        put("Date", concert.date)
                        put("Price", concert.price)
                        put("Image", concert.image)
                        put("Description", concert.description)
                        put("Stock", concert.stock)
                    }
                    db.insertOrThrow(TABLE_CONCERTS, null, values)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        private const val DATABASE_NAME = "ConcertX.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_USERS = "Users"
        private const val TABLE_CONCERTS = "Concerts"
    }
}