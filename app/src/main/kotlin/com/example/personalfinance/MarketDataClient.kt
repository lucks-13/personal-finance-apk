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
            if (cleanSymbols.isEmpty()) {
                onResult(emptyMap(), null)
                return@Thread
            }
            val joined = URLEncoder.encode(cleanSymbols.joinToString(","), "UTF-8")
            val endpoint = "https://query1.finance.yahoo.com/v7/finance/quote?symbols=$joined"
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                if (conn.responseCode == 401) {
                    onResult(emptyMap(), "Market feed blocked (HTTP 401). Showing saved prices.")
                    return@Thread
                }
                if (conn.responseCode !in 200..299) {
                    onResult(emptyMap(), "Market feed returned HTTP ${conn.responseCode}")
                    return@Thread
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val results = root.optJSONObject("quoteResponse")?.optJSONArray("result")
                val quotes = mutableMapOf<String, MarketQuote>()
                val now = System.currentTimeMillis()
                if (results != null) {
                    for (i in 0 until results.length()) {
                        val item = results.optJSONObject(i) ?: continue
                        val sym = item.optString("symbol", "")
                        if (sym.isNotEmpty() && item.has("regularMarketPrice")) {
                            quotes[sym] = MarketQuote(
                                symbol = sym,
                                price = item.optDouble("regularMarketPrice"),
                                fetchedAt = now
                            )
                        }
                    }
                }
                onResult(quotes, if (quotes.isEmpty()) "No quotes returned" else null)
            } catch (e: Exception) {
                onResult(emptyMap(), e.message ?: "Network error")
            } finally {
                conn?.disconnect()
            }
        }.start()
    }
}