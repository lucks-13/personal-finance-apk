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

class PieChartView()