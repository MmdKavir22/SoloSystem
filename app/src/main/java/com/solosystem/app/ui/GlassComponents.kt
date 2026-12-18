package com.solosystem.app.ui

import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.solosystem.app.theme.AppThemeTokens

object GlassUi {

    fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    fun dpF(context: Context, value: Float): Float =
        value * context.resources.displayMetrics.density

    /**
     * Multi-layered glassmorphism panel drawable:
     * 1. Vertical translucent glass fill gradient.
     * 2. Subtle top-edge specular reflection sheen (glass highlight).
     * 3. Crisp hairline border stroke.
     */
    fun glassSurface(
        context: Context,
        fillTop: Int,
        fillBottom: Int,
        borderColor: Int,
        highlightColor: Int,
        cornerDp: Float,
        borderWidthDp: Float = 1f,
        hasSpecularSheen: Boolean = true
    ): Drawable {
        val radius = dpF(context, cornerDp)
        val strokePx = maxOf(1, dpF(context, borderWidthDp).toInt())

        val base = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(fillTop, fillBottom)
        ).apply {
            cornerRadius = radius
            setStroke(strokePx, borderColor)
        }

        if (!hasSpecularSheen) return base

        val sheenTop = ColorUtils.setAlphaComponent(highlightColor, 48)
        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(sheenTop, Color.TRANSPARENT)
        ).apply {
            cornerRadius = radius
        }

        val layers = LayerDrawable(arrayOf(base, sheen))
        layers.setLayerInset(1, strokePx, strokePx, strokePx, 0)
        return layers
    }

    fun glassCard(
        context: Context,
        tokens: AppThemeTokens,
        elevated: Boolean = false,
        cornerDp: Float = tokens.cardCornerDp
    ): LinearLayout {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(context, 16)
            setPadding(pad, pad, pad, pad)
            background = glassSurface(
                context = context,
                fillTop = if (elevated) tokens.cardElevatedFillTop else tokens.cardFillTop,
                fillBottom = if (elevated) tokens.cardElevatedFillBottom else tokens.cardFillBottom,
                borderColor = tokens.cardBorder,
                highlightColor = tokens.cardBorderHighlight,
                cornerDp = cornerDp,
                hasSpecularSheen = tokens.hasSpecularSheen
            )
            elevation = dpF(context, if (elevated) tokens.cardElevationDp + 2f else tokens.cardElevationDp)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                outlineAmbientShadowColor = tokens.cardShadowColor
                outlineSpotShadowColor = tokens.cardShadowColor
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(context, 12)
            }
        }
        return card
    }

    fun glassButton(
        context: Context,
        tokens: AppThemeTokens,
        label: String,
        style: ButtonStyle = ButtonStyle.PRIMARY,
        icon: GlassIconType? = null,
        minHeightDp: Int = 46,
        onClick: () -> Unit
    ): LinearLayout {
        val startColor: Int
        val endColor: Int
        val borderColor: Int
        val textColor: Int

        when (style) {
            ButtonStyle.PRIMARY -> {
                startColor = tokens.buttonPrimaryStart
                endColor = tokens.buttonPrimaryEnd
                borderColor = tokens.buttonPrimaryBorder
                textColor = tokens.textOnAccent
            }
            ButtonStyle.SUCCESS -> {
                startColor = tokens.buttonSuccessStart
                endColor = tokens.buttonSuccessEnd
                borderColor = tokens.buttonSuccessBorder
                textColor = tokens.textOnAccent
            }
            ButtonStyle.SECONDARY -> {
                startColor = tokens.buttonSecondaryFill
                endColor = tokens.buttonSecondaryFill
                borderColor = tokens.buttonSecondaryBorder
                textColor = tokens.buttonSecondaryText
            }
        }

        val radius = dpF(context, tokens.buttonCornerDp)
        val contentDrawable = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(startColor, endColor)
        ).apply {
            cornerRadius = radius
            setStroke(maxOf(1, dp(context, 1)), borderColor)
        }
        val mask = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = radius
        }
        val ripple = RippleDrawable(ColorStateList.valueOf(tokens.rippleColor), contentDrawable, mask)

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            minimumHeight = dp(context, minHeightDp)
            setPadding(dp(context, 16), dp(context, 10), dp(context, 16), dp(context, 10))
            background = ripple
            setOnClickListener { onClick() }
        }

        val labelView = TextView(context).apply {
            text = label
            textSize = 13.5f
            setTextColor(textColor)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            tag = "button_label"
        }
        container.addView(labelView)

        if (icon != null) {
            val iconView = ImageView(context).apply {
                setImageDrawable(GlassIconDrawable(icon, textColor, dp(context, 16)))
                layoutParams = LinearLayout.LayoutParams(dp(context, 16), dp(context, 16)).apply {
                    marginStart = dp(context, 8)
                }
            }
            container.addView(iconView)
        }

        attachPressMicroInteraction(container)
        return container
    }

    fun setGlassButtonText(button: LinearLayout?, newText: String) {
        val tv = button?.findViewWithTag<TextView>("button_label") ?: return
        tv.text = newText
    }

    fun attachPressMicroInteraction(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate()
                        .scaleX(0.97f)
                        .scaleY(0.97f)
                        .setDuration(95L)
                        .setInterpolator(DecelerateInterpolator())
                        .start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(140L)
                        .setInterpolator(DecelerateInterpolator())
                        .start()
                }
            }
            false
        }
    }

    fun pillBadge(
        context: Context,
        text: String,
        textColor: Int,
        fillColor: Int,
        borderColor: Int
    ): TextView {
        return TextView(context).apply {
            this.text = text
            textSize = 11f
            setTextColor(textColor)
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(context, 10), dp(context, 4), dp(context, 10), dp(context, 4))
            background = GradientDrawable().apply {
                setColor(fillColor)
                cornerRadius = dpF(context, 99f)
                setStroke(maxOf(1, dp(context, 1)), borderColor)
            }
        }
    }

    fun iconContainer(
        context: Context,
        iconType: GlassIconType,
        iconColor: Int,
        bgColor: Int,
        borderColor: Int,
        boxSizeDp: Int = 38,
        iconSizeDp: Int = 19
    ): FrameLayout {
        val box = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(context, boxSizeDp), dp(context, boxSizeDp))
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dpF(context, 12f)
                setStroke(maxOf(1, dp(context, 1)), borderColor)
            }
        }
        val iv = ImageView(context).apply {
            setImageDrawable(GlassIconDrawable(iconType, iconColor, dp(context, iconSizeDp)))
            layoutParams = FrameLayout.LayoutParams(
                dp(context, iconSizeDp),
                dp(context, iconSizeDp),
                Gravity.CENTER
            )
        }
        box.addView(iv)
        return box
    }

    fun showGlassDialog(
        context: Context,
        tokens: AppThemeTokens,
        title: String,
        message: String,
        positiveText: String,
        negativeText: String? = null,
        icon: GlassIconType? = null,
        isWarning: Boolean = false,
        onPositive: (() -> Unit)? = null
    ): Dialog {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(if (tokens.isLightStatusBar) 0.28f else 0.58f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                attributes = attributes.apply {
                    blurBehindRadius = 28
                }
            }
        }

        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            val pad = dp(context, 22)
            setPadding(pad, pad, pad, pad)
            background = glassSurface(
                context = context,
                fillTop = tokens.dialogFillTop,
                fillBottom = tokens.dialogFillBottom,
                borderColor = tokens.dialogBorder,
                highlightColor = tokens.cardBorderHighlight,
                cornerDp = 24f,
                hasSpecularSheen = tokens.hasSpecularSheen
            )
        }

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (icon != null) {
            val accent = if (isWarning) tokens.warning else tokens.accentPrimary
            val softBg = if (isWarning) tokens.warningSoftBg else tokens.accentSoftBg
            val softBorder = if (isWarning) tokens.warningSoftBorder else tokens.accentSoftBorder
            headerRow.addView(
                iconContainer(context, icon, accent, softBg, softBorder, 36, 18).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(context, 36), dp(context, 36)).apply {
                        marginEnd = dp(context, 12)
                    }
                }
            )
        }
        headerRow.addView(TextView(context).apply {
            text = title
            textSize = 17f
            setTextColor(tokens.textPrimary)
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        panel.addView(headerRow)

        panel.addView(TextView(context).apply {
            text = message
            textSize = 13.5f
            setTextColor(tokens.textSecondary)
            setLineSpacing(dpF(context, 3f), 1f)
            setPadding(0, dp(context, 12), 0, dp(context, 20))
        })

        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        actions.addView(
            glassButton(
                context = context,
                tokens = tokens,
                label = positiveText,
                style = ButtonStyle.PRIMARY,
                minHeightDp = 44
            ) {
                dialog.dismiss()
                onPositive?.invoke()
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        if (negativeText != null) {
            actions.addView(
                glassButton(
                    context = context,
                    tokens = tokens,
                    label = negativeText,
                    style = ButtonStyle.SECONDARY,
                    minHeightDp = 44
                ) {
                    dialog.dismiss()
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(context, 10)
                }
            )
        }
        panel.addView(actions)

        val wrapper = FrameLayout(context).apply {
            val margin = dp(context, 24)
            setPadding(margin, margin, margin, margin)
            addView(
                panel,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        dialog.setContentView(wrapper)
        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
        return dialog
    }
}

enum class ButtonStyle {
    PRIMARY,
    SUCCESS,
    SECONDARY
}

/**
 * Smooth rounded glass progress bar with gradient fill and zero layout thrash.
 */
class GlassProgressBar(
    context: Context,
    private var trackColor: Int,
    private var fillStartColor: Int,
    private var fillEndColor: Int,
    initialProgress: Float = 0f
) : View(context) {

    private var progress: Float = initialProgress.coerceIn(0f, 1f)
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackColor }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val fillRect = RectF()

    fun setProgressFraction(fraction: Float) {
        progress = fraction.coerceIn(0f, 1f)
        invalidate()
    }

    fun updateColors(track: Int, start: Int, end: Int) {
        trackColor = track
        fillStartColor = start
        fillEndColor = end
        trackPaint.color = track
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val r = h / 2f

        rect.set(0f, 0f, w, h)
        canvas.drawRoundRect(rect, r, r, trackPaint)

        if (progress > 0f) {
            val fillWidth = maxOf(h, w * progress)
            fillRect.set(0f, 0f, minOf(w, fillWidth), h)
            fillPaint.shader = LinearGradient(
                0f, 0f, fillRect.right, 0f,
                fillStartColor, fillEndColor, Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(fillRect, r, r, fillPaint)
        }
    }
}

/**
 * Floating themed glass notification banner that replaces unstyled system Toasts
 * while automatically adapting to the active theme.
 */
class GlassBannerController(private val hostContainer: FrameLayout) {

    private val handler = Handler(Looper.getMainLooper())
    private var activeBanner: View? = null
    private var hideRunnable: Runnable? = null

    fun show(
        tokens: AppThemeTokens,
        title: String,
        message: String,
        icon: GlassIconType = GlassIconType.CHECK_CIRCLE,
        isWarning: Boolean = false,
        durationMs: Long = 3200L
    ) {
        dismissImmediate()
        val context = hostContainer.context
        val accent = if (isWarning) tokens.warning else tokens.accentPrimary
        val softBg = if (isWarning) tokens.warningSoftBg else tokens.accentSoftBg
        val softBorder = if (isWarning) tokens.warningSoftBorder else tokens.accentSoftBorder

        val banner = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            val hPad = GlassUi.dp(context, 14)
            val vPad = GlassUi.dp(context, 12)
            setPadding(hPad, vPad, hPad, vPad)
            background = GlassUi.glassSurface(
                context = context,
                fillTop = tokens.dialogFillTop,
                fillBottom = tokens.dialogFillBottom,
                borderColor = if (isWarning) tokens.warningSoftBorder else tokens.dialogBorder,
                highlightColor = tokens.cardBorderHighlight,
                cornerDp = 18f,
                hasSpecularSheen = tokens.hasSpecularSheen
            )
            elevation = GlassUi.dpF(context, 10f)
            setOnClickListener { dismissAnimated() }
        }

        banner.addView(
            GlassUi.iconContainer(context, icon, accent, softBg, softBorder, 34, 17).apply {
                layoutParams = LinearLayout.LayoutParams(
                    GlassUi.dp(context, 34),
                    GlassUi.dp(context, 34)
                ).apply {
                    marginEnd = GlassUi.dp(context, 12)
                }
            }
        )

        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        textCol.addView(TextView(context).apply {
            text = title
            textSize = 13f
            setTextColor(tokens.textPrimary)
            setTypeface(null, Typeface.BOLD)
        })
        if (message.isNotEmpty()) {
            textCol.addView(TextView(context).apply {
                text = message
                textSize = 12f
                setTextColor(tokens.textSecondary)
                setPadding(0, GlassUi.dp(context, 2), 0, 0)
            })
        }
        banner.addView(textCol)

        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP
        ).apply {
            val m = GlassUi.dp(context, 16)
            setMargins(m, GlassUi.dp(context, 14), m, 0)
        }

        banner.alpha = 0f
        banner.translationY = -GlassUi.dpF(context, 24f)
        hostContainer.addView(banner, lp)
        activeBanner = banner

        banner.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(240L)
            .setInterpolator(DecelerateInterpolator())
            .start()

        val runnable = Runnable { dismissAnimated() }
        hideRunnable = runnable
        handler.postDelayed(runnable, durationMs)
    }

    private fun dismissAnimated() {
        val banner = activeBanner ?: return
        hideRunnable?.let { handler.removeCallbacks(it) }
        hideRunnable = null
        activeBanner = null
        banner.animate()
            .alpha(0f)
            .translationY(-GlassUi.dpF(hostContainer.context, 20f))
            .setDuration(200L)
            .withEndAction { hostContainer.removeView(banner) }
            .start()
    }

    fun dismissImmediate() {
        hideRunnable?.let { handler.removeCallbacks(it) }
        hideRunnable = null
        activeBanner?.let {
            it.animate().cancel()
            hostContainer.removeView(it)
        }
        activeBanner = null
    }
}
