package com.solosystem.app.ui.components

import android.app.ActivityManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.solosystem.app.ui.theme.ThemeTokens

object GlassDrawables {

    fun dp(context: Context, value: Float): Float =
        value * context.resources.displayMetrics.density

    fun dpInt(context: Context, value: Float): Int =
        (value * context.resources.displayMetrics.density + 0.5f).toInt()

    fun isLowEndDevice(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        return am.isLowRamDevice
    }

    /**
     * Multi-layer glass surface drawable:
     * 1) Soft tinted translucent base gradient
     * 2) Subtle specular glass top reflection sheen
     * 3) Crisp outer hairline stroke border
     * Works smoothly on API 24-34 with zero RenderScript/CPU blur cost.
     */
    fun glassCard(
        context: Context,
        tokens: ThemeTokens,
        elevated: Boolean = false,
        subtle: Boolean = false,
        radiusDp: Float = tokens.cardRadiusDp,
        strokeColor: Int = tokens.borderGlass,
        strokeWidthDp: Float = tokens.strokeWidthDp,
        reducedEffects: Boolean = false
    ): Drawable {
        val r = dp(context, radiusDp)
        val strokePx = maxOf(1, dpInt(context, strokeWidthDp))
        val baseColor = when {
            elevated -> tokens.surfaceGlassElevated
            subtle -> tokens.surfaceGlassSubtle
            else -> tokens.surfaceGlass
        }

        if (reducedEffects) {
            return GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = r
                setColor(baseColor)
                setStroke(strokePx, strokeColor)
            }
        }

        val base = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                adjustAlpha(baseColor, 1.06f),
                baseColor,
                adjustAlpha(baseColor, 0.94f)
            )
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
        }

        val reflection = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                tokens.reflectionTop,
                Color.TRANSPARENT,
                tokens.reflectionBottom
            )
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
        }

        val border = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
            setColor(Color.TRANSPARENT)
            setStroke(strokePx, strokeColor)
        }

        val inset = dpInt(context, 0.5f)
        val layers = LayerDrawable(arrayOf(base, InsetDrawable(reflection, inset), border))
        return layers
    }

    /**
     * Floating navigation pill background with stronger glass sheen.
     */
    fun navContainer(context: Context, tokens: ThemeTokens, reducedEffects: Boolean): Drawable {
        val r = dp(context, tokens.navRadiusDp)
        val strokePx = maxOf(1, dpInt(context, tokens.strokeWidthDp))
        if (reducedEffects) {
            return GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = r
                setColor(tokens.surfaceNav)
                setStroke(strokePx, tokens.borderNav)
            }
        }
        val base = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                adjustAlpha(tokens.surfaceNav, 1.08f),
                tokens.surfaceNav
            )
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
        }
        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(tokens.reflectionTop, Color.TRANSPARENT)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
        }
        val border = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
            setColor(Color.TRANSPARENT)
            setStroke(strokePx, tokens.borderNav)
        }
        return LayerDrawable(arrayOf(base, InsetDrawable(sheen, dpInt(context, 0.5f)), border))
    }

    fun navActivePill(context: Context, tokens: ThemeTokens): Drawable {
        val r = dp(context, tokens.navRadiusDp - 5f)
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
            setColor(tokens.surfaceNavActive)
            setStroke(maxOf(1, dpInt(context, 1f)), tokens.borderNavActive)
        }
    }

    fun gradientButton(
        context: Context,
        tokens: ThemeTokens,
        startColor: Int,
        endColor: Int,
        radiusDp: Float = tokens.buttonRadiusDp,
        strokeColor: Int = Color.argb(60, 255, 255, 255)
    ): Drawable {
        val r = dp(context, radiusDp)
        val content = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(startColor, endColor)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
            setStroke(maxOf(1, dpInt(context, 0.75f)), strokeColor)
        }
        val mask = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
            setColor(Color.WHITE)
        }
        return RippleDrawable(ColorStateList.valueOf(tokens.rippleColor), content, mask)
    }

    fun neutralGlassButton(
        context: Context,
        tokens: ThemeTokens,
        radiusDp: Float = tokens.buttonRadiusDp
    ): Drawable {
        val r = dp(context, radiusDp)
        val content = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
            setColor(tokens.buttonNeutralBg)
            setStroke(maxOf(1, dpInt(context, 1f)), tokens.buttonNeutralBorder)
        }
        val mask = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = r
            setColor(Color.WHITE)
        }
        return RippleDrawable(ColorStateList.valueOf(tokens.rippleColor), content, mask)
    }

    fun chipDrawable(
        context: Context,
        bgColor: Int,
        strokeColor: Int,
        radiusDp: Float = 999f
    ): Drawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(context, radiusDp)
            setColor(bgColor)
            setStroke(maxOf(1, dpInt(context, 1f)), strokeColor)
        }
    }

    fun progressTrack(context: Context, tokens: ThemeTokens, radiusDp: Float = tokens.progressRadiusDp): Drawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(context, radiusDp)
            setColor(tokens.trackBg)
        }
    }

    fun progressFill(context: Context, startColor: Int, endColor: Int, radiusDp: Float): Drawable {
        return GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(startColor, endColor)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(context, radiusDp)
        }
    }

    fun dialogBackground(context: Context, tokens: ThemeTokens): Drawable {
        return glassCard(
            context = context,
            tokens = tokens,
            elevated = true,
            radiusDp = tokens.cardRadiusDp + 4f,
            strokeColor = tokens.borderGlassStrong,
            strokeWidthDp = 1.2f
        ).let { base ->
            // Ensure dialog surface is opaque enough for crisp readability
            val backing = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(context, tokens.cardRadiusDp + 4f)
                setColor(tokens.surfaceDialog)
            }
            LayerDrawable(arrayOf(backing, base))
        }
    }

    /**
     * Safe native RenderEffect blur for API 31+ devices that are not low-RAM.
     * Automatically skips on API < 31 or when reducedEffects is enabled.
     */
    fun applyOptionalBlur(view: View, context: Context, radiusPx: Float, reducedEffects: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reducedEffects && !isLowEndDevice(context)) {
            view.setRenderEffect(RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP))
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            view.setRenderEffect(null)
        }
    }

    /**
     * Subtle tactile press scale micro-interaction.
     */
    fun attachPressScale(view: View, pressedScale: Float = 0.965f) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate()
                        .scaleX(pressedScale)
                        .scaleY(pressedScale)
                        .setDuration(90L)
                        .setInterpolator(DecelerateInterpolator())
                        .start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(150L)
                        .setInterpolator(DecelerateInterpolator())
                        .start()
                }
            }
            false
        }
    }

    fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    fun blendColors(from: Int, to: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inv = 1f - t
        val a = (Color.alpha(from) * inv + Color.alpha(to) * t).toInt()
        val r = (Color.red(from) * inv + Color.red(to) * t).toInt()
        val g = (Color.green(from) * inv + Color.green(to) * t).toInt()
        val b = (Color.blue(from) * inv + Color.blue(to) * t).toInt()
        return Color.argb(a, r, g, b)
    }
}
