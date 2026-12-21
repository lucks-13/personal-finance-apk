package com.example.personalfinance

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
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

    val LightPalette = ThemePalette(
        isDark = false,
        canvas = Color.parseColor("#F6F5F0"),
        surface = Color.parseColor("#FFFFFF"),
        surfaceElevated = Color.parseColor("#EFECE4"),
        navOverlay = Color.parseColor("#F2FFFFFF"),
        border = Color.parseColor("#E3DFD5"),
        borderStrong = Color.parseColor("#C7C1B4"),
        textPrimary = Color.parseColor("#18181B"),
        textSecondary = Color.parseColor("#4A4A52"),
        textMuted = Color.parseColor("#71717A"),
        accent = Color.parseColor("#0F766E"),
        accentSoft = Color.parseColor("#E6F4F1"),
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
        navOverlay = Color.parseColor("#E6161B1B"),
        border = Color.parseColor("#2A3333"),
        borderStrong = Color.parseColor("#3E4C4C"),
        textPrimary = Color.parseColor("#F4F4F5"),
        textSecondary = Color.parseColor("#B8C0C0"),
        textMuted = Color.parseColor("#7D8787"),
        accent = Color.parseColor("#5E9EA0"),
        accentSoft = Color.parseColor("#172526"),
        onAccent = Color.parseColor("#F4F4F5"),
        positive = Color.parseColor("#4A9E72"),
        negative = Color.parseColor("#C86464"),
        warning = Color.parseColor("#C49A45"),
        survivalSlice = Color.parseColor("#4D8B82"),
        investmentSlice = Color.parseColor("#5A7FB5"),
        lifestyleSlice = Color.parseColor("#B5894C")
    )

    val PitchBlackPalette = ThemePalette(
        isDark = true,
        canvas = Color.parseColor("#000000"),
        surface = Color.parseColor("#0C0C0E"),
        surfaceElevated = Color.parseColor("#16161A"),
        navOverlay = Color.parseColor("#D90A0A0C"),
        border = Color.parseColor("#1F1F24"),
        borderStrong = Color.parseColor("#2E2E36"),
        textPrimary = Color.parseColor("#D8D8DE"),
        textSecondary = Color.parseColor("#9A9AA3"),
        textMuted = Color.parseColor("#62626B"),
        accent = Color.parseColor("#6E7781"),
        accentSoft = Color.parseColor("#16181B"),
        onAccent = Color.parseColor("#ECECEF"),
        positive = Color.parseColor("#4E856A"),
        negative = Color.parseColor("#9E5A5E"),
        warning = Color.parseColor("#9E824B"),
        survivalSlice = Color.parseColor("#4B6B66"),
        investmentSlice = Color.parseColor("#4D6282"),
        lifestyleSlice = Color.parseColor("#8A734E")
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

    fun styleHeaderChip(chip: TextView, palette: ThemePalette, primary: Boolean = false) {
        chip.textSize = 13f
        chip.gravity = Gravity.CENTER
        chip.minHeight = 104
        chip.setPadding(20, 14, 20, 14)
        chip.setTypeface(null, Typeface.BOLD)
        if (primary) {
            chip.setTextColor(palette.onAccent)
            chip.background = surfaceDrawable(palette.accent, palette.accent, 14f, 0)
        } else {
            chip.setTextColor(palette.textPrimary)
            chip.background = surfaceDrawable(palette.surfaceElevated, palette.border, 14f, 1)
        }
    }

    fun noteSurfaceColor(context: Context, storedHex: String): Int {
        val p = palette(context)
        val parsed = runCatching { Color.parseColor(storedHex) }.getOrDefault(Color.WHITE)
        if (!p.isDark) return parsed
        val isPitchBlack = p.canvas == Color.BLACK
        return when (storedHex.uppercase()) {
            "#FFFFFF", "#FFF475", "#CBF0F8" -> if (isPitchBlack) Color.parseColor("#0C0C0E") else Color.parseColor("#1D2426")
            "#7C2D36" -> if (isPitchBlack) Color.parseColor("#1D0E11") else Color.parseColor("#38191E")
            "#6E3524" -> if (isPitchBlack) Color.parseColor("#1B100C") else Color.parseColor("#341E17")
            "#7A5214" -> if (isPitchBlack) Color.parseColor("#1E160A") else Color.parseColor("#382912")
            "#29543B" -> if (isPitchBlack) Color.parseColor("#0D1912") else Color.parseColor("#172E22")
            "#1E524E" -> if (isPitchBlack) Color.parseColor("#0B1918") else Color.parseColor("#142E2C")
            "#244866" -> if (isPitchBlack) Color.parseColor("#0C151E") else Color.parseColor("#162838")
            "#483366" -> if (isPitchBlack) Color.parseColor("#150F1E") else Color.parseColor("#251B36")
            "#632E52" -> if (isPitchBlack) Color.parseColor("#1C0E18") else Color.parseColor("#33192B")
            else -> if (isPitchBlack) Color.parseColor("#0C0C0E") else Color.parseColor("#1D2426")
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