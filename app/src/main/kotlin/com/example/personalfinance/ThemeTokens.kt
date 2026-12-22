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
        accent = Color.parseColor("#6B8F47"),
        accentSoft = Color.parseColor("#EAE3CE"),
        onAccent = Color.parseColor("#F4F1E8"),
        positive = Color.parseColor("#5B7E3B"),
        negative = Color.parseColor("#9E4B3C"),
        warning = Color.parseColor("#B5894C"),
        survivalSlice = Color.parseColor("#5B7E3B"),
        investmentSlice = Color.parseColor("#4D6B53"),
        lifestyleSlice = Color.parseColor("#8C967A")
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
        textSecondary = Color.parseColor("#A8A6A3"),
        textMuted = Color.parseColor("#7C7C7A"),
        accent = Color.parseColor("#9E9C98"),
        accentSoft = Color.parseColor("#18181B"),
        onAccent = Color.parseColor("#0C0C0E"),
        positive = Color.parseColor("#8E9690"),
        negative = Color.parseColor("#B86B60"),
        warning = Color.parseColor("#8A8884"),
        survivalSlice = Color.parseColor("#B86B60"),
        investmentSlice = Color.parseColor("#7C7C7A"),
        lifestyleSlice = Color.parseColor("#59606B")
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
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.TRANSPARENT
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = !palette.isDark
        controller.isAppearanceLightNavigationBars = !palette.isDark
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

    fun noteSlotPalette(mode: AppThemeMode): List<Int> = when (mode) {
        AppThemeMode.LATTE -> listOf(
            Color.parseColor("#F4F1E8"),
            Color.parseColor("#C9D6A3"),
            Color.parseColor("#E6E2D3"),
            Color.parseColor("#E3CFA1"),
            Color.parseColor("#DFC1A6"),
            Color.parseColor("#BAC8CE") 
        )
        AppThemeMode.LIGHT -> listOf(
            Color.parseColor("#FFF4EC"),
            Color.parseColor("#D2DFC2"),
            Color.parseColor("#FFE4D1"),
            Color.parseColor("#F7D49E"),
            Color.parseColor("#FFC9A8"),
            Color.parseColor("#D4DFEA") 
        )
        AppThemeMode.DARK -> listOf(
            Color.parseColor("#1F1F1F"),
            Color.parseColor("#1B291E"),
            Color.parseColor("#292929"),
            Color.parseColor("#2E2514"),
            Color.parseColor("#2D1D16"),
            Color.parseColor("#18242E") 
        )
        AppThemeMode.BLACK -> listOf(
            Color.parseColor("#0C0C0E"),
            Color.parseColor("#101713"),
            Color.parseColor("#16161A"),
            Color.parseColor("#1B1914"),
            Color.parseColor("#1C120F"),
            Color.parseColor("#10151A") 
        )
    }

    fun noteSurfaceColor(context: Context, storedHex: String): Int {
        val slot = NoteStorage.normalizeColorSlot(storedHex)
        val idx = NoteStorage.NOTE_COLOR_SLOTS.indexOfFirst { it.first == slot }.coerceAtLeast(0)
        return noteSlotPalette(loadMode(context))[idx]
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