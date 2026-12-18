package com.example.personalfinance

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

data class ChartSlice(
    val label: String,
    val value: Float,
    val colorHex: String
)

class PieChartView(context: Context) : View(context) {

    private var slices: List<ChartSlice> = emptyList()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#5F6368")
        textSize = 32f
        textAlign = Paint.Align.CENTER
    }
    private val oval = RectF
}