package com.example.personalfinance

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

enum class AppThemeMode(val label: String) {
    LATTE("Latte"),
    LIGHT("Light"),
    DARK("Dark"),
    BLACK("Pitch Black")
}

data class ThemePalette(
    val isDark: Boolean,
    val canvas: Int,
    val surface: Int,
    val surfaceElevated: Int,
    val navOverlay: Int,
    val border: Int,
    val borderStrong: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val accent: Int,
    val accentSoft: Int,
    val onAccent: Int,
    val positive: Int,
    val negative: Int,
    val warning: Int,
    val survivalSlice: Int,
    val investmentSlice: Int,
    val lifestyleSlice: Int
)

object ThemeTokens {
    private const val PREFS_NAME = "app_theme_prefs"
    private const val KEY_THEME_MODE = "theme_mode"

    val LattePalette = ThemePalette(
        isDark = false,
        canvas = Color.parseColor("#F4F1E8"),
        surface = Color.parseColor("#C9D6A3"),
        surfaceElevated = Color.parseColor("#E6E2D3"),
        navOverlay = Color.parseColor("#F2F4F1E8"),
        border = Color.parseColor("#9FB07B"),
        borderStrong = Color.parseColor("#6B8F47"),
        textPrimary = Color.parseColor("#2F3B24"),
        textSecondary = Color.parseColor("#475838"),
        textMuted = Color.parseColor("#6B8F47"),
        accent = Color.parseColor("#E8B87A"),
        accentSoft = Color.parseColor("#EAE3CE"),
        onAccent = Color.parseColor("#2F3B24"),
        positive = Color.parseColor("#6B8F47"),
        negative = Color.parseColor("#B54B3A"),
        warning = Color.parseColor("#C98A3A"),
        survivalSlice = Color.parseColor("#6B8F47"),
        investmentSlice = Color.parseColor("#4D6B53"),
        lifestyleSlice = Color.parseColor("#E8B87A")
    )

    val LightPalette = ThemePalette(
        isDark = false,
        canvas = Color.parseColor("#FFF4EC"),
        surface = Color.parseColor("#FFC9A8"),
        surfaceElevated = Color.parseColor("#FFE4D1"),
        navOverlay = Color.parseColor("#F2FFF4EC"),
        border = Color.parseColor("#E5A98A"),
        borderStrong = Color.parseColor("#E84A27"),
        textPrimary = Color.parseColor("#3B1F14"),
        textSecondary = Color.parseColor("#5C3323"),
        textMuted = Color.parseColor("#8C553E"),
        accent = Color.parseColor("#E84A27"),
        accentSoft = Color.parseColor("#FFD9C4"),
        onAccent = Color.parseColor("#FFF4EC"),
        positive = Color.parseColor("#2E7D5B"),
        negative = Color.parseColor("#C93A24"),
        warning = Color.parseColor("#FF855B"),
        survivalSlice = Color.parseColor("#FF855B"),
        investmentSlice = Color.parseColor("#E84A27"),
        lifestyleSlice = Color.parseColor("#C47A45")
    )

    val DarkPalette = ThemePalette(
        isDark = true,
        canvas = Color.parseColor("#0D0D0D"),
        surface = Color.parseColor("#1F1F1F"),
        surfaceElevated = Color.parseColor("#292929"),
        navOverlay = Color.parseColor("#E61A1A1A"),
        border = Color.parseColor("#333333"),
        borderStrong = Color.parseColor("#4D4D4B"),
        textPrimary = Color.parseColor("#F5F5F0"),
        textSecondary = Color.parseColor("#C8C8C2"),
        textMuted = Color.parseColor("#8A8A85"),
        accent = Color.parseColor("#D4FF3A"),
        accentSoft = Color.parseColor("#283014"),
        onAccent = Color.parseColor("#0D0D0D"),
        positive = Color.parseColor("#D4FF3A"),
        negative = Color.parseColor("#E06C5A"),
        warning = Color.parseColor("#E5B84B"),
        survivalSlice = Color.parseColor("#B6DB35"),
        investmentSlice = Color.parseColor("#8A8A85"),
        lifestyleSlice = Color.parseColor("#D8A84E")
    )

    val PitchBlackPalette = ThemePalette(
        isDark = true,
        canvas = Color.parseColor("#000000"),
        surface = Color.parseColor("#0C0C0E"),
        surfaceElevated = Color.parseColor("#16161A"),
        navOverlay = Color.parseColor("#D90A0A0C"),
        border = Color.parseColor("#1F1F24"),
        borderStrong = Color.parseColor("#2E2E36"),
        textPrimary = Color.parseColor("#E2D7C8"),
        textSecondary = Color.parseColor("#B9AFA2"),
        textMuted = Color.parseColor("#7C756C"),
        accent = Color.parseColor("#9CA6B2"),
        accentSoft = Color.parseColor("#181B20"),
        onAccent = Color.parseColor("#0C0C0E"),
        positive = Color.parseColor("#C9B47E"),
        negative = Color.parseColor("#D96B5B"),
        warning = Color.parseColor("#7C756C"),
        survivalSlice = Color.parseColor("#D96B5B"),
        investmentSlice = Color.parseColor("#59606B"),
        lifestyleSlice = Color.parseColor("#7C756C")
    )

    fun loadMode(context: Context): AppThemeMode {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_MODE, AppThemeMode.LATTE.name)
        return AppThemeMode.entries.firstOrNull { it.name == raw } ?: AppThemeMode.LATTE
    }

    fun saveMode(context: Context, mode: AppThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
    }

    fun palette(context: Context): ThemePalette {
        return when (loadMode(context)) {
            AppThemeMode.LATTE -> LattePalette
            AppThemeMode.LIGHT -> LightPalette
            AppThemeMode.DARK -> DarkPalette
            AppThemeMode.BLACK -> PitchBlackPalette
        }
    }

    fun applySystemBars(activity: Activity, palette: ThemePalette) {
        val window = activity.window ?: return
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        val decor = window.decorView
        val controller = WindowInsetsControllerCompat(window, decor)
        controller.isAppearanceLightStatusBars = !palette.isDark
        controller.isAppearanceLightNavigationBars = !palette.isDark
        decor.post { ViewCompat.requestApplyInsets(decor) }
    }

    fun surfaceDrawable(
        fillColor: Int,
        strokeColor: Int,
        radiusPx: Float = 18f,
        strokeWidthPx: Int = 1
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(fillColor)
            setStroke(strokeWidthPx, strokeColor)
        }
    }

    fun styleActionButton(button: Button, palette: ThemePalette, primary: Boolean = false) {
        button.isAllCaps = false
        button.textSize = 13f
        button.gravity = Gravity.CENTER
        button.minHeight = 112
        button.minimumHeight = 112
        button.setPadding(24, 16, 24, 16)
        button.setTypeface(null, Typeface.BOLD)
        if (primary) {
            button.setTextColor(palette.onAccent)
            button.background = surfaceDrawable(palette.accent, palette.accent, 14f, 0)
        } else {
            button.setTextColor(palette.textPrimary)
            button.background = surfaceDrawable(palette.surfaceElevated, palette.border, 14f, 1)
        }
    }

    fun noteSurfaceColor(context: Context, storedHex: String): Int {
        val p = palette(context)
        val mode = loadMode(context)
        return when (storedHex.uppercase()) {
            "#FFFFFF" -> p.surface
            "#FFF475" -> when (mode) {
                AppThemeMode.LATTE -> Color.parseColor("#E8B87A")
                AppThemeMode.LIGHT -> Color.parseColor("#FFC9A8")
                AppThemeMode.DARK -> Color.parseColor("#2A2E1A")
                AppThemeMode.BLACK -> Color.parseColor("#1A1916")
            }
            "#CBF0F8" -> when (mode) {
                AppThemeMode.LATTE -> Color.parseColor("#B8C9B2")
                AppThemeMode.LIGHT -> Color.parseColor("#FFD9C4")
                AppThemeMode.DARK -> Color.parseColor("#1B2426")
                AppThemeMode.BLACK -> Color.parseColor("#12161A")
            }
            "#7C2D36" -> when (mode) {
                AppThemeMode.LATTE -> Color.parseColor("#D8A89A")
                AppThemeMode.LIGHT -> Color.parseColor("#F2A697")
                AppThemeMode.DARK -> Color.parseColor("#38191E")
                AppThemeMode.BLACK -> Color.parseColor("#1D0E11")
            }
            "#6E3524" -> when (mode) {
                AppThemeMode.LATTE -> Color.parseColor("#D6B29B")
                AppThemeMode.LIGHT -> Color.parseColor("#E89B7A")
                AppThemeMode.DARK -> Color.parseColor("#341E17")
                AppThemeMode.BLACK -> Color.parseColor("#1B100C")
            }
            "#7A5214" -> when (mode) {
                AppThemeMode.LATTE -> Color.parseColor("#DEC292")
                AppThemeMode.LIGHT -> Color.parseColor("#F4BE8C")
                AppThemeMode.DARK -> Color.parseColor("#382912")
                AppThemeMode.BLACK -> Color.parseColor("#1E160A")
            }
            "#29543B" -> when (mode) {
                AppThemeMode.LATTE -> Color.parseColor("#B5C9A3")
                AppThemeMode.LIGHT -> Color.parseColor("#C7DEC2")
                AppThemeMode.DARK -> Color.parseColor("#172E22")
                AppThemeMode.BLACK -> Color.parseColor("#0D1912")
            }
            "#1E524E" -> when (mode) {
                AppThemeMode.LATTE -> Color.parseColor("#AEC7BE")
                AppThemeMode.LIGHT -> Color.parseColor("#BFD9D4")
                AppThemeMode.DARK -> Color.parseColor("#142E2C")
                AppThemeMode.BLACK -> Color.parseColor("#0B1918")
            }
            "#244866" -> when (mode) {
                AppThemeMode.LATTE -> Color.parseColor("#B4C4D1")
                AppThemeMode.LIGHT -> Color.parseColor("#C5D2E3")
                AppThemeMode.DARK -> Color.parseColor("#162838")
                AppThemeMode.BLACK -> Color.parseColor("#0C151E")
            }
            "#483366" -> when (mode) {
                AppThemeMode.LATTE -> Color.parseColor("#C6BCD4")
                AppThemeMode.LIGHT -> Color.parseColor("#D8C7E3")
                AppThemeMode.DARK -> Color.parseColor("#251B36")
                AppThemeMode.BLACK -> Color.parseColor("#150F1E")
            }
            "#632E52" -> when (mode) {
                AppThemeMode.LATTE -> Color.parseColor("#D4B5C7")
                AppThemeMode.LIGHT -> Color.parseColor("#E8B9CE")
                AppThemeMode.DARK -> Color.parseColor("#33192B")
                AppThemeMode.BLACK -> Color.parseColor("#1C0E18")
            }
            else -> p.surfaceElevated
        }
    }

    fun sectionLabel(context: Context, title: String): TextView {
        val p = palette(context)
        return TextView(context).apply {
            text = title.uppercase()
            textSize = 11f
            letterSpacing = 0.14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textMuted)
            setPadding(4, 28, 0, 12)
        }
    }

    fun applyTabularNumbers(view: TextView) {
        view.fontFeatureSettings = "tnum"
        view.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
    }

    fun stylePillChip(
        chip: TextView,
        palette: ThemePalette,
        filled: Boolean = false,
        tintColor: Int? = null
    ) {
        chip.textSize = 12f
        chip.gravity = Gravity.CENTER
        chip.minHeight = 76
        chip.setPadding(22, 10, 22, 10)
        chip.setTypeface(null, Typeface.BOLD)
        when {
            filled -> {
                val bg = tintColor ?: palette.accent
                chip.setTextColor(palette.onAccent)
                chip.background = surfaceDrawable(bg, bg, 999f, 0)
            }
            tintColor != null -> {
                chip.setTextColor(tintColor)
                chip.background = surfaceDrawable(palette.surfaceElevated, palette.border, 999f, 1)
            }
            else -> {
                chip.setTextColor(palette.textPrimary)
                chip.background = surfaceDrawable(palette.surfaceElevated, palette.border, 999f, 1)
            }
        }
    }

    fun styleIconStepper(chip: TextView, palette: ThemePalette) {
        chip.textSize = 15f
        chip.gravity = Gravity.CENTER
        chip.minHeight = 72
        chip.minWidth = 72
        chip.setPadding(18, 8, 18, 8)
        chip.setTypeface(null, Typeface.BOLD)
        chip.setTextColor(palette.textPrimary)
        chip.background = surfaceDrawable(palette.surfaceElevated, palette.border, 16f, 1)
    }
}