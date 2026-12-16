package com.example.personalfinance

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class FinanceEntry(
    val id: String = UUID.randomUUID().toString(),
    var title: String = "",
    var amount: Double = 0.0,
    var isIncome: Boolean = false,
    var category: String = "General",
    
)