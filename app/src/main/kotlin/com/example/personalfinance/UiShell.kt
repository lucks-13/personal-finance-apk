package com.example.personalfinance

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView

enum class AppSection {
    DASHBOARD,
    NOTES,
    CALENDER
}

object UiShell {

    fun buildBottomNavBar(
        activity: Activity,
        currentSection: AppSection,
        onQuickCreateNote: (Boolean) -> Unit,
        onQuickCreateNote: () -> Unit
    ) : View {
        val bar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(16, 12, 16, 16)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.WHITE)
                setStroke(2, Color.parseColor("#E0E3E7"))
            }
        }

        val switcherBtn = Button(activity).apply {
            text = when (currentSection) {
                AppSection.DASHBOARD -> "Home"
                AppSection.NOTES -> "Notes"
                AppSection.CALENDER -> "Calendar"
            }
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            layoutP
        }
    }
}