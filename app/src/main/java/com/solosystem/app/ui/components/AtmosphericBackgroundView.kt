package com.solosystem.app.ui.components

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator
import com.solosystem.app.ui.theme.ThemeTokens
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight atmospheric backdrop rendering:
 * - Multi-stop vertical gradient
 * - Cached radial ambient lighting orbs
 * - Subtle deterministic starfield for Midnight Galaxy (static fallback when reducedEffects is true)
 * Zero allocations occur during onDraw().
 */
class AtmosphericBackgroundView(context: Context) : View(context) {

    private var tokens: ThemeTokens? = null
    private var reducedEffects: Boolean = false

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val orb1Paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val orb2Paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val orb3Paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private var orb1Cx = 0f
    private var orb1Cy = 0f
    private var orb1R = 0f
    private var orb2Cx = 0f
    private var orb2Cy = 0f
    private var orb2R = 0f
    private var orb3Cx = 0f
    private var orb3Cy = 0f
    private var orb3R = 0f

    private class StarPoint(
        val xRatio: Float,
        val yRatio: Float,
        val radiusDp: Float,
        val baseAlpha: Float,
        val phase: Float,
        val speed: Float
    )

    private val stars: List<StarPoint> = List(54) { idx ->
        val rng = Random(idx * 7919 + 42)
        // Concentrate stars delicately in upper 62% of viewport with a sparse tail lower down
        val yRaw = rng.nextFloat()
        val yRatio = if (idx < 38) yRaw * 0.58f else 0.58f + yRaw * 0.40f
        StarPoint(
            xRatio = rng.nextFloat(),
            yRatio = yRatio,
            radiusDp = 0.55f + rng.nextFloat() * 0.95f,
            baseAlpha = 0.14f + rng.nextFloat() * 0.42f,
            phase = rng.nextFloat() * (Math.PI.toFloat() * 2f),
            speed = 0.7f + rng.nextFloat() * 1.1f
        )
    }

    private var twinklePhase = 0f
    private var twinkleAnimator: ValueAnimator? = null

    fun applyTheme(newTokens: ThemeTokens, reduced: Boolean) {
        tokens = newTokens
        reducedEffects = reduced
        rebuildShaders(width, height)
        updateAnimatorState()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildShaders(w, h)
    }

    private fun rebuildShaders(w: Int, h: Int) {
        val t = tokens ?: return
        if (w <= 0 || h <= 0) return

        bgPaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(t.bgGradientTop, t.bgGradientMid, t.bgGradientBottom),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )

        orb1Cx = w * 0.16f
        orb1Cy = h * 0.14f
        orb1R = maxOf(w, h) * 0.46f
        orb1Paint.shader = RadialGradient(
            orb1Cx, orb1Cy, orb1R,
            intArrayOf(t.ambientOrbPrimary, Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )

        orb2Cx = w * 0.88f
        orb2Cy = h * 0.34f
        orb2R = maxOf(w, h) * 0.44f
        orb2Paint.shader = RadialGradient(
            orb2Cx, orb2Cy, orb2R,
            intArrayOf(t.ambientOrbSecondary, Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )

        orb3Cx = w * 0.50f
        orb3Cy = h * 0.88f
        orb3R = maxOf(w, h) * 0.40f
        orb3Paint.shader = RadialGradient(
            orb3Cx, orb3Cy, orb3R,
            intArrayOf(t.ambientOrbTertiary, Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    private fun updateAnimatorState() {
        val t = tokens
        val shouldAnimate = isAttachedToWindow && t != null && t.showStars && !reducedEffects && !GlassDrawables.isLowEndDevice(context)
        if (shouldAnimate) {
            if (twinkleAnimator == null) {
                twinkleAnimator = ValueAnimator.ofFloat(0f, (Math.PI * 2.0).toFloat()).apply {
                    duration = 7200L
                    repeatCount = ValueAnimator.INFINITE
                    interpolator = LinearInterpolator()
                    addUpdateListener { anim ->
                        twinklePhase = anim.animatedValue as Float
                        invalidate()
                    }
                    start()
                }
            } else if (twinkleAnimator?.isStarted == false) {
                twinkleAnimator?.start()
            }
        } else {
            twinkleAnimator?.cancel()
            twinkleAnimator = null
            twinklePhase = 0f
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateAnimatorState()
    }

    override fun onDetachedFromWindow() {
        twinkleAnimator?.cancel()
        twinkleAnimator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val t = tokens ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        canvas.drawRect(0f, 0f, w, h, bgPaint)

        if (!reducedEffects) {
            canvas.drawCircle(orb1Cx, orb1Cy, orb1R, orb1Paint)
            canvas.drawCircle(orb2Cx, orb2Cy, orb2R, orb2Paint)
            canvas.drawCircle(orb3Cx, orb3Cy, orb3R, orb3Paint)
        }

        if (t.showStars && t.starAlphaScale > 0f) {
            val density = resources.displayMetrics.density
            val baseR = Color.red(t.starTint)
            val baseG = Color.green(t.starTint)
            val baseB = Color.blue(t.starTint)

            for (s in stars) {
                val pulse = if (reducedEffects) {
                    1f
                } else {
                    0.74f + 0.26f * sin((twinklePhase * s.speed + s.phase).toDouble()).toFloat()
                }
                val alpha = (s.baseAlpha * pulse * t.starAlphaScale * 255f).toInt().coerceIn(0, 255)
                starPaint.color = Color.argb(alpha, baseR, baseG, baseB)
                val cx = s.xRatio * w
                val cy = s.yRatio * h
                val radius = s.radiusDp * density
                canvas.drawCircle(cx, cy, radius, starPaint)
            }
        }
    }
}
