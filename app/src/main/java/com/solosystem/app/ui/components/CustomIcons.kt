package com.solosystem.app.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

enum class IconKind {
    OVERVIEW,
    QUESTS,
    STATS,
    SETTINGS,
    XP,
    STREAK,
    CHECK,
    DIAMOND,
    PUSHUP,
    SITUP,
    SQUAT,
    RUN,
    WARNING,
    UPDATE,
    PALETTE,
    SPARKLE,
    INFO
}

/**
 * Lightweight geometric vector icon rendered with crisp anti-aliased strokes.
 */
class VectorIconView(
    context: Context,
    private val kind: IconKind,
    color: Int,
    private val strokeWidthDp: Float = 1.9f
) : View(context) {

    private var iconColor: Int = color
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        this.color = color
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }
    private val path = Path()
    private val rect = RectF()

    fun setTint(color: Int) {
        iconColor = color
        strokePaint.color = color
        fillPaint.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val size = minOf(w, h)
        val density = resources.displayMetrics.density
        strokePaint.strokeWidth = strokeWidthDp * density
        strokePaint.color = iconColor
        fillPaint.color = iconColor

        val pad = size * 0.16f
        val left = (w - size) / 2f + pad
        val top = (h - size) / 2f + pad
        val right = w - (w - size) / 2f - pad
        val bottom = h - (h - size) / 2f - pad
        val cx = w / 2f
        val cy = h / 2f
        val s = right - left

        path.reset()

        when (kind) {
            IconKind.OVERVIEW -> {
                val gap = s * 0.14f
                val cell = (s - gap) / 2f
                val cr = s * 0.10f
                rect.set(left, top, left + cell, top + cell)
                canvas.drawRoundRect(rect, cr, cr, strokePaint)
                rect.set(left + cell + gap, top, right, top + cell)
                canvas.drawRoundRect(rect, cr, cr, strokePaint)
                rect.set(left, top + cell + gap, left + cell, bottom)
                canvas.drawRoundRect(rect, cr, cr, strokePaint)
                rect.set(left + cell + gap, top + cell + gap, right, bottom)
                canvas.drawRoundRect(rect, cr, cr, strokePaint)
            }
            IconKind.QUESTS -> {
                // Rounded checklist card
                val cr = s * 0.18f
                rect.set(left, top + s * 0.04f, right, bottom - s * 0.04f)
                canvas.drawRoundRect(rect, cr, cr, strokePaint)
                // Check mark line 1
                path.moveTo(left + s * 0.22f, top + s * 0.36f)
                path.lineTo(left + s * 0.32f, top + s * 0.45f)
                path.lineTo(left + s * 0.47f, top + s * 0.29f)
                canvas.drawPath(path, strokePaint)
                canvas.drawLine(left + s * 0.56f, top + s * 0.37f, right - s * 0.18f, top + s * 0.37f, strokePaint)
                canvas.drawLine(left + s * 0.24f, top + s * 0.66f, right - s * 0.18f, top + s * 0.66f, strokePaint)
            }
            IconKind.STATS -> {
                // Clean ascending bars
                val barW = s * 0.18f
                val gap = (s - barW * 3f) / 2f
                val cr = barW * 0.35f
                rect.set(left, bottom - s * 0.45f, left + barW, bottom)
                canvas.drawRoundRect(rect, cr, cr, strokePaint)
                rect.set(left + barW + gap, bottom - s * 0.90f, left + barW * 2f + gap, bottom)
                canvas.drawRoundRect(rect, cr, cr, strokePaint)
                rect.set(right - barW, bottom - s * 0.65f, right, bottom)
                canvas.drawRoundRect(rect, cr, cr, strokePaint)
            }
            IconKind.SETTINGS -> {
                // Sleek sliders icon
                val y1 = top + s * 0.22f
                val y2 = cy
                val y3 = bottom - s * 0.22f
                canvas.drawLine(left, y1, right, y1, strokePaint)
                canvas.drawLine(left, y2, right, y2, strokePaint)
                canvas.drawLine(left, y3, right, y3, strokePaint)
                val r = s * 0.12f
                canvas.drawCircle(left + s * 0.30f, y1, r, fillPaint)
                canvas.drawCircle(left + s * 0.72f, y2, r, fillPaint)
                canvas.drawCircle(left + s * 0.42f, y3, r, fillPaint)
            }
            IconKind.XP, IconKind.SPARKLE -> {
                // 4-point star sparkle
                path.moveTo(cx, top)
                path.quadTo(cx, cy, right, cy)
                path.quadTo(cx, cy, cx, bottom)
                path.quadTo(cx, cy, left, cy)
                path.quadTo(cx, cy, cx, top)
                path.close()
                canvas.drawPath(path, strokePaint)
            }
            IconKind.STREAK -> {
                // Minimal flame outline
                path.moveTo(cx, top)
                path.cubicTo(right - s * 0.05f, top + s * 0.30f, right + s * 0.02f, bottom - s * 0.22f, cx, bottom)
                path.cubicTo(left - s * 0.02f, bottom - s * 0.22f, left + s * 0.05f, top + s * 0.35f, left + s * 0.34f, top + s * 0.28f)
                path.quadTo(left + s * 0.42f, top + s * 0.44f, cx, top)
                path.close()
                canvas.drawPath(path, strokePaint)
            }
            IconKind.CHECK -> {
                canvas.drawCircle(cx, cy, s * 0.46f, strokePaint)
                path.moveTo(cx - s * 0.20f, cy + s * 0.02f)
                path.lineTo(cx - s * 0.04f, cy + s * 0.18f)
                path.lineTo(cx + s * 0.22f, cy - s * 0.14f)
                canvas.drawPath(path, strokePaint)
            }
            IconKind.DIAMOND -> {
                path.moveTo(cx, top + s * 0.04f)
                path.lineTo(right - s * 0.06f, cy)
                path.lineTo(cx, bottom - s * 0.04f)
                path.lineTo(left + s * 0.06f, cy)
                path.close()
                canvas.drawPath(path, strokePaint)
            }
            IconKind.PUSHUP -> {
                // Power chevron up
                path.moveTo(left + s * 0.14f, cy + s * 0.08f)
                path.lineTo(cx, top + s * 0.16f)
                path.lineTo(right - s * 0.14f, cy + s * 0.08f)
                canvas.drawPath(path, strokePaint)
                path.reset()
                path.moveTo(left + s * 0.14f, bottom - s * 0.16f)
                path.lineTo(cx, cy + s * 0.04f)
                path.lineTo(right - s * 0.14f, bottom - s * 0.16f)
                canvas.drawPath(path, strokePaint)
            }
            IconKind.SITUP -> {
                // Pulse wave
                path.moveTo(left, cy + s * 0.08f)
                path.lineTo(left + s * 0.22f, cy + s * 0.08f)
                path.lineTo(left + s * 0.38f, top + s * 0.18f)
                path.lineTo(left + s * 0.62f, bottom - s * 0.16f)
                path.lineTo(left + s * 0.78f, cy + s * 0.08f)
                path.lineTo(right, cy + s * 0.08f)
                canvas.drawPath(path, strokePaint)
            }
            IconKind.SQUAT -> {
                // Energy bolt
                path.moveTo(cx + s * 0.08f, top + s * 0.04f)
                path.lineTo(left + s * 0.16f, cy + s * 0.06f)
                path.lineTo(cx, cy + s * 0.06f)
                path.lineTo(cx - s * 0.08f, bottom - s * 0.04f)
                path.lineTo(right - s * 0.16f, cy - s * 0.06f)
                path.lineTo(cx, cy - s * 0.06f)
                path.close()
                canvas.drawPath(path, strokePaint)
            }
            IconKind.RUN -> {
                // Speed lines
                canvas.drawLine(left + s * 0.10f, top + s * 0.26f, right - s * 0.06f, top + s * 0.26f, strokePaint)
                canvas.drawLine(left + s * 0.24f, cy, right, cy, strokePaint)
                canvas.drawLine(left, bottom - s * 0.26f, right - s * 0.18f, bottom - s * 0.26f, strokePaint)
            }
            IconKind.WARNING -> {
                path.moveTo(cx, top + s * 0.08f)
                path.lineTo(right - s * 0.04f, bottom - s * 0.08f)
                path.lineTo(left + s * 0.04f, bottom - s * 0.08f)
                path.close()
                canvas.drawPath(path, strokePaint)
                canvas.drawLine(cx, top + s * 0.36f, cx, bottom - s * 0.34f, strokePaint)
                canvas.drawCircle(cx, bottom - s * 0.20f, s * 0.045f, fillPaint)
            }
            IconKind.UPDATE -> {
                // Circular refresh arc + arrowhead
                rect.set(left + s * 0.06f, top + s * 0.06f, right - s * 0.06f, bottom - s * 0.06f)
                canvas.drawArc(rect, -60f, 290f, false, strokePaint)
                path.moveTo(cx + s * 0.08f, top + s * 0.02f)
                path.lineTo(cx + s * 0.28f, top + s * 0.12f)
                path.lineTo(cx + s * 0.10f, top + s * 0.26f)
                canvas.drawPath(path, strokePaint)
            }
            IconKind.PALETTE -> {
                canvas.drawCircle(cx, cy, s * 0.44f, strokePaint)
                canvas.drawCircle(cx - s * 0.16f, cy - s * 0.12f, s * 0.075f, fillPaint)
                canvas.drawCircle(cx + s * 0.14f, cy - s * 0.14f, s * 0.075f, fillPaint)
                canvas.drawCircle(cx - s * 0.12f, cy + s * 0.15f, s * 0.075f, fillPaint)
            }
            IconKind.INFO -> {
                canvas.drawCircle(cx, cy, s * 0.44f, strokePaint)
                canvas.drawCircle(cx, cy - s * 0.18f, s * 0.05f, fillPaint)
                canvas.drawLine(cx, cy - s * 0.02f, cx, cy + s * 0.22f, strokePaint)
            }
        }
    }
}
