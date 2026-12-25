package com.anamar.core.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

/**
 * Crisp custom vector icons rendered on Canvas so every panel icon
 * looks sharp and identical on every Android version & ROM (no missing font glyphs).
 */
class PanelIconView(
    context: Context,
    private val iconKey: String,
    var iconColor: Int = Color.WHITE
) : View(context) {

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val s = minOf(w, h) * 0.36f
        val sw = (minOf(w, h) * 0.08f).coerceAtLeast(2f)

        stroke.color = iconColor
        stroke.strokeWidth = sw
        fill.color = iconColor

        when (iconKey) {
            "hz", "fps" -> {
                canvas.drawRoundRect(RectF(cx - s, cy - s * 0.72f, cx + s, cy + s * 0.72f), sw, sw, stroke)
                val p = Path().apply {
                    moveTo(cx - s * 0.65f, cy)
                    lineTo(cx - s * 0.25f, cy)
                    lineTo(cx - s * 0.05f, cy - s * 0.38f)
                    lineTo(cx + s * 0.18f, cy + s * 0.35f)
                    lineTo(cx + s * 0.38f, cy)
                    lineTo(cx + s * 0.65f, cy)
                }
                canvas.drawPath(p, stroke)
            }
            "aim" -> {
                canvas.drawCircle(cx, cy, s * 0.72f, stroke)
                canvas.drawLine(cx - s, cy, cx - s * 0.35f, cy, stroke)
                canvas.drawLine(cx + s * 0.35f, cy, cx + s, cy, stroke)
                canvas.drawLine(cx, cy - s, cx, cy - s * 0.35f, stroke)
                canvas.drawLine(cx, cy + s * 0.35f, cx, cy + s, stroke)
                canvas.drawCircle(cx, cy, sw * 0.8f, fill)
            }
            "sens" -> {
                canvas.drawArc(RectF(cx - s * 0.9f, cy - s * 0.8f, cx + s * 0.9f, cy + s * 0.2f), 200f, 140f, false, stroke)
                canvas.drawLine(cx - s * 0.85f, cy - s * 0.3f, cx - s * 0.55f, cy - s * 0.55f, stroke)
                canvas.drawLine(cx + s * 0.85f, cy - s * 0.3f, cx + s * 0.55f, cy - s * 0.55f, stroke)
                canvas.drawLine(cx, cy - s * 0.1f, cx, cy + s * 0.85f, stroke)
                canvas.drawCircle(cx, cy + s * 0.1f, sw, stroke)
            }
            "touchmap" -> {
                val r = s * 0.2f
                val d = s * 0.62f
                canvas.drawCircle(cx, cy - d, r, stroke)
                canvas.drawCircle(cx, cy + d, r, stroke)
                canvas.drawCircle(cx - d, cy, r, stroke)
                canvas.drawCircle(cx + d, cy, r, stroke)
                canvas.drawCircle(cx, cy, r * 0.8f, fill)
            }
            "step" -> {
                canvas.drawArc(RectF(cx - s * 0.8f, cy - s * 0.85f, cx + s * 0.8f, cy + s * 0.7f), 180f, 180f, false, stroke)
                canvas.drawRoundRect(RectF(cx - s * 0.9f, cy - s * 0.1f, cx - s * 0.48f, cy + s * 0.75f), sw, sw, stroke)
                canvas.drawRoundRect(RectF(cx + s * 0.48f, cy - s * 0.1f, cx + s * 0.9f, cy + s * 0.75f), sw, sw, stroke)
                canvas.drawLine(cx, cy + s * 0.15f, cx, cy + s * 0.65f, stroke)
            }
            "dnd" -> {
                canvas.drawArc(RectF(cx - s * 0.65f, cy - s * 0.7f, cx + s * 0.65f, cy + s * 0.5f), 180f, 180f, false, stroke)
                canvas.drawLine(cx - s * 0.65f, cy - s * 0.1f, cx - s * 0.82f, cy + s * 0.45f, stroke)
                canvas.drawLine(cx + s * 0.65f, cy - s * 0.1f, cx + s * 0.82f, cy + s * 0.45f, stroke)
                canvas.drawLine(cx - s * 0.88f, cy + s * 0.45f, cx + s * 0.88f, cy + s * 0.45f, stroke)
                canvas.drawArc(RectF(cx - s * 0.25f, cy + s * 0.35f, cx + s * 0.25f, cy + s * 0.8f), 0f, 180f, false, stroke)
            }
            "net" -> {
                canvas.drawArc(RectF(cx - s, cy - s * 0.4f, cx + s, cy + s * 1.4f), 220f, 100f, false, stroke)
                canvas.drawArc(RectF(cx - s * 0.65f, cy - s * 0.05f, cx + s * 0.65f, cy + s * 1.15f), 220f, 100f, false, stroke)
                canvas.drawCircle(cx, cy + s * 0.52f, sw * 1.1f, fill)
            }
            "rec" -> {
                canvas.drawCircle(cx, cy, s * 0.85f, stroke)
                canvas.drawCircle(cx, cy, s * 0.42f, fill)
            }
            "snap" -> {
                canvas.drawRoundRect(RectF(cx - s, cy - s * 0.62f, cx + s, cy + s * 0.72f), sw * 1.2f, sw * 1.2f, stroke)
                canvas.drawCircle(cx, cy + s * 0.05f, s * 0.38f, stroke)
                canvas.drawLine(cx - s * 0.35f, cy - s * 0.62f, cx - s * 0.2f, cy - s * 0.9f, stroke)
                canvas.drawLine(cx - s * 0.2f, cy - s * 0.9f, cx + s * 0.2f, cy - s * 0.9f, stroke)
                canvas.drawLine(cx + s * 0.2f, cy - s * 0.9f, cx + s * 0.35f, cy - s * 0.62f, stroke)
            }
            "boost" -> {
                canvas.drawLine(cx, cy - s, cx, cy + s * 0.1f, stroke)
                canvas.drawRoundRect(RectF(cx - s * 0.65f, cy + s * 0.1f, cx + s * 0.65f, cy + s * 0.9f), sw, sw, stroke)
                canvas.drawLine(cx - s * 0.25f, cy + s * 0.5f, cx - s * 0.25f, cy + s * 0.9f, stroke)
                canvas.drawLine(cx + s * 0.25f, cy + s * 0.5f, cx + s * 0.25f, cy + s * 0.9f, stroke)
            }
            "lock" -> {
                canvas.drawRoundRect(RectF(cx - s * 0.7f, cy - s * 0.05f, cx + s * 0.7f, cy + s * 0.9f), sw * 1.2f, sw * 1.2f, stroke)
                canvas.drawArc(RectF(cx - s * 0.45f, cy - s * 0.85f, cx + s * 0.45f, cy + s * 0.2f), 180f, 180f, false, stroke)
                canvas.drawCircle(cx, cy + s * 0.42f, sw * 0.9f, fill)
            }
            "auto" -> {
                canvas.drawCircle(cx, cy, s * 0.72f, stroke)
                val p = Path().apply {
                    moveTo(cx, cy - s * 0.35f)
                    lineTo(cx - s * 0.28f, cy + s * 0.38f)
                    moveTo(cx, cy - s * 0.35f)
                    lineTo(cx + s * 0.28f, cy + s * 0.38f)
                    moveTo(cx - s * 0.18f, cy + s * 0.14f)
                    lineTo(cx + s * 0.18f, cy + s * 0.14f)
                }
                canvas.drawPath(p, stroke)
            }
            "rotate" -> {
                canvas.drawRoundRect(RectF(cx - s * 0.55f, cy - s * 0.8f, cx + s * 0.55f, cy + s * 0.8f), sw, sw, stroke)
                canvas.drawArc(RectF(cx - s * 0.95f, cy - s * 0.95f, cx + s * 0.95f, cy + s * 0.95f), -35f, 110f, false, stroke)
            }
            "awake" -> {
                val eye = Path().apply {
                    moveTo(cx - s, cy)
                    quadTo(cx, cy - s * 0.85f, cx + s, cy)
                    quadTo(cx, cy + s * 0.85f, cx - s, cy)
                }
                canvas.drawPath(eye, stroke)
                canvas.drawCircle(cx, cy, s * 0.28f, fill)
            }
            "coords" -> {
                canvas.drawLine(cx - s * 0.8f, cy - s * 0.8f, cx - s * 0.8f, cy + s * 0.8f, stroke)
                canvas.drawLine(cx - s * 0.8f, cy + s * 0.8f, cx + s * 0.8f, cy + s * 0.8f, stroke)
                canvas.drawCircle(cx + s * 0.25f, cy - s * 0.2f, s * 0.28f, stroke)
                canvas.drawCircle(cx - s * 0.2f, cy + s * 0.25f, sw, fill)
            }
            "touch" -> {
                canvas.drawCircle(cx, cy - s * 0.35f, s * 0.42f, stroke)
                canvas.drawLine(cx, cy - s * 0.35f, cx, cy + s * 0.85f, stroke)
                canvas.drawRoundRect(RectF(cx - s * 0.45f, cy + s * 0.25f, cx + s * 0.65f, cy + s * 0.9f), sw, sw, stroke)
            }
            "anamar", "settings" -> {
                canvas.drawRoundRect(RectF(cx - s * 0.7f, cy - s * 0.7f, cx + s * 0.7f, cy + s * 0.7f), sw * 1.2f, sw * 1.2f, stroke)
                canvas.drawLine(cx - s * 0.3f, cy, cx + s * 0.35f, cy, stroke)
                canvas.drawLine(cx + s * 0.1f, cy - s * 0.3f, cx + s * 0.38f, cy, stroke)
                canvas.drawLine(cx + s * 0.1f, cy + s * 0.3f, cx + s * 0.38f, cy, stroke)
            }
            "stop" -> {
                canvas.drawArc(RectF(cx - s * 0.78f, cy - s * 0.68f, cx + s * 0.78f, cy + s * 0.88f), -50f, 280f, false, stroke)
                canvas.drawLine(cx, cy - s * 0.92f, cx, cy - s * 0.05f, stroke)
            }
            "close" -> {
                canvas.drawLine(cx - s * 0.65f, cy - s * 0.65f, cx + s * 0.65f, cy + s * 0.65f, stroke)
                canvas.drawLine(cx + s * 0.65f, cy - s * 0.65f, cx - s * 0.65f, cy + s * 0.65f, stroke)
            }
        }
    }
}
