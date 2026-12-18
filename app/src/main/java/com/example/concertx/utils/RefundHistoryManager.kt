package com.example.concertx.utils

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class RefundRecord(
    val concertTitle: String,
    val date: String,
    val method: String,
    val maskedAccount: String,
    val netRefund: Long,
    val isFullCancel: Boolean,
    val status: String = "In Progress",
)

object RefundHistoryManager {
    private const val PREFS_NAME = "concertx_refund_history"

    fun addRefundRecord(context: Context, userId: Int, record: RefundRecord) {
        if (userId <= 0) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = keyForUser(userId)
        val array = try {
            JSONArray(prefs.getString(key, "[]") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }

        val obj = JSONObject().apply {
            put("concertTitle", record.concertTitle)
            put("date", record.date)
            put("method", record.method)
            put("maskedAccount", record.maskedAccount)
            put("netRefund", record.netRefund)
            put("isFullCancel", record.isFullCancel)
            put("status", record.status)
        }

        // Prepend newest record
        val updated = JSONArray().apply {
            put(obj)
            for (i in 0 until array.length()) {
                put(array.getJSONObject(i))
            }
        }
        prefs.edit().putString(key, updated.toString()).apply()
    }

    fun getRefundRecords(context: Context, userId: Int): List<RefundRecord> {
        if (userId <= 0) return emptyList()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(keyForUser(userId), "[]") ?: "[]"
        val list = mutableListOf<RefundRecord>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                list.add(
                    RefundRecord(
                        concertTitle = o.optString("concertTitle", ""),
                        date = o.optString("date", ""),
                        method = o.optString("method", ""),
                        maskedAccount = o.optString("maskedAccount", ""),
                        netRefund = o.optLong("netRefund", 0L),
                        isFullCancel = o.optBoolean("isFullCancel", true),
                        status = o.optString("status", "In Progress"),
                    ),
                )
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return list
    }

    private fun keyForUser(userId: Int) = "refunds_user_$userId"
}
