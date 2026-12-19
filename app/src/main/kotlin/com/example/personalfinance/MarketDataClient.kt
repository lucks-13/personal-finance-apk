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

    fun defaultSymbolFor(fund: InvestmentFund): String {
        if (fund.symbol.isNotBlank()) return fund.symbol.trim()
        val lower = fund.name.lowercase()
        return when {
            "nifty" in lower -> "^NSEI"
            "sensex" in lower -> "^BSESN"
            "nasdaq" in lower -> "^IXIC"
            "s&p" in lower || "500" in lower -> "^GSPC"
            fund.market.equals("Global", ignoreCase = true) -> "SPY"
            else -> "^NSEI"
        }
    }

    fun fetchQuotes(symbols: List<String>, onResult: (Map<String, MarketQuote>, String?) -> Unit) {
        Thread {
            val cleanSymbols = symbols.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        }
    }
}