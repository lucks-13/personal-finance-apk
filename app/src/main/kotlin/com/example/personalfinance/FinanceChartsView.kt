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

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2f }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()

    fun setData(data: List<BarDatum>, textColor: Int, gridColor: Int) {
        bars = data
        this.textColor = textColor
        this.gridColor = gridColor
        labelPaint.color = textColor
        linePaint.color = gridColor
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (bars.isEmpty()) return

        val maxVal = bars.maxOf { kotlin.math.abs(it.value) }.coerceAtLeast(1f)
        val bottomPad = 56f
        val topPad = 24f
        val chartHeight = (height - bottomPad - topPad).coerceAtLeast(1f)
        val baselineY = height - bottomPad

        canvas.drawLine(0f, baselineY, width.toFloat(), baselineY, linePaint)

        val slotWidth = width.toFloat() / bars.size
        val barWidth = (slotWidth * 0.52f).coerceAtLeast(16f)

        bars.forEachIndexed { i, bar ->
            val centerX = slotWidth * i + slotWidth / 2f
            val h = (kotlin.math.abs(bar.value) / maxVal) * chartHeight
            rect.set(centerX - barWidth / 2f, baselineY - h, centerX + barWidth / 2f, baselineY)
            barPaint.color = bar.color
            canvas.drawRoundRect(rect, 10f, 10f, barPaint)
            canvas.drawText(bar.label, centerX, height - 14f, labelPaint)
        }
    }
}

class TrendLineView(context: Context) : View(context) {

    private var points: List<Float> = emptyList()
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeCap = Paint.StrokeCap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 30f
        textAlign = Paint.Align.CENTER
    }
    private val strokePath = Path()
    private val fillPath = Path()

    fun setSeries(values: List<Float>, lineColor: Int, emptyTextColor: Int) {
        points = values
        linePaint.color = lineColor
        fillPaint.color = Color.argb(45, Color.red(lineColor), Color.green(lineColor), Color.blue(lineColor))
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
        val padY = 28f
        val plotW = (width - padX * 2f).coerceAtLeast(1f)
        val plotH = (height - padY * 2f).coerceAtLeast(1f)

        strokePath.reset()
        fillPath.reset()

        points.forEachIndexed { idx, v ->
            val x = padX + (plotW * idx) / (points.size - 1)
            val norm = (v - minV) / span
            val y = padY + plotH * (1f - norm)
            if (idx == 0) {
                strokePath.moveTo(x, y)
                fillPath.moveTo(x, height - padY)
                fillPath.lineTo(x, y)
            } else {
                strokePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }

        val lastX = padX + plotW
        fillPath.lineTo(lastX, height - padY)
        fillPath.close()

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(strokePath, linePaint)
    }
}