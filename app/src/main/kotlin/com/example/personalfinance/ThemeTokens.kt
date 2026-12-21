package com.example.personalfinance

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    BLACK("Pitch Black")
}

data class ThemePalette(
    val isDark: Boolean,
    val canvas: Int,
    val surface: Int,
    val surfaceElevated: Int,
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

    val LightPalette = ThemePalette(
        isDark = false,
        canvas = Color.parseColor("#F6F5F0"),
        surface = Color.parseColor("#FFFFFF"),
        surfaceElevated = Color.parseColor("#EFECE4"),
        border = Color.parseColor("#E3DFD5"),
        borderStrong = Color.parseColor("#C7C1B4"),
        textPrimary = Color.parseColor("#18181B"),
        textSecondary = Color.parseColor("#4A4A52"),
        textMuted = Color.parseColor("#71717A"),
        accent = Color.parseColor("#0F766E"),
        accentSoft = Color.parseColor("#CCFBF1"),
        onAccent = Color.parseColor("#FFFFFF"),
        positive = Color.parseColor("#15803D"),
        negative = Color.parseColor("#B91C1C"),
        warning = Color.parseColor("#B45309"),
        survivalSlice = Color.parseColor("#0F766E"),
        investmentSlice = Color.parseColor("#1D4ED8"),
        lifestyleSlice = Color.parseColor("#D97706")
    )

    val DarkPalette = ThemePalette(
        isDark = true,
        canvas = Color.parseColor("#0E1111"),
        surface = Color.parseColor("#161B1B"),
        surfaceElevated = Color.parseColor("#1F2626"),
        border = Color.parseColor("#2A3333"),
        borderStrong = Color.parseColor("#3E4C4C"),
        textPrimary = Color.parseColor("#F4F4F5"),
        textSecondary = Color.parseColor("#B8C0C0"),
        textMuted = Color.parseColor("#7D8787"),
        accent = Color.parseColor("#2DD4BF"),
        accentSoft = Color.parseColor("#133834"),
        onAccent = Color.parseColor("#06201D"),
        positive = Color.parseColor("#4ADE80"),
        negative = Color.parseColor("#F87171"),
        warning = Color.parseColor("#FBBF24"),
        survivalSlice = Color.parseColor("#2DD4BF"),
        investmentSlice = Color.parseColor("#60A5FA"),
        lifestyleSlice = Color.parseColor("#FBBF24")
    )

    val PitchBlackPalette = ThemePalette(
        isDark = true,
        canvas = Color.parseColor("#000000"),
        surface = Color.parseColor("#0A0A0A"),
        surfaceElevated = Color.parseColor("#141414"),
        border = Color.parseColor("#222222"),
        borderStrong = Color.parseColor("#363636"),
        textPrimary = Color.parseColor("#FAFAFA"),
        textSecondary = Color.parseColor("#B3B3B8"),
        textMuted = Color.parseColor("#6E6E73"),
        accent = Color.parseColor("#34D399"),
        accentSoft = Color.parseColor("#0B291E"),
        onAccent = Color.parseColor("#03150E"),
        positive = Color.parseColor("#4ADE80"),
        negative = Color.parseColor("#FB7185"),
        warning = Color.parseColor("#FBBF24"),
        survivalSlice = Color.parseColor("#34D399"),
        investmentSlice = Color.parseColor("#60A5FA"),
        lifestyleSlice = Color.parseColor("#FBBF24")
    )

    fun loadMode(context: Context): AppThemeMode {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        return AppThemeMode.entries.firstOrNull { it.name == raw } ?: AppThemeMode.SYSTEM
    }

    fun saveMode(context: Context, mode: AppThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
    }

    fun palette(context: Context): ThemePalette {
        return when (loadMode(context)) {
            AppThemeMode.LIGHT -> LightPalette
            AppThemeMode.DARK -> DarkPalette
            AppThemeMode.BLACK -> PitchBlackPalette
            AppThemeMode.SYSTEM -> {
                val nightFlag = context.resources.configuration.uiMode and
                    Configuration.UI_MODE_NIGHT_MASK
                if (nightFlag == Configuration.UI_MODE_NIGHT_YES) {
                    DarkPalette
                } else {
                    LightPalette
                }
            }
        }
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

    fun noteSurfaceColor(context: Context, storedHex: String): Int {
        val p = palette(context)
        val parsed = runCatching { Color.parseColor(storedHex) }.getOrDefault(Color.WHITE)
        if (!p.isDark) return parsed
        return when (storedHex.uppercase()) {
            "#FFFFFF", "#FFF475", "#CBF0F8" -> if (p.canvas == Color.BLACK) Color.parseColor("#0D0D0D") else Color.parseColor("#1D2426")
            "#7C2D36" -> Color.parseColor("#2A1216")
            "#6E3524" -> Color.parseColor("#261510")
            "#7A5214" -> Color.parseColor("#291E0D")
            "#29543B" -> Color.parseColor("#102218")
            "#1E524E" -> Color.parseColor("#0E2220")
            "#244866" -> Color.parseColor("#101D29")
            "#483366" -> Color.parseColor("#1B1326")
            "#632E52" -> Color.parseColor("#261220")
            else -> if (p.canvas == Color.BLACK) Color.parseColor("#0D0D0D") else Color.parseColor("#1D2426")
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
            setPadding(4, 26, 0, 12)
        }
    }

    fun applyTabularNumbers(view: TextView) {
        view.fontFeatureSettings = "tnum"
        view.textAlignment = View.TEXT_ALIGNMENT_VIEW_START
    }
}