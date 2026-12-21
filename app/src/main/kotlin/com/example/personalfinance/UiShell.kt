package com.example.personalfinance

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView

enum class AppSection {
    DASHBOARD,
    FINANCE,
    NOTES,
    CALENDAR
}

object UiShell {

    fun buildBottomNavBar(
        activity: Activity,
        currentSection: AppSection,
        onQuickCreateNote: (Boolean) -> Unit,
        onQuickCreateEvent: () -> Unit,
        onQuickCreateFinance: () -> Unit = {},
        onThemeChanged: (() -> Unit)? = null
    ): View {
        val p = ThemeTokens.palette(activity)

        val wrapper = FrameLayout(activity).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(36, 8, 36, 18)
        }

        val pill = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16, 10, 16, 10)
            background = ThemeTokens.surfaceDrawable(
                fillColor = p.surface,
                strokeColor = p.borderStrong,
                radiusPx = 64f,
                strokeWidthPx = 1
            )
            elevation = 8f
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        fun navTab(label: String, isActive: Boolean, onClick: () -> Unit): LinearLayout {
            return LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(12, 10, 12, 10)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { onClick() }
                setOnLongClickListener { view ->
                    showQuickMenu(activity, currentSection, view, onThemeChanged)
                    true
                }

                val tv = TextView(activity).apply {
                    text = label
                    textSize = 13f
                    setTypeface(null, if (isActive) Typeface.BOLD else Typeface.NORMAL)
                    setTextColor(if (isActive) p.textPrimary else p.textMuted)
                    gravity = Gravity.CENTER
                }
                val indicator = View(activity).apply {
                    setBackgroundColor(if (isActive) p.accent else Color.TRANSPARENT)
                    layoutParams = LinearLayout.LayoutParams(28, 5).apply {
                        topMargin = 6
                    }
                    background = ThemeTokens.surfaceDrawable(
                        fillColor = if (isActive) p.accent else Color.TRANSPARENT,
                        strokeColor = Color.TRANSPARENT,
                        radiusPx = 8f,
                        strokeWidthPx = 0
                    )
                }
                addView(tv)
                addView(indicator)
            }
        }

        val homeTab = navTab(
            label = "Home",
            isActive = currentSection == AppSection.DASHBOARD || currentSection == AppSection.CALENDAR
        ) {
            navigateTo(activity, MainActivity::class.java, currentSection == AppSection.DASHBOARD)
        }

        val financeTab = navTab(
            label = "Finance",
            isActive = currentSection == AppSection.FINANCE
        ) {
            navigateTo(activity, FinanceActivity::class.java, currentSection == AppSection.FINANCE)
        }

        val addCircle = TextView(activity).apply {
            text = "+"
            textSize = 22f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.onAccent)
            background = ThemeTokens.surfaceDrawable(
                fillColor = p.accent,
                strokeColor = p.accent,
                radiusPx = 999f,
                strokeWidthPx = 0
            )
            layoutParams = LinearLayout.LayoutParams(96, 96).apply {
                leftMargin = 8
                rightMargin = 8
            }
            setOnClickListener {
                showAddChooser(
                    activity = activity,
                    onQuickCreateNote = onQuickCreateNote,
                    onQuickCreateEvent = onQuickCreateEvent,
                    onQuickCreateFinance = onQuickCreateFinance
                )
            }
            setOnLongClickListener { view ->
                showQuickMenu(activity, currentSection, view, onThemeChanged)
                true
            }
        }

        val notesTab = navTab(
            label = "Notes",
            isActive = currentSection == AppSection.NOTES
        ) {
            navigateTo(activity, NotesActivity::class.java, currentSection == AppSection.NOTES)
        }

        pill.addView(homeTab)
        pill.addView(financeTab)
        pill.addView(addCircle)
        pill.addView(notesTab)
        wrapper.addView(pill)

        return wrapper
    }

    private fun showQuickMenu(
        activity: Activity,
        currentSection: AppSection,
        anchor: View,
        onThemeChanged: (() -> Unit)?
    ) {
        val popup = PopupMenu(activity, anchor)
        popup.menu.add(0, 1, 0, "Dashboard")
        popup.menu.add(0, 2, 1, "Finance")
        popup.menu.add(0, 3, 2, "Notes")
        popup.menu.add(1, 10, 3, "Theme: ${ThemeTokens.loadMode(activity).label}")
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> navigateTo(activity, MainActivity::class.java, currentSection == AppSection.DASHBOARD)
                2 -> navigateTo(activity, FinanceActivity::class.java, currentSection == AppSection.FINANCE)
                3 -> navigateTo(activity, NotesActivity::class.java, currentSection == AppSection.NOTES)
                10 -> openThemeChooser(activity, onThemeChanged)
            }
            true
        }
        popup.show()
    }

    private fun openThemeChooser(activity: Activity, onThemeChanged: (() -> Unit)?) {
        val modes = AppThemeMode.entries
        val labels = modes.map { it.label }.toTypedArray()
        val currentIdx = modes.indexOf(ThemeTokens.loadMode(activity)).coerceAtLeast(0)
        AlertDialog.Builder(activity)
            .setTitle("Appearance")
            .setSingleChoiceItems(labels, currentIdx) { dialog, which ->
                ThemeTokens.saveMode(activity, modes[which])
                dialog.dismiss()
                if (onThemeChanged != null) {
                    onThemeChanged()
                } else {
                    activity.recreate()
                }
            }
            .show()
    }

    private fun showAddChooser(
        activity: Activity,
        onQuickCreateNote: (Boolean) -> Unit,
        onQuickCreateEvent: () -> Unit,
        onQuickCreateFinance: () -> Unit
    ) {
        val options = arrayOf(
            "New Finance Entry",
            "Create Note"
        )
        AlertDialog.Builder(activity)
            .setTitle("Quick Add")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        if (activity is FinanceActivity) onQuickCreateFinance()
                        else activity.startActivity(
                            Intent(activity, FinanceActivity::class.java).putExtra("OPEN_NEW_FINANCE", true)
                        )
                    }
                    1 -> {
                        if (activity is NotesActivity) onQuickCreateNote(false)
                        else activity.startActivity(
                            Intent(activity, NotesActivity::class.java).putExtra("OPEN_NEW_CHECKLIST", false)
                        )
                    }
                    else -> onQuickCreateEvent()
                }
            }
            .show()
    }

    private fun navigateTo(activity: Activity, target: Class<out Activity>, alreadyHere: Boolean) {
        if (alreadyHere) return
        val intent = Intent(activity, target).apply {
            flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        }
        activity.startActivity(intent)
    }

    fun cardDrawable(
        bgHex: String = "#FFFFFF",
        borderHex: String = "#DADCE0",
        radius: Float = 20f
    ) = ThemeTokens.surfaceDrawable(
        fillColor = Color.parseColor(bgHex),
        strokeColor = Color.parseColor(borderHex),
        radiusPx = radius,
        strokeWidthPx = 1
    )

    fun sectionLabel(activity: Activity, text: String): TextView =
        ThemeTokens.sectionLabel(activity, text)
}