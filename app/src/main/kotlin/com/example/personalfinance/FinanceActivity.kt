package com.example.personalfinance

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale
import kotlin.math.abs

class FinanceActivity : AppCompatActivity() {

    private var entries: MutableList<FinanceEntry> = mutableListOf()
    private var splitConfig: IncomeSplitConfig = IncomeSplitConfig()
    private var funds: MutableList<InvestmentFund> = mutableListOf()

    private var statusBarTopPx: Int = 0
    private var navBarBottomPx: Int = 0

    private lateinit var rootContainer: LinearLayout
    private lateinit var summaryText: TextView
    private lateinit var summarySubText: TextView
    private lateinit var splitLegendText: TextView
    private lateinit var splitPieChart: PieChartView
    private lateinit var investmentLegendText: TextView
    private lateinit var investmentPieChart: PieChartView
    private lateinit var cashflowChart: PieChartView
    private lateinit var marketChart: PieChartView
    private lateinit var cashflowBarChart: BarChartView
    private lateinit var balanceTrendChart: TrendLineView
    private lateinit var fundsListContainer: LinearLayout
    private lateinit var listContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        entries = FinanceStorage.loadEntries(this)
        splitConfig = FinanceStorage.loadIncomeSplit(this)
        funds = FinanceStorage.loadFunds(this)

        buildScreen()

        if (intent?.getBooleanExtra("OPEN_NEW_FINANCE", false) == true) {
            intent.removeExtra("OPEN_NEW_FINANCE")
            openAddEntryDialog()
        }
    }

    private fun buildScreen() {
        val p = ThemeTokens.palette(this)

        rootContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.canvas)
        }
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { view, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            statusBarTopPx = sysBars.top
            navBarBottomPx = sysBars.bottom
            view.setPadding(0, statusBarTopPx, 0, navBarBottomPx)
            insets
        }
        rootContainer.setPadding(0, statusBarTopPx, 0, navBarBottomPx)
        ViewCompat.requestApplyInsets(rootContainer)

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val contentWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 22, 24, 18)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 18)
        }
        val titleView = TextView(this).apply {
            text = "Finance"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val addBtn = TextView(this).apply {
            text = "+ Entry"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.onAccent)
            background = ThemeTokens.surfaceDrawable(p.accent, p.accent, 10f, 0)
            setPadding(16, 10, 16, 10)
            setOnClickListener { openAddEntryDialog() }
        }
        topBar.addView(titleView)
        topBar.addView(addBtn)
        contentWrap.addView(topBar)

        val summaryCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 18)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 18f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20 }
        }
        summaryText = TextView(this).apply {
            textSize = 28f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            ThemeTokens.applyTabularNumbers(this)
        }
        summarySubText = TextView(this).apply {
            textSize = 13f
            setTextColor(p.textSecondary)
            setPadding(0, 6, 0, 0)
            ThemeTokens.applyTabularNumbers(this)
        }
        summaryCard.addView(summaryText)
        summaryCard.addView(summarySubText)
        contentWrap.addView(summaryCard)

        val splitCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 18)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 18f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20 }
        }
        val splitHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val splitTitle = TextView(this).apply {
            text = "Income Split"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val editSplitBtn = TextView(this).apply {
            text = "Edit"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.accent)
            setPadding(12, 4, 4, 4)
            setOnClickListener { openEditSplitDialog() }
        }
        splitHeader.addView(splitTitle)
        splitHeader.addView(editSplitBtn)
        splitCard.addView(splitHeader)

        splitPieChart = PieChartView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                280
            )
        }
        splitCard.addView(splitPieChart)

        splitLegendText = TextView(this).apply {
            textSize = 12f
            setTextColor(p.textSecondary)
            setPadding(0, 10, 0, 0)
            ThemeTokens.applyTabularNumbers(this)
        }
        splitCard.addView(splitLegendText)
        contentWrap.addView(splitCard)

        val investCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 18)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 18f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20 }
        }
        val investHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val investTitle = TextView(this).apply {
            text = "Allocation"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val refreshPricesBtn = TextView(this).apply {
            text = "Refresh"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textSecondary)
            setPadding(12, 4, 12, 4)
            setOnClickListener { refreshInline(this) }
        }
        val addFundBtn = TextView(this).apply {
            text = "+ Fund"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.accent)
            setPadding(8, 4, 4, 4)
            setOnClickListener { openAddFundDialog() }
        }
        investHeader.addView(investTitle)
        investHeader.addView(refreshPricesBtn)
        investHeader.addView(addFundBtn)
        investCard.addView(investHeader)

        investmentPieChart = PieChartView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                280
            )
        }
        investCard.addView(investmentPieChart)

        investmentLegendText = TextView(this).apply {
            textSize = 12f
            setTextColor(p.textSecondary)
            setPadding(0, 10, 0, 8)
            ThemeTokens.applyTabularNumbers(this)
        }
        investCard.addView(investmentLegendText)

        fundsListContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        investCard.addView(fundsListContainer)
        contentWrap.addView(investCard)

        val chartsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 18)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 18f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20 }
        }
        val chartsTitle = TextView(this).apply {
            text = "Cashflow, Market Mix & Trend"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            setPadding(0, 0, 0, 12)
        }
        cashflowChart = PieChartView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 220)
        }
        marketChart = PieChartView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 220).apply {
                topMargin = 12
            }
        }
        cashflowBarChart = BarChartView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 250).apply {
                topMargin = 16
            }
        }
        balanceTrendChart = TrendLineView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 230).apply {
                topMargin = 16
            }
        }
        chartsCard.addView(chartsTitle)
        chartsCard.addView(cashflowChart)
        chartsCard.addView(marketChart)
        chartsCard.addView(cashflowBarChart)
        chartsCard.addView(balanceTrendChart)
        contentWrap.addView(chartsCard)

        contentWrap.addView(ThemeTokens.sectionLabel(this, "Ledger").apply {
            setPadding(4, 24, 0, 14)
        })

        listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        contentWrap.addView(listContainer)

        scrollView.addView(contentWrap)
        rootContainer.addView(scrollView)

        val bottomBar = UiShell.buildBottomNavBar(
            activity = this,
            currentSection = AppSection.FINANCE,
            onQuickCreateNote = { isChecklist ->
                startActivity(
                    Intent(this, NotesActivity::class.java)
                        .putExtra("OPEN_NEW_CHECKLIST", isChecklist)
                )
            },
            onQuickCreateEvent = {
                startActivity(Intent(this, MainActivity::class.java))
            },
            onQuickCreateFinance = {
                openAddEntryDialog()
            },
            onThemeChanged = {
                buildScreen()
            }
        )
        rootContainer.addView(bottomBar)

        setContentView(rootContainer)
        renderFinance()
    }

    private fun renderFinance() {
        val p = ThemeTokens.palette(this)
        val totalIncome = entries.filter { it.isIncome }.sumOf { it.amount }
        val totalExpense = entries.filter { !it.isIncome }.sumOf { it.amount }
        val balance = totalIncome - totalExpense

        summaryText.text = String.format(Locale.getDefault(), "₹%.2f", balance)
        summarySubText.text = String.format(
            Locale.getDefault(),
            "+₹%.0f in  ·  -₹%.0f out",
            totalIncome,
            totalExpense
        )

        val survivalAmt = totalIncome * (splitConfig.survivalPercent / 100.0)
        val investAmt = totalIncome * (splitConfig.investmentPercent / 100.0)
        val lifestyleAmt = totalIncome * (splitConfig.lifestylePercent / 100.0)

        val survivalHex = String.format("#%06X", 0xFFFFFF and p.survivalSlice)
        val investHex = String.format("#%06X", 0xFFFFFF and p.investmentSlice)
        val lifestyleHex = String.format("#%06X", 0xFFFFFF and p.lifestyleSlice)

        splitPieChart.setData(
            listOf(
                ChartSlice("Survival", splitConfig.survivalPercent.toFloat(), survivalHex),
                ChartSlice("Investment", splitConfig.investmentPercent.toFloat(), investHex),
                ChartSlice("Lifestyle", splitConfig.lifestylePercent.toFloat(), lifestyleHex)
            )
        )

        splitLegendText.text = String.format(
            Locale.getDefault(),
            "Survival %.0f%% (₹%.0f)  ·  Invest %.0f%% (₹%.0f)  ·  Lifestyle %.0f%% (₹%.0f)",
            splitConfig.survivalPercent, survivalAmt,
            splitConfig.investmentPercent, investAmt,
            splitConfig.lifestylePercent, lifestyleAmt
        )

        val paletteHexes = listOf(
            survivalHex, investHex, lifestyleHex,
            "#0D9488", "#2563EB", "#D97706", "#DC2626", "#7C3AED"
        )
        val fundSlices = funds.mapIndexed { idx, f ->
            ChartSlice(f.name, f.allocationPercent.toFloat(), paletteHexes[idx % paletteHexes.size])
        }
        investmentPieChart.setData(fundSlices)

        val totalFundPct = funds.sumOf { it.allocationPercent }
        val indiaPct = funds.filter { it.market.contains("India", ignoreCase = true) }.sumOf { it.allocationPercent }
        val globalPct = funds.filter { it.market.contains("Global", ignoreCase = true) }.sumOf { it.allocationPercent }
        val pctWarning = if (abs(totalFundPct - 100.0) > 0.01) " · check 100%" else ""

        investmentLegendText.text = String.format(
            Locale.getDefault(),
            "%.0f%%%s  ·  India %.0f%%  ·  Global %.0f%%",
            totalFundPct, pctWarning, indiaPct, globalPct
        )

        fundsListContainer.removeAllViews()
        for ((idx, fund) in funds.withIndex()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 8, 0, 8)
            }
            val amt = investAmt * (fund.allocationPercent / 100.0)
            val pricePart = if (fund.lastPrice != null) {
                String.format(Locale.getDefault(), " · %.2f", fund.lastPrice)
            } else {
                ""
            }
            val info = TextView(this).apply {
                text = String.format(
                    Locale.getDefault(),
                    "%s [%s] · %.0f%% (₹%.0f)%s",
                    fund.name, fund.market, fund.allocationPercent, amt, pricePart
                )
                textSize = 13f
                setTextColor(Color.parseColor(paletteHexes[idx % paletteHexes.size]))
                setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                ThemeTokens.applyTabularNumbers(this)
            }
            val delBtn = TextView(this).apply {
                text = "Remove"
                textSize = 12f
                setTextColor(p.textMuted)
                setPadding(12, 4, 4, 4)
                setOnClickListener {
                    funds.removeAll { it.id == fund.id }
                    FinanceStorage.saveFunds(this@FinanceActivity, funds)
                    renderFinance()
                }
            }
            row.addView(info)
            row.addView(delBtn)
            fundsListContainer.addView(row)
        }

        val posHex = String.format("#%06X", 0xFFFFFF and p.positive)
        val negHex = String.format("#%06X", 0xFFFFFF and p.negative)
        cashflowChart.setData(
            listOf(
                ChartSlice("Income", totalIncome.toFloat(), posHex),
                ChartSlice("Expense", totalExpense.toFloat(), negHex)
            )
        )
        marketChart.setData(
            listOf(
                ChartSlice("India", indiaPct.toFloat(), survivalHex),
                ChartSlice("Global", globalPct.toFloat(), investHex)
            )
        )
        cashflowBarChart.setData(
            listOf(
                BarDatum("Income", totalIncome.toFloat(), p.positive),
                BarDatum("Expense", totalExpense.toFloat(), p.negative),
                BarDatum("Net", balance.toFloat(), p.accent)
            ),
            p.textSecondary,
            p.border
        )
        var running = 0.0
        val trendValues = entries.reversed().map { entry ->
            running += if (entry.isIncome) entry.amount else -entry.amount
            running.toFloat()
        }
        balanceTrendChart.setSeries(trendValues, p.accent, p.textMuted)

        listContainer.removeAllViews()
        if (entries.isEmpty()) {
            val empty = TextView(this).apply {
                text = "No entries yet."
                textSize = 14f
                setTextColor(p.textMuted)
                setPadding(0, 20, 0, 0)
            }
            listContainer.addView(empty)
            return
        }

        for (entry in entries) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(20, 16, 20, 16)
                background = ThemeTokens.surfaceDrawable(p.surface, p.border, 16f, 1)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 20 }
            }

            val topLine = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val titleLabel = TextView(this).apply {
                text = entry.title
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(p.textPrimary)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val amountLabel = TextView(this).apply {
                val sign = if (entry.isIncome) "+" else "-"
                text = String.format(Locale.getDefault(), "%s₹%.0f", sign, entry.amount)
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (entry.isIncome) p.positive else p.negative)
                ThemeTokens.applyTabularNumbers(this)
            }
            topLine.addView(titleLabel)
            topLine.addView(amountLabel)
            card.addView(topLine)

            val footer = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 8, 0, 0)
            }
            val meta = TextView(this).apply {
                val notePart = if (entry.note.isNotBlank()) " · ${entry.note}" else ""
                text = "${entry.category} · ${FinanceStorage.formatDate(entry.createdAt)}$notePart"
                textSize = 12f
                setTextColor(p.textMuted)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val deleteBtn = TextView(this).apply {
                text = "Delete"
                textSize = 12f
                setTextColor(p.textMuted)
                setPadding(12, 2, 0, 2)
                setOnClickListener {
                    entries.removeAll { it.id == entry.id }
                    FinanceStorage.saveEntries(this@FinanceActivity, entries)
                    renderFinance()
                }
            }
            footer.addView(meta)
            footer.addView(deleteBtn)
            card.addView(footer)

            listContainer.addView(card)
        }
    }

    private fun openEditSplitDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 28, 36, 16)
        }
        val survivalInput = EditText(this).apply {
            hint = "Survival %"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(splitConfig.survivalPercent.toString())
        }
        val investInput = EditText(this).apply {
            hint = "Investment %"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(splitConfig.investmentPercent.toString())
        }
        val lifestyleInput = EditText(this).apply {
            hint = "Lifestyle %"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(splitConfig.lifestylePercent.toString())
        }
        layout.addView(survivalInput)
        layout.addView(investInput)
        layout.addView(lifestyleInput)

        AlertDialog.Builder(this)
            .setTitle("Income Split (100%)")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val s = survivalInput.text.toString().toDoubleOrNull() ?: 0.0
                val i = investInput.text.toString().toDoubleOrNull() ?: 0.0
                val l = lifestyleInput.text.toString().toDoubleOrNull() ?: 0.0
                val sum = s + i + l
                if (s < 0 || i < 0 || l < 0 || abs(sum - 100.0) > 0.01) {
                    Toast.makeText(this, "Total must equal 100% (currently $sum%)", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                splitConfig = IncomeSplitConfig(s, i, l)
                FinanceStorage.saveIncomeSplit(this, splitConfig)
                renderFinance()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openAddFundDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 28, 36, 16)
        }
        val nameInput = EditText(this).apply {
            hint = "Fund name (e.g. Nifty 50 Index, S&P 500 ETF)"
        }
        val pctInput = EditText(this).apply {
            hint = "Allocation % (e.g. 25)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val indiaCheck = CheckBox(this).apply {
            text = "India"
            isChecked = true
        }
        val globalCheck = CheckBox(this).apply {
            text = "Global"
            isChecked = false
        }
        val marketRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(indiaCheck)
            addView(globalCheck)
        }

        layout.addView(nameInput)
        layout.addView(pctInput)
        layout.addView(marketRow)

        AlertDialog.Builder(this)
            .setTitle("Add Fund")
            .setView(layout)
            .setPositiveButton("Add") { _, _ ->
                val cleanName = nameInput.text.toString().trim()
                val pct = pctInput.text.toString().toDoubleOrNull()
                if (cleanName.isEmpty() || pct == null || pct <= 0.0 || pct > 100.0) {
                    Toast.makeText(this, "Enter a valid fund name and %", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val market = when {
                    indiaCheck.isChecked && globalCheck.isChecked -> "India + Global"
                    globalCheck.isChecked -> "Global"
                    indiaCheck.isChecked -> "India"
                    else -> "Unassigned"
                }
                funds.add(InvestmentFund(name = cleanName, market = market, allocationPercent = pct))
                FinanceStorage.saveFunds(this, funds)
                renderFinance()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openAddEntryDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 28, 36, 16)
        }
        val titleInput = EditText(this).apply { hint = "Title (e.g. Lunch, Rent)" }
        val amountInput = EditText(this).apply {
            hint = "Amount"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val categoryInput = EditText(this).apply {
            hint = "Bucket (Survival, Investment, Lifestyle, Income)"
            setText("Survival")
        }
        val noteInput = EditText(this).apply { hint = "Note (optional)" }
        val incomeCheck = CheckBox(this).apply {
            text = "Income (unchecked = Expense)"
            isChecked = false
        }

        layout.addView(titleInput)
        layout.addView(amountInput)
        layout.addView(categoryInput)
        layout.addView(noteInput)
        layout.addView(incomeCheck)

        AlertDialog.Builder(this)
            .setTitle("New Entry")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val cleanTitle = titleInput.text.toString().trim()
                val amountVal = amountInput.text.toString().trim().toDoubleOrNull()
                if (cleanTitle.isEmpty() || amountVal == null || amountVal <= 0.0) {
                    Toast.makeText(this, "Enter a valid title and amount", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                entries.add(
                    0,
                    FinanceEntry(
                        title = cleanTitle,
                        amount = amountVal,
                        isIncome = incomeCheck.isChecked,
                        category = categoryInput.text.toString().trim().ifEmpty { "General" },
                        note = noteInput.text.toString().trim()
                    )
                )
                FinanceStorage.saveEntries(this, entries)
                renderFinance()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun refreshInline(label: TextView) {
        if (funds.isEmpty()) {
            Toast.makeText(this, "Add a fund first", Toast.LENGTH_SHORT).show()
            return
        }
        val symbolMap = funds.associateWith { MarketDataClient.defaultSymbolFor(it) }
        label.isEnabled = false
        label.text = "..."
        MarketDataClient.fetchQuotes(symbolMap.values.toList()) { quotes, error ->
            runOnUiThread {
                label.isEnabled = true
                label.text = "Refresh"
                var updatedCount = 0
                for ((fund, sym) in symbolMap) {
                    val q = quotes[sym]
                    if (q != null) {
                        fund.symbol = sym
                        fund.lastPrice = q.price
                        fund.lastUpdatedAt = q.fetchedAt
                        updatedCount++
                    }
                }
                if (updatedCount > 0) {
                    FinanceStorage.saveFunds(this, funds)
                    renderFinance()
                    Toast.makeText(this, "Updated $updatedCount fund(s)", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, error ?: "No quotes updated", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}