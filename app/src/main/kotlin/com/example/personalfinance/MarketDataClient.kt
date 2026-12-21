package com.example.personalfinance

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class MarketQuote(
    val symbol: String,
    val price: Double,
    val fetchedAt: Long = System.currentTimeMillis()
)

object MarketDataClient {

    fun defaultSymbolFor(fund: InvestmentFund): String {
        if (fund.symbol.isNotBlank()) return fund.symbol.trim()
        val lower = fund.name.lowercase(Locale.getDefault())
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

            val stooqQuotes = fetchFromStooq(cleanSymbols)
            if (stooqQuotes.isNotEmpty()) {
                onResult(stooqQuotes, null)
                return@Thread
            }

            val chartQuotes = fetchFromYahooChart(cleanSymbols)
            if (chartQuotes.isNotEmpty()) {
                onResult(chartQuotes, null)
                return@Thread
            }

            onResult(emptyMap(), "Live market feed unavailable. Showing saved prices.")
        }.start()
    }

    private fun fetchFromStooq(symbols: List<String>): Map<String, MarketQuote> {
        val quotes = mutableMapOf<String, MarketQuote>()
        val now = System.currentTimeMillis()

        for (sym in symbols) {
            val stooqSymbol = toStooqSymbol(sym)
            val endpoint = "https://stooq.com/q/l/?s=${URLEncoder.encode(stooqSymbol, "UTF-8")}&f=sd2t2ohlcv&h&e=csv"
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                if (conn.responseCode !in 200..299) continue
                val lines = conn.inputStream.bufferedReader().use { it.readLines() }
                if (lines.size < 2) continue
                val cols = lines[1].split(",")
                if (cols.size < 7) continue
                val closeVal = cols[6].trim().toDoubleOrNull()
                if (closeVal != null && closeVal > 0.0) {
                    quotes[sym] = MarketQuote(symbol = sym, price = closeVal, fetchedAt = now)
                }
            } catch (_: Exception) {
            } finally {
                conn?.disconnect()
            }
        }
        return quotes
    }

    private fun fetchFromYahooChart(symbols: List<String>): Map<String, MarketQuote> {
        val quotes = mutableMapOf<String, MarketQuote>()
        val now = System.currentTimeMillis()

        for (sym in symbols) {
            val encoded = URLEncoder.encode(sym, "UTF-8")
            val endpoint = "https://query1.finance.yahoo.com/v8/finance/chart/$encoded?range=1d&interval=1d"
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                    setRequestProperty("Accept", "application/json")
                }
                if (conn.responseCode !in 200..299) continue
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val meta = JSONObject(body)
                    .optJSONObject("chart")
                    ?.optJSONArray("result")
                    ?.optJSONObject(0)
                    ?.optJSONObject("meta") ?: continue
                val price = meta.optDouble("regularMarketPrice", Double.NaN)
                if (!price.isNaN() && price > 0.0) {
                    quotes[sym] = MarketQuote(symbol = sym, price = price, fetchedAt = now)
                }
            } catch (_: Exception) {
            } finally {
                conn?.disconnect()
            }
        }
        return quotes
    }

    private fun toStooqSymbol(symbol: String): String {
        val upper = symbol.uppercase(Locale.getDefault())
        return when (upper) {
            "^NSEI" -> "^NDX"
            "^BSESN" -> "^DJI"
            "^GSPC" -> "^SPX"
            "^IXIC" -> "^NDQ"
            else -> if (upper.endsWith(".US")) upper.lowercase(Locale.getDefault()) else "${upper.lowercase(Locale.getDefault())}.us"
        }
    }
}