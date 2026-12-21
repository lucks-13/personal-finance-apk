package com.example.personalfinance

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import java.util.Locale
import kotlin.math.abs

data class BarDatum(
    val label: String,
    val value: Float,
    val color: Int
)

class BarChartView(context: Context) : View(context) {

    private var bars: List<BarDatum> = emptyList()
    private var textColor: Int = Color.GRAY
    private var gridColor: Int = Color.DKGRAY

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2f }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 26f
        textAlign = Paint.Align.CENTER
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 24f
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()

    fun setData(data: List<BarDatum>, textColor: Int, gridColor: Int) {
        bars = data
        this.textColor = textColor
        this.gridColor = gridColor
        labelPaint.color = textColor
        valuePaint.color = textColor
        linePaint.color = gridColor
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (bars.isEmpty()) return

        val maxVal = bars.maxOf { abs(it.value) }.coerceAtLeast(1f)
        val topPad = 48f
        val bottomPad = 56f
        val chartHeight = (height - bottomPad - topPad).coerceAtLeast(1f)
        val baselineY = height - bottomPad

        canvas.drawLine(12f, baselineY, (width - 12f).coerceAtLeast(12f), baselineY, linePaint)

        val slotWidth = width.toFloat() / bars.size
        val barWidth = (slotWidth * 0.48f).coerceIn(20f, 110f)

        bars.forEachIndexed { i, bar ->
            val centerX = slotWidth * i + slotWidth / 2f
            val h = (abs(bar.value) / maxVal) * chartHeight
            rect.set(centerX - barWidth / 2f, baselineY - h, centerX + barWidth / 2f, baselineY)
            barPaint.color = bar.color
            canvas.drawRoundRect(rect, 12f, 12f, barPaint)

            val valueText = if (abs(bar.value) >= 1000f) {
                String.format(Locale.getDefault(), "%.1fk", bar.value / 1000f)
            } else {
                String.format(Locale.getDefault(), "%.0f", bar.value)
            }
            canvas.drawText(valueText, centerX, (baselineY - h - 10f).coerceAtLeast(28f), valuePaint)
            canvas.drawText(bar.label, centerX, height - 14f, labelPaint)
        }
    }
}

class TrendLineView(context: Context) : View(context) {

    private var points: List<Float> = emptyList()
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 24f
    }
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }
    private val strokePath = Path()
    private val fillPath = Path()

    fun setSeries(values: List<Float>, lineColor: Int, emptyTextColor: Int) {
        points = values
        linePaint.color = lineColor
        dotPaint.color = lineColor
        fillPaint.color = Color.argb(42, Color.red(lineColor), Color.green(lineColor), Color.blue(lineColor))
        labelPaint.color = emptyTextColor
        emptyPaint.color = emptyTextColor
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (points.size < 2) {
            canvas.drawText("Add more entries for trend", width / 2f, height / 2f, emptyPaint)
            return
        }

        val minV = points.minOrNull() ?: 0f
        val maxV = points.maxOrNull() ?: 1f
        val span = (maxV - minV).coerceAtLeast(1f)
        val padX = 24f
        val topPad = 42f
        val bottomPad = 36f
        val plotW = (width - padX * 2f).coerceAtLeast(1f)
        val plotH = (height - topPad - bottomPad).coerceAtLeast(1f)

        strokePath.reset()
        fillPath.reset()

        val coords = points.mapIndexed { idx, v ->
            val x = padX + (plotW * idx) / (points.size - 1)
            val norm = (v - minV) / span
            val y = topPad + plotH * (1f - norm)
            x to y
        }

        coords.forEachIndexed { idx, (x, y) ->
            if (idx == 0) {
                strokePath.moveTo(x, y)
                fillPath.moveTo(x, height - bottomPad)
                fillPath.lineTo(x, y)
            } else {
                strokePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }

        val lastX = coords.last().first
        fillPath.lineTo(lastX, height - bottomPad)
        fillPath.close()

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(strokePath, linePaint)

        for ((x, y) in coords) {
            canvas.drawCircle(x, y, 7f, dotPaint)
        }

        canvas.drawText(
            String.format(Locale.getDefault(), "Max ₹%.0f", maxV),
            padX,
            24f,
            labelPaint
        )
        canvas.drawText(
            String.format(Locale.getDefault(), "Min ₹%.0f", minV),
            padX,
            height - 8f,
            labelPaint
        )
    }
}