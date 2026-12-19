package com.example.personalfinance

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class MarketQuote(
    val symbol: String,
    val price: Double,
    val fetchedAt: Long = System.currentTimeMillis()
)

object MarketDataClient {

    
}