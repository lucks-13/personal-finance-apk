package com.example.personalfinance

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

data class BarDatum(
    val label: String,
    val value: Float,
    val color: Int
)

class BarChartView(context: Context) : View(context) {
    
    private var bars: List<BarDatum> = emptyList()
    private var textColor: Int = Color.GRAY
    private var gridColor: Int = Color.DKGRAY

    private val barPaint = Paint(Paint.ANTI_ALIS_FLAG).apply { style = Paint.Style.FILL }
    private 
}