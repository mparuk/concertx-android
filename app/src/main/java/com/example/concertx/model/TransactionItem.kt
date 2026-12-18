package com.example.concertx.model

data class TransactionItem(
    val transactionId: Int,
    val userId: Int,
    val concertId: Int,
    val quantity: Int,
    val price: Int,
    val title: String,
    val venue: String,
    val date: String,
    val image: String,
)
