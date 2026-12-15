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
        on
    )
}