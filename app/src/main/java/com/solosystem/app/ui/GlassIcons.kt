package com.solosystem.app.ui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable

enum class GlassIconType {
    OVERVIEW,
    QUESTS,
    STATS,
    SETTINGS,
    XP_STAR,
    STREAK_FLAME,
    CHECK_CIRCLE,
    DIAMOND,
    UPDATE,
    WARNING,
    THEME_LAYERS,
    ARROW_LEFT,
    BOLT
}

/**
 * Resolution-independent geometric vector drawables rendered cleanly on any screen density
 * without relying on inconsistent system emojis or external icon libraries.
 */
class GlassIconDrawable(
    private val type: GlassIconType,
    private val tintColor: Int,
    private val sizePx: Int
) : Drawable() {

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tintColor
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tintColor
        style = Paint.Style.FILL
    }

    override fun getIntrinsicWidth(): Int = sizePx
    override fun getIntrinsicHeight(): Int = sizePx

    override fun draw(canvas: Canvas) {
        val b = bounds
        val size = minOf(b.width(), b.height()).toFloat()
        if (size <= 0f) return
        val ox = b.left + (b.width() - size) / 2f
        val oy = b.top + (b.height() - size) / 2f
        val u = size / 24f
        strokePaint.strokeWidth = 1.9f * u

        canvas.save()
        canvas.translate(ox, oy)

        when (type) {
            GlassIconType.OVERVIEW -> {
                val r = 2.4f * u
                canvas.drawRoundRect(RectF(3f * u, 3f * u, 10.5f * u, 10.5f * u), r, r, strokePaint)
                canvas.drawRoundRect(RectF(13.5f * u, 3f * u, 21f * u, 10.5f * u), r, r, strokePaint)
                canvas.drawRoundRect(RectF(3f * u, 13.5f * u, 10.5f * u, 21f * u), r, r, strokePaint)
                canvas.drawRoundRect(RectF(13.5f * u, 13.5f * u, 21f * u, 21f * u), r, r, strokePaint)
            }
            GlassIconType.QUESTS -> {
                canvas.drawCircle(12f * u, 12f * u, 8.5f * u, strokePaint)
                canvas.drawCircle(12f * u, 12f * u, 4.5f * u, strokePaint)
                canvas.drawCircle(12f * u, 12f * u, 1.6f * u, fillPaint)
            }
            GlassIconType.STATS -> {
                val p = Path().apply {
                    moveTo(4f * u, 19f * u)
                    lineTo(4f * u, 13f * u)
                    moveTo(10f * u, 19f * u)
                    lineTo(10f * u, 8f * u)
                    moveTo(16f * u, 19f * u)
                    lineTo(16f * u, 11f * u)
                    moveTo(21f * u, 19f * u)
                    lineTo(21f * u, 5f * u)
                }
                strokePaint.strokeWidth = 2.3f * u
                canvas.drawPath(p, strokePaint)
            }
            GlassIconType.SETTINGS -> {
                // Three minimal horizontal sliders
                canvas.drawLine(3.5f * u, 6.5f * u, 20.5f * u, 6.5f * u, strokePaint)
                canvas.drawLine(3.5f * u, 12f * u, 20.5f * u, 12f * u, strokePaint)
                canvas.drawLine(3.5f * u, 17.5f * u, 20.5f * u, 17.5f * u, strokePaint)
                canvas.drawCircle(9f * u, 6.5f * u, 2.2f * u, fillPaint)
                canvas.drawCircle(15.5f * u, 12f * u, 2.2f * u, fillPaint)
                canvas.drawCircle(10.5f * u, 17.5f * u, 2.2f * u, fillPaint)
            }
            GlassIconType.XP_STAR -> {
                val p = Path().apply {
                    moveTo(12f * u, 2.5f * u)
                    quadTo(12.8f * u, 11.2f * u, 21.5f * u, 12f * u)
                    quadTo(12.8f * u, 12.8f * u, 12f * u, 21.5f * u)
                    quadTo(11.2f * u, 12.8f * u, 2.5f * u, 12f * u)
                    quadTo(11.2f * u, 11.2f * u, 12f * u, 2.5f * u)
                    close()
                }
                canvas.drawPath(p, fillPaint)
            }
            GlassIconType.STREAK_FLAME -> {
                val p = Path().apply {
                    moveTo(12.5f * u, 2.8f * u)
                    cubicTo(16.5f * u, 6.8f * u, 18.8f * u, 10.2f * u, 18.2f * u, 14.5f * u)
                    cubicTo(17.7f * u, 18.5f * u, 15.1f * u, 21f * u, 12f * u, 21f * u)
                    cubicTo(8.5f * u, 21f * u, 6f * u, 18.2f * u, 6f * u, 14.5f * u)
                    cubicTo(6f * u, 11.6f * u, 7.6f * u, 9.2f * u, 9.2f * u, 7.6f * u)
                    cubicTo(9.0f * u, 9.8f * u, 10.1f * u, 10.8f * u, 10.8f * u, 11f * u)
                    cubicTo(10.3f * u, 8.2f * u, 11.3f * u, 5.2f * u, 12.5f * u, 2.8f * u)
                    close()
                }
                canvas.drawPath(p, strokePaint)
            }
            GlassIconType.CHECK_CIRCLE -> {
                canvas.drawCircle(12f * u, 12f * u, 8.8f * u, strokePaint)
                val p = Path().apply {
                    moveTo(8.2f * u, 12.2f * u)
                    lineTo(10.8f * u, 14.9f * u)
                    lineTo(16.2f * u, 9.3f * u)
                }
                canvas.drawPath(p, strokePaint)
            }
            GlassIconType.DIAMOND -> {
                val p = Path().apply {
                    moveTo(12f * u, 3f * u)
                    lineTo(20.5f * u, 12f * u)
                    lineTo(12f * u, 21f * u)
                    lineTo(3.5f * u, 12f * u)
                    close()
                }
                canvas.drawPath(p, strokePaint)
                canvas.drawCircle(12f * u, 12f * u, 2.2f * u, fillPaint)
            }
            GlassIconType.UPDATE -> {
                val arcRect = RectF(4.2f * u, 4.2f * u, 19.8f * u, 19.8f * u)
                canvas.drawArc(arcRect, -55f, 290f, false, strokePaint)
                val arrow = Path().apply {
                    moveTo(16.5f * u, 3.8f * u)
                    lineTo(19.6f * u, 7.6f * u)
                    lineTo(15.2f * u, 8.8f * u)
                }
                canvas.drawPath(arrow, strokePaint)
            }
            GlassIconType.WARNING -> {
                val p = Path().apply {
                    moveTo(12f * u, 3.5f * u)
                    lineTo(21f * u, 19.5f * u)
                    lineTo(3f * u, 19.5f * u)
                    close()
                }
                canvas.drawPath(p, strokePaint)
                canvas.drawLine(12f * u, 9.5f * u, 12f * u, 14.2f * u, strokePaint)
                canvas.drawCircle(12f * u, 17f * u, 1.1f * u, fillPaint)
            }
            GlassIconType.THEME_LAYERS -> {
                val top = Path().apply {
                    moveTo(12f * u, 3.5f * u)
                    lineTo(20.5f * u, 8.2f * u)
                    lineTo(12f * u, 12.9f * u)
                    lineTo(3.5f * u, 8.2f * u)
                    close()
                }
                canvas.drawPath(top, strokePaint)
                val mid = Path().apply {
                    moveTo(3.5f * u, 12.6f * u)
                    lineTo(12f * u, 17.2f * u)
                    lineTo(20.5f * u, 12.6f * u)
                }
                canvas.drawPath(mid, strokePaint)
                val bot = Path().apply {
                    moveTo(3.5f * u, 16.4f * u)
                    lineTo(12f * u, 21f * u)
                    lineTo(20.5f * u, 16.4f * u)
                }
                canvas.drawPath(bot, strokePaint)
            }
            GlassIconType.ARROW_LEFT -> {
                canvas.drawLine(19f * u, 12f * u, 5f * u, 12f * u, strokePaint)
                val head = Path().apply {
                    moveTo(10.5f * u, 6.5f * u)
                    lineTo(5f * u, 12f * u)
                    lineTo(10.5f * u, 17.5f * u)
                }
                canvas.drawPath(head, strokePaint)
            }
            GlassIconType.BOLT -> {
                val p = Path().apply {
                    moveTo(13.5f * u, 2.5f * u)
                    lineTo(5.5f * u, 13.5f * u)
                    lineTo(11.5f * u, 13.5f * u)
                    lineTo(10.5f * u, 21.5f * u)
                    lineTo(18.5f * u, 10.5f * u)
                    lineTo(12.5f * u, 10.5f * u)
                    close()
                }
                canvas.drawPath(p, strokePaint)
            }
        }

        canvas.restore()
    }

    override fun setAlpha(alpha: Int) {
        strokePaint.alpha = alpha
        fillPaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        strokePaint.colorFilter = colorFilter
        fillPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
