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
    var note: String = "",
    var createdAt: Long = System.currentTimeMillis()
)

data class IncomeSplitConfig(
    var survivalPercent: Double = 50.0,
    var investmentPercent: Double = 30.0,
    var lifestylePercent: Double = 20.0
)

data class InvestmentFund(
    val id: String = UUID.randomUUID().toString(),
    var name: String = "",
    var market: String = "India",
    var allocationPercent: Double = 0.0,
    var symbol: String = "",
    var lastPrice: Double? = null,
    var lastUpdatedAt: Long? = null
)

object FinanceStorage {
    private const val PREFS_NAME = "personal_finance_prefs"
    private const val KEY_ENTRIES = "finance_entries_json"
    private const val KEY_SPLIT = "income_split_json"
    private const val KEY_FUNDS = "investment_funds_json"

    fun loadEntries(context: Context): MutableList<FinanceEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return seedSampleEntries(context)
        val result = mutableListOf<FinanceEntry>()
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                FinanceEntry(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", ""),
                    amount = obj.optDouble("amount", 0.0),
                    isIncome = obj.optBoolean("isIncome", false),
                    category = obj.optString("category", "General"),
                    note = obj.optString("note", ""),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return result.sortedByDescending { it.createdAt }.toMutableList()
    }

    fun saveEntries(context: Context, entries: List<FinanceEntry>) {
        val sorted = entries.sortedByDescending { it.createdAt }
        val arr = JSONArray()
        for (item in sorted) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("amount", item.amount)
                    put("isIncome", item.isIncome)
                    put("category", item.category)
                    put("note", item.note)
                    put("createdAt", item.createdAt)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ENTRIES, arr.toString())
            .apply()
    }

    fun loadIncomeSplit(context: Context): IncomeSplitConfig {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SPLIT, null) ?: return IncomeSplitConfig()
        val obj = JSONObject(raw)
        return IncomeSplitConfig(
            survivalPercent = obj.optDouble("survivalPercent", 50.0),
            investmentPercent = obj.optDouble("investmentPercent", 30.0),
            lifestylePercent = obj.optDouble("lifestylePercent", 20.0)
        )
    }

    fun saveIncomeSplit(context: Context, config: IncomeSplitConfig) {
        val obj = JSONObject().apply {
            put("survivalPercent", config.survivalPercent)
            put("investmentPercent", config.investmentPercent)
            put("lifestylePercent", config.lifestylePercent)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SPLIT, obj.toString())
            .apply()
    }

    fun loadFunds(context: Context): MutableList<InvestmentFund> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FUNDS, null) ?: return seedSampleFunds(context)
        val result = mutableListOf<InvestmentFund>()
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val lastPriceVal = if (obj.has("lastPrice") && !obj.isNull("lastPrice")) obj.optDouble("lastPrice") else null
            val updatedVal = if (obj.has("lastUpdatedAt") && !obj.isNull("lastUpdatedAt")) obj.optLong("lastUpdatedAt") else null
            result.add(
                InvestmentFund(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.optString("name", ""),
                    market = obj.optString("market", "India"),
                    allocationPercent = obj.optDouble("allocationPercent", 0.0),
                    symbol = obj.optString("symbol", ""),
                    lastPrice = lastPriceVal,
                    lastUpdatedAt = updatedVal
                )
            )
        }
        return result
    }

    fun saveFunds(context: Context, funds: List<InvestmentFund>) {
        val arr = JSONArray()
        for (fund in funds) {
            arr.put(
                JSONObject().apply {
                    put("id", fund.id)
                    put("name", fund.name)
                    put("market", fund.market)
                    put("allocationPercent", fund.allocationPercent)
                    put("symbol", fund.symbol)
                    if (fund.lastPrice != null) put("lastPrice", fund.lastPrice) else put("lastPrice", JSONObject.NULL)
                    if (fund.lastUpdatedAt != null) put("lastUpdatedAt", fund.lastUpdatedAt) else put("lastUpdatedAt", JSONObject.NULL)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FUNDS, arr.toString())
            .apply()
    }

    fun formatDate(millis: Long): String {
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(millis))
    }

    private fun seedSampleEntries(context: Context): MutableList<FinanceEntry> {
        val starter = mutableListOf(
            FinanceEntry(
                title = "Monthly Allowance / Salary",
                amount = 25000.0,
                isIncome = true,
                category = "Income",
                note = "Main monthly budget"
            ),
            FinanceEntry(
                title = "Groceries & Essentials",
                amount = 1450.0,
                isIncome = false,
                category = "Survival",
                note = "Weekly supermarket run"
            )
        )
        saveEntries(context, starter)
        return starter
    }

    private fun seedSampleFunds(context: Context): MutableList<InvestmentFund> {
        val starter = mutableListOf(
            InvestmentFund(name = "Nifty 50 Index Fund", market = "India", allocationPercent = 50.0),
            InvestmentFund(name = "Parag Parikh Flexi Cap", market = "India", allocationPercent = 20.0),
            InvestmentFund(name = "S&P 500 / Nasdaq 100 ETF", market = "Global", allocationPercent = 30.0)
        )
        saveFunds(context, starter)
        return starter
    }
}