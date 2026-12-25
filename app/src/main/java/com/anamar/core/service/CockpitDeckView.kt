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
 * Draws the futuristic angled Cockpit panel silhouette with glowing gradient border,
 * dot-matrix center glow, and live left CPU / right RAM segmented bar meters.
 */
class CockpitDeckView(
    context: Context,
    private val color1: Int,
    private val color2: Int,
    private val bgOpacity: Float = 0.94f,
    private val neonGlow: Boolean = true
) : View(context) {

    var cpuPercent: Int = 30
    var ramPercent: Int = 50

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val meterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val dp = resources.displayMetrics.density
        val pad = 4f * dp
        val slant = 42f * dp

        // Trapezoidal angled deck silhouette
        val path = Path().apply {
            moveTo(pad + slant, pad + 10f * dp)
            lineTo(w * 0.34f, pad + 4f * dp)
            lineTo(w * 0.38f, pad + 16f * dp)
            lineTo(w * 0.62f, pad + 16f * dp)
            lineTo(w * 0.66f, pad + 4f * dp)
            lineTo(w - pad - slant, pad + 10f * dp)
            lineTo(w - pad, h - pad)
            lineTo(pad, h - pad)
            close()
        }

        val alpha = (bgOpacity.coerceIn(0.55f, 1f) * 255).toInt()
        bgPaint.color = (alpha shl 24) or 0x000A0F18
        canvas.drawPath(path, bgPaint)

        // Dot-matrix subtle pattern inside center bay
        dotPaint.color = (0x26 shl 24) or (color1 and 0x00FFFFFF)
        val startX = w * 0.39f
        val endX = w * 0.61f
        val startY = h * 0.34f
        val endY = h * 0.88f
        val step = 7f * dp
        var y = startY
        while (y < endY) {
            var x = startX
            while (x < endX) {
                canvas.drawCircle(x, y, 1.3f * dp, dotPaint)
                x += step
            }
            y += step
        }

        // Top mode accent bar gradient
        val topBar = Path().apply {
            moveTo(w * 0.355f, pad + 5f * dp)
            lineTo(w * 0.645f, pad + 5f * dp)
            lineTo(w * 0.62f, pad + 20f * dp)
            lineTo(w * 0.38f, pad + 20f * dp)
            close()
        }
        val grad = LinearGradient(w * 0.35f, 0f, w * 0.65f, 0f, color1, color2, Shader.TileMode.CLAMP)
        meterPaint.shader = grad
        canvas.drawPath(topBar, meterPaint)
        meterPaint.shader = null

        // Left CPU segmented diagonal bars
        val segments = 6
        val cpuActive = ((cpuPercent.coerceIn(0, 100) / 100f) * segments).toInt().coerceAtLeast(1)
        for (i in 0 until segments) {
            val frac = i / segments.toFloat()
            val barY = h - pad - 12f * dp - i * (13f * dp)
            val barLeft = pad + 8f * dp + frac * (slant * 0.72f)
            val seg = Path().apply {
                moveTo(barLeft, barY)
                lineTo(barLeft + 16f * dp, barY - 2f * dp)
                lineTo(barLeft + 18f * dp, barY - 9f * dp)
                lineTo(barLeft + 2f * dp, barY - 7f * dp)
                close()
            }
            meterPaint.color = if (i < cpuActive) color1 else 0xFF1F2A3B.toInt()
            canvas.drawPath(seg, meterPaint)
        }

        // Right RAM segmented diagonal bars
        val ramActive = ((ramPercent.coerceIn(0, 100) / 100f) * segments).toInt().coerceAtLeast(1)
        for (i in 0 until segments) {
            val frac = i / segments.toFloat()
            val barY = h - pad - 12f * dp - i * (13f * dp)
            val barRight = w - pad - 8f * dp - frac * (slant * 0.72f)
            val seg = Path().apply {
                moveTo(barRight, barY)
                lineTo(barRight - 16f * dp, barY - 2f * dp)
                lineTo(barRight - 18f * dp, barY - 9f * dp)
                lineTo(barRight - 2f * dp, barY - 7f * dp)
                close()
            }
            meterPaint.color = if (i < ramActive) color2 else 0xFF1F2A3B.toInt()
            canvas.drawPath(seg, meterPaint)
        }

        // Soft neon outer glow
        val borderShader = LinearGradient(0f, 0f, w, 0f, color1, color2, Shader.TileMode.CLAMP)
        if (neonGlow) {
            glowPaint.shader = borderShader
            glowPaint.strokeWidth = 6f * dp
            glowPaint.alpha = 80
            canvas.drawPath(path, glowPaint)
            glowPaint.shader = null
        }

        // Crisp neon border
        borderPaint.shader = borderShader
        borderPaint.strokeWidth = 1.6f * dp
        borderPaint.alpha = 255
        canvas.drawPath(path, borderPaint)
        borderPaint.shader = null
    }
}
