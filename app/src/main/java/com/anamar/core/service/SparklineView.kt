package com.anamar.core.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.view.View

/**
 * Lightweight Canvas sparkline graph for real-time FPS / frame-time stability inside the HW Monitor HUD.
 */
class SparklineView(context: Context) : View(context) {
    private var samples: List<Int> = emptyList()
    private var accentColor: Int = Color.parseColor("#00E5FF")

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(40, 255, 255, 255)
        strokeWidth = 1f
    }
    private val linePath = Path()
    private val fillPath = Path()

    fun setSamples(newSamples: List<Int>, accent: Int = accentColor) {
        samples = newSamples
        accentColor = accent
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 4f || h <= 4f) return

        // Midline reference
        canvas.drawLine(0f, h * 0.5f, w, h * 0.5f, gridPaint)

        if (samples.size < 2) return

        val maxVal = (samples.maxOrNull() ?: 60).coerceAtLeast(60).toFloat()
        val stepX = w / (samples.size - 1).toFloat()

        linePath.reset()
        fillPath.reset()

        samples.forEachIndexed { idx, v ->
            val x = idx * stepX
            val norm = (v.toFloat() / maxVal).coerceIn(0f, 1f)
            val y = h - 2f - norm * (h - 4f)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }

        fillPath.lineTo((samples.size - 1) * stepX, h)
        fillPath.close()

        linePaint.color = accentColor
        fillPaint.shader = LinearGradient(
            0f, 0f, 0f, h,
            Color.argb(85, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, linePaint)
    }
}
