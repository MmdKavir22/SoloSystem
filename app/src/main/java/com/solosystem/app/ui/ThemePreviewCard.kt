package com.solosystem.app.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.solosystem.app.theme.AppThemeId
import com.solosystem.app.theme.AppThemeTokens
import com.solosystem.app.theme.ThemeCatalog

/**
 * Renders a live miniature UI preview of an actual theme using its real AppThemeTokens
 * (mini atmospheric backdrop, orbs, stars, frosted hero card, progress bar, metric tiles, and floating dock).
 */
class ThemeMiniPreviewView(
    context: Context,
    private val previewTokens: AppThemeTokens
) : View(context) {

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val rect = RectF()
    private val clipPath = Path()

    private val miniStars = listOf(
        Triple(0.14f, 0.14f, 1.0f),
        Triple(0.28f, 0.09f, 0.8f),
        Triple(0.46f, 0.16f, 1.2f),
        Triple(0.72f, 0.11f, 0.9f),
        Triple(0.86f, 0.22f, 1.1f),
        Triple(0.20f, 0.34f, 0.7f),
        Triple(0.82f, 0.42f, 0.8f),
        Triple(0.61f, 0.08f, 1.0f)
    )

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val corner = 14f * density
        rect.set(0f, 0f, w, h)
        clipPath.reset()
        clipPath.addRoundRect(rect, corner, corner, Path.Direction.CW)

        canvas.save()
        canvas.clipPath(clipPath)

        // 1. Mini background gradient
        paint.shader = LinearGradient(
            0f, 0f, w * 0.3f, h,
            intArrayOf(
                previewTokens.bgGradientTop,
                previewTokens.bgGradientMid,
                previewTokens.bgGradientBottom
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect, paint)

        // 2. Mini ambient orbs
        paint.shader = RadialGradient(
            w * 0.82f, h * 0.18f, w * 0.55f,
            intArrayOf(previewTokens.orbPrimary, Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.82f, h * 0.18f, w * 0.55f, paint)

        paint.shader = RadialGradient(
            w * 0.18f, h * 0.65f, w * 0.50f,
            intArrayOf(previewTokens.orbSecondary, Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.18f, h * 0.65f, w * 0.50f, paint)
        paint.shader = null

        // 3. Mini subtle stars for Midnight Galaxy
        if (previewTokens.hasStars) {
            for ((sx, sy, sr) in miniStars) {
                paint.color = ColorUtils.setAlphaComponent(previewTokens.starPrimary, 165)
                canvas.drawCircle(w * sx, h * sy, sr * density, paint)
            }
        }

        val pad = 10f * density

        // 4. Mini hero glass card
        val heroTop = pad
        val heroBottom = h * 0.50f
        drawMiniGlassBox(canvas, pad, heroTop, w - pad, heroBottom, 9f * density)

        // Accent pill & mini title lines inside hero card
        val innerPad = 8f * density
        paint.color = previewTokens.accentPrimary
        canvas.drawRoundRect(
            RectF(w - pad - innerPad - 24f * density, heroTop + innerPad, w - pad - innerPad, heroTop + innerPad + 5f * density),
            3f * density, 3f * density, paint
        )
        paint.color = previewTokens.textPrimary
        canvas.drawRoundRect(
            RectF(w - pad - innerPad - 46f * density, heroTop + innerPad + 10f * density, w - pad - innerPad, heroTop + innerPad + 16f * density),
            3f * density, 3f * density, paint
        )
        // Mini rank badge on left
        paint.color = previewTokens.badgeFill
        canvas.drawRoundRect(
            RectF(pad + innerPad, heroTop + innerPad, pad + innerPad + 24f * density, heroTop + innerPad + 17f * density),
            5f * density, 5f * density, paint
        )
        strokePaint.color = previewTokens.badgeBorder
        canvas.drawRoundRect(
            RectF(pad + innerPad, heroTop + innerPad, pad + innerPad + 24f * density, heroTop + innerPad + 17f * density),
            5f * density, 5f * density, strokePaint
        )

        // Mini progress bar
        val barY = heroBottom - innerPad - 4f * density
        paint.color = previewTokens.progressTrack
        canvas.drawRoundRect(
            RectF(pad + innerPad, barY, w - pad - innerPad, barY + 4f * density),
            2f * density, 2f * density, paint
        )
        paint.shader = LinearGradient(
            pad + innerPad, 0f, w * 0.65f, 0f,
            previewTokens.progressFillStart, previewTokens.progressFillEnd, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(
            RectF(pad + innerPad, barY, w * 0.68f, barY + 4f * density),
            2f * density, 2f * density, paint
        )
        paint.shader = null

        // 5. Mini 2-column metric cards
        val rowTop = heroBottom + 6f * density
        val rowBottom = h * 0.76f
        val gap = 6f * density
        val midX = w / 2f
        drawMiniGlassBox(canvas, pad, rowTop, midX - gap / 2f, rowBottom, 7f * density)
        drawMiniGlassBox(canvas, midX + gap / 2f, rowTop, w - pad, rowBottom, 7f * density)

        paint.color = previewTokens.accentPrimary
        canvas.drawCircle(midX - gap / 2f - 10f * density, (rowTop + rowBottom) / 2f, 3f * density, paint)
        paint.color = previewTokens.success
        canvas.drawCircle(w - pad - 10f * density, (rowTop + rowBottom) / 2f, 3f * density, paint)

        // 6. Mini floating navigation dock
        val dockTop = h * 0.82f
        val dockBottom = h - 7f * density
        drawMiniGlassBox(canvas, pad + 6f * density, dockTop, w - pad - 6f * density, dockBottom, 9f * density)
        // Active pill inside dock
        paint.shader = LinearGradient(
            w * 0.58f, dockTop, w - pad - 10f * density, dockBottom,
            previewTokens.navActiveFillStart, previewTokens.navActiveFillEnd, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(
            RectF(w * 0.62f, dockTop + 2.5f * density, w - pad - 10f * density, dockBottom - 2.5f * density),
            6f * density, 6f * density, paint
        )
        paint.shader = null

        canvas.restore()

        // Outer preview frame border
        strokePaint.color = previewTokens.cardBorder
        canvas.drawRoundRect(
            RectF(0.5f * density, 0.5f * density, w - 0.5f * density, h - 0.5f * density),
            corner, corner, strokePaint
        )
    }

    private fun drawMiniGlassBox(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        radius: Float
    ) {
        val box = RectF(left, top, right, bottom)
        paint.shader = LinearGradient(
            left, top, left, bottom,
            previewTokens.cardFillTop, previewTokens.cardFillBottom, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(box, radius, radius, paint)
        paint.shader = null

        strokePaint.color = previewTokens.cardBorder
        canvas.drawRoundRect(box, radius, radius, strokePaint)
    }
}

object ThemePreviewCardFactory {

    fun create(
        context: Context,
        activeTokens: AppThemeTokens,
        themeId: AppThemeId,
        isSelected: Boolean,
        onSelect: (AppThemeId) -> Unit
    ): LinearLayout {
        val previewTokens = ThemeCatalog.get(themeId)

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            isFocusable = true
            val pad = GlassUi.dp(context, 14)
            setPadding(pad, pad, pad, pad)
            background = GlassUi.glassSurface(
                context = context,
                fillTop = if (isSelected) activeTokens.cardElevatedFillTop else activeTokens.cardFillTop,
                fillBottom = if (isSelected) activeTokens.cardElevatedFillBottom else activeTokens.cardFillBottom,
                borderColor = if (isSelected) activeTokens.accentPrimary else activeTokens.cardBorder,
                highlightColor = activeTokens.cardBorderHighlight,
                cornerDp = activeTokens.cardCornerDp,
                borderWidthDp = if (isSelected) 1.6f else 1f,
                hasSpecularSheen = activeTokens.hasSpecularSheen
            )
            elevation = GlassUi.dpF(context, if (isSelected) activeTokens.cardElevationDp + 2f else activeTokens.cardElevationDp)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = GlassUi.dp(context, 12)
            }
            setOnClickListener { onSelect(themeId) }
        }
        GlassUi.attachPressMicroInteraction(card)

        // Miniature live preview canvas
        val preview = ThemeMiniPreviewView(context, previewTokens).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                GlassUi.dp(context, 124)
            )
        }
        card.addView(preview)

        // Title + Active badge row
        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, GlassUi.dp(context, 12), 0, GlassUi.dp(context, 4))
        }

        val nameCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        nameCol.addView(TextView(context).apply {
            text = "${themeId.titleFa}  ·  ${themeId.titleEn}"
            textSize = 14.5f
            setTextColor(activeTokens.textPrimary)
            setTypeface(null, Typeface.BOLD)
        })
        nameCol.addView(TextView(context).apply {
            text = themeId.subtitleFa
            textSize = 12f
            setTextColor(activeTokens.textSecondary)
            setPadding(0, GlassUi.dp(context, 3), 0, 0)
        })
        headerRow.addView(nameCol)

        val statusBadge = if (isSelected) {
            GlassUi.pillBadge(
                context = context,
                text = "✓ فعال",
                textColor = activeTokens.textOnAccent,
                fillColor = activeTokens.accentPrimary,
                borderColor = activeTokens.accentSoftBorder
            )
        } else {
            GlassUi.pillBadge(
                context = context,
                text = "انتخاب",
                textColor = activeTokens.textSecondary,
                fillColor = activeTokens.badgeFill,
                borderColor = activeTokens.badgeBorder
            )
        }
        headerRow.addView(
            statusBadge,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = GlassUi.dp(context, 10)
            }
        )
        card.addView(headerRow)

        // Palette swatch dots strip for visual polish
        val swatches = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, GlassUi.dp(context, 6), 0, 0)
        }
        val swatchColors = listOf(
            previewTokens.bgGradientTop,
            previewTokens.cardFillTop,
            previewTokens.accentPrimary,
            previewTokens.accentSecondary,
            previewTokens.success
        )
        for (color in swatchColors) {
            val dot = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                    setStroke(maxOf(1, GlassUi.dp(context, 1)), activeTokens.cardBorder)
                }
                layoutParams = LinearLayout.LayoutParams(
                    GlassUi.dp(context, 14),
                    GlassUi.dp(context, 14)
                ).apply {
                    marginEnd = GlassUi.dp(context, 6)
                }
            }
            swatches.addView(dot)
        }
        card.addView(swatches)

        return card
    }
}
