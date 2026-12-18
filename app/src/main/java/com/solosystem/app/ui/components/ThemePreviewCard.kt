package com.solosystem.app.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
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
import com.solosystem.app.ui.theme.AppThemeId
import com.solosystem.app.ui.theme.ThemeCatalog
import com.solosystem.app.ui.theme.ThemeTokens

/**
 * Miniature rendered preview of a theme's actual tokens (background, orbs,
 * optional stars, frosted glass card, progress bar, accent CTA, floating nav).
 */
class ThemeMiniViewport(context: Context, private val previewTokens: ThemeTokens) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val clipPath = android.graphics.Path()
    private val starCoords = floatArrayOf(
        0.16f, 0.14f, 0.9f,
        0.38f, 0.10f, 1.1f,
        0.66f, 0.18f, 0.8f,
        0.84f, 0.11f, 1.0f,
        0.24f, 0.30f, 0.7f,
        0.74f, 0.32f, 0.9f,
        0.52f, 0.24f, 0.65f,
        0.90f, 0.28f, 0.75f
    )

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val d = resources.displayMetrics.density
        val cr = 12f * d

        // Clip entire miniature phone viewport to rounded rect
        clipPath.reset()
        rect.set(0f, 0f, w, h)
        clipPath.addRoundRect(rect, cr, cr, android.graphics.Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clipPath)

        // 1. Theme background gradient
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(previewTokens.bgGradientTop, previewTokens.bgGradientMid, previewTokens.bgGradientBottom),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)

        // 2. Ambient orbs
        paint.shader = RadialGradient(
            w * 0.2f, h * 0.2f, maxOf(w, h) * 0.55f,
            intArrayOf(previewTokens.ambientOrbPrimary, Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.2f, h * 0.2f, maxOf(w, h) * 0.55f, paint)

        paint.shader = RadialGradient(
            w * 0.85f, h * 0.55f, maxOf(w, h) * 0.5f,
            intArrayOf(previewTokens.ambientOrbSecondary, Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.85f, h * 0.55f, maxOf(w, h) * 0.5f, paint)
        paint.shader = null

        // 3. Subtle stars for Midnight Galaxy
        if (previewTokens.showStars) {
            paint.color = GlassDrawables.adjustAlpha(previewTokens.starTint, 0.72f)
            var i = 0
            while (i < starCoords.size) {
                canvas.drawCircle(starCoords[i] * w, starCoords[i + 1] * h, starCoords[i + 2] * d, paint)
                i += 3
            }
        }

        // 4. Mini header eyebrow
        paint.color = previewTokens.accent
        rect.set(w * 0.34f, h * 0.11f, w * 0.66f, h * 0.14f)
        canvas.drawRoundRect(rect, 2f * d, 2f * d, paint)

        // 5. Mini glass hero card
        val cardLeft = w * 0.10f
        val cardRight = w * 0.90f
        val cardTop = h * 0.22f
        val cardBottom = h * 0.68f
        rect.set(cardLeft, cardTop, cardRight, cardBottom)
        paint.color = previewTokens.surfaceGlassElevated
        canvas.drawRoundRect(rect, 8f * d, 8f * d, paint)

        // Top reflection sheen inside mini card
        paint.shader = LinearGradient(
            0f, cardTop, 0f, cardTop + (cardBottom - cardTop) * 0.45f,
            intArrayOf(previewTokens.reflectionTop, Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, 8f * d, 8f * d, paint)
        paint.shader = null

        // Mini card hairline border
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.9f * d
        paint.color = previewTokens.borderGlassStrong
        canvas.drawRoundRect(rect, 8f * d, 8f * d, paint)
        paint.style = Paint.Style.FILL

        // Mini card title line + rank chip
        paint.color = previewTokens.textPrimary
        rect.set(cardLeft + 8f * d, cardTop + 10f * d, cardLeft + 34f * d, cardTop + 17f * d)
        canvas.drawRoundRect(rect, 3f * d, 3f * d, paint)

        paint.color = previewTokens.accentSoft
        rect.set(cardRight - 26f * d, cardTop + 9f * d, cardRight - 8f * d, cardTop + 19f * d)
        canvas.drawRoundRect(rect, 3f * d, 3f * d, paint)
        paint.color = previewTokens.accent
        rect.set(cardRight - 22f * d, cardTop + 12.5f * d, cardRight - 12f * d, cardTop + 15.5f * d)
        canvas.drawRoundRect(rect, 1.5f * d, 1.5f * d, paint)

        // Mini progress bar
        paint.color = previewTokens.trackBg
        rect.set(cardLeft + 8f * d, cardBottom - 15f * d, cardRight - 8f * d, cardBottom - 9.5f * d)
        canvas.drawRoundRect(rect, 3f * d, 3f * d, paint)
        paint.shader = LinearGradient(
            cardLeft + 8f * d, 0f, cardRight - 24f * d, 0f,
            intArrayOf(previewTokens.buttonPrimaryStart, previewTokens.accent),
            null,
            Shader.TileMode.CLAMP
        )
        rect.set(cardLeft + 8f * d, cardBottom - 15f * d, cardRight - 22f * d, cardBottom - 9.5f * d)
        canvas.drawRoundRect(rect, 3f * d, 3f * d, paint)
        paint.shader = null

        // 6. Mini floating bottom nav pill
        val navTop = h * 0.77f
        val navBottom = h * 0.90f
        rect.set(w * 0.14f, navTop, w * 0.86f, navBottom)
        paint.color = previewTokens.surfaceNav
        canvas.drawRoundRect(rect, 8f * d, 8f * d, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f * d
        paint.color = previewTokens.borderNav
        canvas.drawRoundRect(rect, 8f * d, 8f * d, paint)
        paint.style = Paint.Style.FILL

        // Mini active pill inside nav
        paint.color = previewTokens.surfaceNavActive
        rect.set(w * 0.17f, navTop + 2.5f * d, w * 0.37f, navBottom - 2.5f * d)
        canvas.drawRoundRect(rect, 5f * d, 5f * d, paint)
        paint.color = previewTokens.accent
        canvas.drawCircle(w * 0.27f, (navTop + navBottom) / 2f, 2f * d, paint)
        paint.color = previewTokens.textMuted
        canvas.drawCircle(w * 0.45f, (navTop + navBottom) / 2f, 1.8f * d, paint)
        canvas.drawCircle(w * 0.61f, (navTop + navBottom) / 2f, 1.8f * d, paint)
        canvas.drawCircle(w * 0.76f, (navTop + navBottom) / 2f, 1.8f * d, paint)

        canvas.restore()

        // Outer hairline frame
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f * d
        paint.color = previewTokens.borderGlassStrong
        rect.set(0.5f * d, 0.5f * d, w - 0.5f * d, h - 0.5f * d)
        canvas.drawRoundRect(rect, cr, cr, paint)
    }
}

object ThemePreviewCard {

    fun create(
        context: Context,
        themeId: AppThemeId,
        activeTokens: ThemeTokens,
        isSelected: Boolean,
        reducedEffects: Boolean,
        onSelect: () -> Unit
    ): LinearLayout {
        val previewTokens = ThemeCatalog.tokensFor(themeId)
        val dp = { v: Float -> GlassDrawables.dpInt(context, v) }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12f), dp(12f), dp(12f), dp(12f))
            background = GlassDrawables.glassCard(
                context = context,
                tokens = activeTokens,
                elevated = isSelected,
                radiusDp = activeTokens.cardRadiusDp,
                strokeColor = if (isSelected) activeTokens.accent else activeTokens.borderGlass,
                strokeWidthDp = if (isSelected) 1.6f else 1f,
                reducedEffects = reducedEffects
            )
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10f)
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { onSelect() }
        }
        GlassDrawables.attachPressScale(card, 0.98f)

        // Miniature viewport preview
        val viewport = ThemeMiniViewport(context, previewTokens).apply {
            layoutParams = LinearLayout.LayoutParams(dp(92f), dp(108f)).apply {
                marginEnd = dp(14f)
            }
        }
        card.addView(viewport)

        // Info column
        val info = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        // Top row: badge + selected pill
        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(6f)
            }
        }

        val badge = TextView(context).apply {
            text = themeId.badgeLabel
            textSize = 9.5f
            setTypeface(null, Typeface.BOLD)
            letterSpacing = 0.08f
            setTextColor(previewTokens.accent)
            setPadding(dp(8f), dp(3f), dp(8f), dp(3f))
            background = GlassDrawables.chipDrawable(
                context,
                previewTokens.accentSoft,
                GlassDrawables.adjustAlpha(previewTokens.accent, 0.45f)
            )
        }
        topRow.addView(badge)

        val spacer = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        topRow.addView(spacer)

        if (isSelected) {
            val activeBadge = TextView(context).apply {
                text = "✓ فعال"
                textSize = 10f
                setTypeface(null, Typeface.BOLD)
                setTextColor(activeTokens.textOnAccent)
                setPadding(dp(9f), dp(3f), dp(9f), dp(3f))
                background = GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(activeTokens.buttonPrimaryStart, activeTokens.buttonPrimaryEnd)
                ).apply {
                    cornerRadius = GlassDrawables.dp(context, 999f)
                }
            }
            topRow.addView(activeBadge)
        } else {
            val selectHint = TextView(context).apply {
                text = "انتخاب"
                textSize = 10f
                setTextColor(activeTokens.textMuted)
                setPadding(dp(8f), dp(3f), dp(8f), dp(3f))
                background = GlassDrawables.chipDrawable(
                    context,
                    activeTokens.surfaceChip,
                    activeTokens.borderGlass
                )
            }
            topRow.addView(selectHint)
        }
        info.addView(topRow)

        // Theme Name
        val nameTv = TextView(context).apply {
            text = themeId.displayName
            textSize = 16.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(activeTokens.textPrimary)
            gravity = Gravity.START
        }
        info.addView(nameTv)

        // Description
        val descTv = TextView(context).apply {
            text = themeId.shortDescription
            textSize = 12f
            setTextColor(activeTokens.textSecondary)
            setLineSpacing(GlassDrawables.dp(context, 2f), 1f)
            setPadding(0, dp(4f), 0, dp(8f))
            gravity = Gravity.START
        }
        info.addView(descTv)

        // Mini swatch bar showing theme palette accurately
        val swatches = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val swatchColors = intArrayOf(
            previewTokens.bgGradientMid,
            previewTokens.surfaceGlassElevated,
            previewTokens.accent,
            previewTokens.accentSecondary,
            previewTokens.success
        )
        for (c in swatchColors) {
            val dot = View(context).apply {
                layoutParams = LinearLayout.LayoutParams(dp(16f), dp(16f)).apply {
                    marginEnd = dp(6f)
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(c)
                    setStroke(maxOf(1, dp(1f)), previewTokens.borderGlassStrong)
                }
            }
            swatches.addView(dot)
        }
        info.addView(swatches)

        card.addView(info)
        return card
    }
}
