package com.example.personalfinance

import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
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

    private lateinit var summaryText: TextView
    private lateinit var summarySubText: TextView
    private lateinit var splitLegendText: TextView
    private lateinit var splitStackedBar: StackedBarView
    private lateinit var investmentLegendText: TextView
    private lateinit var fundBarsChart: HorizontalBarChartView
    private lateinit var cashflowChart: PieChartView
    private lateinit var cashflowLegendContainer: LinearLayout
    private lateinit var cashflowBarChart: BarChartView
    private lateinit var bucketBarChart: HorizontalBarChartView
    private lateinit var balanceTrendChart: TrendLineView
    private lateinit var fundsListContainer: LinearLayout
    private lateinit var listContainer: LinearLayout

    private val themeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == UiShell.ACTION_THEME_CHANGED) {
                buildScreen()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        entries = FinanceStorage.loadEntries(this)
        splitConfig = FinanceStorage.loadIncomeSplit(this)
        funds = FinanceStorage.loadFunds(this)

        registerThemeReceiver()
        buildScreen()

        if (intent?.getBooleanExtra("OPEN_NEW_FINANCE", false) == true) {
            intent.removeExtra("OPEN_NEW_FINANCE")
            openEditEntryDialog(existing = null)
        }
    }

    override fun onResume() {
        super.onResume()
        entries = FinanceStorage.loadEntries(this)
        splitConfig = FinanceStorage.loadIncomeSplit(this)
        funds = FinanceStorage.loadFunds(this)
        if (::listContainer.isInitialized) {
            renderFinance()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(themeReceiver) }
        super.onDestroy()
    }

    private fun registerThemeReceiver() {
        val filter = IntentFilter(UiShell.ACTION_THEME_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(themeReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(themeReceiver, filter)
        }
    }

    private fun buildScreen() {
        val p = ThemeTokens.palette(this)
        ThemeTokens.applySystemBars(this, p)

        val rootContainer = FrameLayout(this).apply {
            setBackgroundColor(p.canvas)
        }

        val scrollView = ScrollView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            clipToPadding = false
            setPadding(24, 22, 24, 260)
        }
        ViewCompat.setOnApplyWindowInsetsListener(scrollView) { view, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(24, sysBars.top + 18, 24, sysBars.bottom + 240)
            insets
        }
        scrollView.post { ViewCompat.requestApplyInsets(scrollView) }

        val contentWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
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
            ThemeTokens.stylePillChip(this, p, filled = true)
            setOnClickListener { openEditEntryDialog(existing = null) }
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
            text = "Paycheck Plan"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val editSplitBtn = TextView(this).apply {
            text = "Edit"
            ThemeTokens.stylePillChip(this, p, filled = false)
            setOnClickListener { openEditSplitDialog() }
        }
        splitHeader.addView(splitTitle)
        splitHeader.addView(editSplitBtn)
        splitCard.addView(splitHeader)

        splitStackedBar = StackedBarView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 58)
                .apply { topMargin = 14 }
        }
        splitCard.addView(splitStackedBar)

        splitLegendText = TextView(this).apply {
            textSize = 12f
            setTextColor(p.textSecondary)
            setPadding(0, 12, 0, 0)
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
            text = "Savings & Funds"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val refreshPricesBtn = TextView(this).apply {
            text = "Refresh"
            ThemeTokens.stylePillChip(this, p, filled = false)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 8 }
            setOnClickListener { refreshInline(this) }
        }
        val addFundBtn = TextView(this).apply {
            text = "+ Fund"
            ThemeTokens.stylePillChip(this, p, filled = false)
            setOnClickListener { openAddFundDialog() }
        }
        investHeader.addView(investTitle)
        investHeader.addView(refreshPricesBtn)
        investHeader.addView(addFundBtn)
        investCard.addView(investHeader)

        fundBarsChart = HorizontalBarChartView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 240)
                .apply { topMargin = 12 }
        }
        investCard.addView(fundBarsChart)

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

        fun chartHeading(label: String) = TextView(this).apply {
            text = label
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            setPadding(0, 16, 0, 8)
        }

        chartsCard.addView(
            TextView(this).apply {
                text = "Monthly Summary (In, Out, Leftover)"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(p.textPrimary)
                setPadding(0, 0, 0, 8)
            }
        )
        cashflowBarChart = BarChartView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 230)
        }
        chartsCard.addView(cashflowBarChart)

        chartsCard.addView(chartHeading("Balance Over Time"))
        balanceTrendChart = TrendLineView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 220)
        }
        chartsCard.addView(balanceTrendChart)

        chartsCard.addView(chartHeading("Spending by Category"))
        bucketBarChart = HorizontalBarChartView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 240)
        }
        chartsCard.addView(bucketBarChart)

        chartsCard.addView(chartHeading("Money In vs. Money Out Share"))
        cashflowChart = PieChartView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 190)
        }
        cashflowLegendContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        chartsCard.addView(cashflowChart)
        chartsCard.addView(cashflowLegendContainer)

        contentWrap.addView(chartsCard)

        contentWrap.addView(ThemeTokens.sectionLabel(this, "Recent Money Log"))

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
                renderFinance()
            },
            onQuickCreateFinance = {
                openEditEntryDialog(existing = null)
            },
            onThemeChanged = {
                buildScreen()
            }
        ).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }
        rootContainer.addView(bottomBar)

        setContentView(rootContainer)
        renderFinance()
    }

    private fun renderFinance() {
        val p = ThemeTokens.palette(this)
        val mode = ThemeTokens.loadMode(this)
        val totalIncome = entries.filter { it.isIncome }.sumOf { it.amount }
        val totalExpense = entries.filter { !it.isIncome }.sumOf { it.amount }
        val balance = totalIncome - totalExpense

        summaryText.text = String.format(Locale.getDefault(), "₹ %.2f", balance)
        summarySubText.text = String.format(
            Locale.getDefault(),
            "+ ₹ %.0f in  ·  - ₹ %.0f out",
            totalIncome,
            totalExpense
        )

        val survivalAmt = totalIncome * (splitConfig.survivalPercent / 100.0)
        val investAmt = totalIncome * (splitConfig.investmentPercent / 100.0)
        val lifestyleAmt = totalIncome * (splitConfig.lifestylePercent / 100.0)

        val survivalHex = String.format("#%06X", 0xFFFFFF and p.survivalSlice)
        val investHex = String.format("#%06X", 0xFFFFFF and p.investmentSlice)
        val lifestyleHex = String.format("#%06X", 0xFFFFFF and p.lifestyleSlice)

        splitStackedBar.setSegments(
            listOf(
                BarDatum("Essentials", splitConfig.survivalPercent.toFloat(), p.survivalSlice),
                BarDatum("Savings", splitConfig.investmentPercent.toFloat(), p.investmentSlice),
                BarDatum("Extras", splitConfig.lifestylePercent.toFloat(), p.lifestyleSlice)
            )
        )

        splitLegendText.text = String.format(
            Locale.getDefault(),
            "Essentials %.0f% % ( ₹ %.0f )  ·  Savings %.0f% % ( ₹ %.0f )  ·  LifeStyle %.0f% % ( ₹ %.0f )",
            splitConfig.survivalPercent, survivalAmt,
            splitConfig.investmentPercent, investAmt,
            splitConfig.lifestylePercent, lifestyleAmt
        )

        val paletteHexes = listOf(
            survivalHex, investHex, lifestyleHex,
            "#4B6B66", "#4D6282", "#8A734E", "#8A565A", "#685B7D"
        )
        val fundBars = funds.mapIndexed { idx, f ->
            val isLatteGlobal = mode == AppThemeMode.LATTE &&
                f.market.contains("Global", ignoreCase = true)
            val barColor = if (isLatteGlobal) {
                p.borderStrong
            } else {
                Color.parseColor(paletteHexes[idx % paletteHexes.size])
            }
            BarDatum(
                label = "${f.name} (${f.market})",
                value = (investAmt * (f.allocationPercent / 100.0)).toFloat().coerceAtLeast(f.allocationPercent.toFloat()),
                color = barColor
            )
        }.ifEmpty { listOf(BarDatum("No funds yet", 0f, p.border)) }
        fundBarsChart.setData(fundBars, p.textSecondary, p.border)

        val totalFundPct = funds.sumOf { it.allocationPercent }
        val indiaPct = funds.filter { it.market.contains("India", ignoreCase = true) }.sumOf { it.allocationPercent }
        val globalPct = funds.filter { it.market.contains("Global", ignoreCase = true) }.sumOf { it.allocationPercent }
        val pctWarning = if (abs(totalFundPct - 100.0) > 0.01) " · total ${totalFundPct.toInt()}%" else ""

        investmentLegendText.text = String.format(
            Locale.getDefault(),
            "India %.0f%%  ·  Global %.0f%%%s  ·  idx = market benchmark (not ₹ balance)",
            indiaPct, globalPct, pctWarning
        )

        fundsListContainer.removeAllViews()
        for (fund in funds) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 8, 0, 8)
            }
            val amt = investAmt * (fund.allocationPercent / 100.0)
            val pricePart = if (fund.lastPrice != null) {
                val sym = fund.symbol.ifBlank { MarketDataClient.defaultSymbolFor(fund) }
                String.format(Locale.getDefault(), " · idx %.2f (%s)", fund.lastPrice, sym)
            } else {
                ""
            }
            val isLatteGlobal = mode == AppThemeMode.LATTE &&
                fund.market.contains("Global", ignoreCase = true)
            val info = TextView(this).apply {
                text = String.format(
                    Locale.getDefault(),
                    "%s [ %s ] · %.0f% % ( ₹ %.0f ) %s",
                    fund.name, fund.market, fund.allocationPercent, amt, pricePart
                )
                textSize = 13f
                setTextColor(if (isLatteGlobal) p.textSecondary else p.textPrimary)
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

        cashflowBarChart.setData(
            listOf(
                BarDatum("In", totalIncome.toFloat(), p.positive),
                BarDatum("Out", totalExpense.toFloat(), p.negative),
                BarDatum("Left", balance.toFloat(), p.accent)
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

        val expenseByCategory = entries
            .filter { !it.isIncome }
            .groupBy { it.category.ifBlank { "General" } }
            .map { (cat, list) -> BarDatum(cat, list.sumOf { it.amount }.toFloat(), p.warning) }
            .ifEmpty { listOf(BarDatum("No spending yet", 0f, p.border)) }
        bucketBarChart.setData(expenseByCategory, p.textSecondary, p.border)

        val posHex = String.format("#%06X", 0xFFFFFF and p.positive)
        val negHex = String.format("#%06X", 0xFFFFFF and p.negative)
        val cashflowSlices = listOf(
            ChartSlice("Money In", totalIncome.toFloat(), posHex),
            ChartSlice("Money Out", totalExpense.toFloat(), negHex)
        )
        cashflowChart.setData(cashflowSlices)
        cashflowLegendContainer.removeAllViews()
        cashflowLegendContainer.addView(ChartLegendHelper.buildLegend(this, cashflowSlices, p))

        listContainer.removeAllViews()
        if (entries.isEmpty()) {
            listContainer.addView(TextView(this).apply {
                text = "No entries yet."
                textSize = 14f
                setTextColor(p.textMuted)
                setPadding(0, 20, 0, 0)
            })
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
                text = String.format(Locale.getDefault(), "%s ₹ %.0f", sign, entry.amount)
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
            val editBtn = TextView(this).apply {
                text = "Edit"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(p.accent)
                setPadding(12, 2, 8, 2)
                setOnClickListener { openEditEntryDialog(entry) }
            }
            val deleteBtn = TextView(this).apply {
                text = "Delete"
                textSize = 12f
                setTextColor(p.negative)
                setPadding(10, 2, 0, 2)
                setOnClickListener {
                    entries.removeAll { it.id == entry.id }
                    FinanceStorage.saveEntries(this@FinanceActivity, entries)
                    renderFinance()
                }
            }
            footer.addView(meta)
            footer.addView(editBtn)
            footer.addView(deleteBtn)
            card.addView(footer)

            listContainer.addView(card)
        }
    }

    private fun openEditSplitDialog() {
        val p = ThemeTokens.palette(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 28, 36, 16)
        }
        val survivalInput = EditText(this).apply {
            hint = "Essentials %"
            setTextColor(p.textPrimary); setHintTextColor(p.textMuted)
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(splitConfig.survivalPercent.toString())
        }
        val investInput = EditText(this).apply {
            hint = "Savings %"
            setTextColor(p.textPrimary); setHintTextColor(p.textMuted)
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(splitConfig.investmentPercent.toString())
        }
        val lifestyleInput = EditText(this).apply {
            hint = "Extras %"
            setTextColor(p.textPrimary); setHintTextColor(p.textMuted)
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(splitConfig.lifestylePercent.toString())
        }
        layout.addView(survivalInput); layout.addView(investInput); layout.addView(lifestyleInput)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Paycheck Plan (100%)")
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
            .create()
        dialog.show()
        UiShell.styleDialog(dialog, this)
    }

    private fun openAddFundDialog() {
        val p = ThemeTokens.palette(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 28, 36, 16)
        }
        val nameInput = EditText(this).apply {
            hint = "Fund name (e.g. Nifty 50 Index, S&P 500 ETF)"
            setTextColor(p.textPrimary); setHintTextColor(p.textMuted)
        }
        val pctInput = EditText(this).apply {
            hint = "Share % (e.g. 25)"
            setTextColor(p.textPrimary); setHintTextColor(p.textMuted)
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val indiaCheck = CheckBox(this).apply { text = "India"; isChecked = true; setTextColor(p.textPrimary) }
        val globalCheck = CheckBox(this).apply { text = "Global"; isChecked = false; setTextColor(p.textPrimary) }
        val marketRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(indiaCheck); addView(globalCheck)
        }
        layout.addView(nameInput); layout.addView(pctInput); layout.addView(marketRow)

        val dialog = AlertDialog.Builder(this)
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
            .create()
        dialog.show()
        UiShell.styleDialog(dialog, this)
    }

    private fun openEditEntryDialog(existing: FinanceEntry?) {
        val p = ThemeTokens.palette(this)
        val isEdit = existing != null
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 28, 36, 16)
        }
        val titleInput = EditText(this).apply {
            hint = "Title (e.g. Lunch, Rent)"
            setText(existing?.title.orEmpty())
            setTextColor(p.textPrimary); setHintTextColor(p.textMuted)
        }
        val amountInput = EditText(this).apply {
            hint = "Amount"
            setText(existing?.amount?.takeIf { it > 0.0 }?.toString().orEmpty())
            setTextColor(p.textPrimary); setHintTextColor(p.textMuted)
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val categoryInput = EditText(this).apply {
            hint = "Category (Essentials, Savings, Extras, Income)"
            setText(existing?.category ?: "Essentials")
            setTextColor(p.textPrimary); setHintTextColor(p.textMuted)
        }
        val noteInput = EditText(this).apply {
            hint = "Note (optional)"
            setText(existing?.note.orEmpty())
            setTextColor(p.textPrimary); setHintTextColor(p.textMuted)
        }
        val incomeCheck = CheckBox(this).apply {
            text = "Money In (unchecked = Money Out)"
            isChecked = existing?.isIncome ?: false
            setTextColor(p.textPrimary)
        }

        layout.addView(titleInput); layout.addView(amountInput); layout.addView(categoryInput)
        layout.addView(noteInput); layout.addView(incomeCheck)

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (isEdit) "Edit Money Entry" else "New Money Entry")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val cleanTitle = titleInput.text.toString().trim()
                val amountVal = amountInput.text.toString().trim().toDoubleOrNull()
                if (cleanTitle.isEmpty() || amountVal == null || amountVal <= 0.0) {
                    Toast.makeText(this, "Enter a valid title and amount", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val cleanCat = categoryInput.text.toString().trim().ifEmpty { "General" }
                val cleanNote = noteInput.text.toString().trim()
                if (existing != null) {
                    existing.title = cleanTitle
                    existing.amount = amountVal
                    existing.isIncome = incomeCheck.isChecked
                    existing.category = cleanCat
                    existing.note = cleanNote
                } else {
                    entries.add(
                        0,
                        FinanceEntry(
                            title = cleanTitle,
                            amount = amountVal,
                            isIncome = incomeCheck.isChecked,
                            category = cleanCat,
                            note = cleanNote
                        )
                    )
                }
                FinanceStorage.saveEntries(this, entries)
                renderFinance()
            }
            .setNegativeButton("Cancel", null)
            .create()
        dialog.show()
        UiShell.styleDialog(dialog, this)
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