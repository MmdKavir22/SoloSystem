package com.solosystem.app.ui.components

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.solosystem.app.ui.theme.ThemeTokens

object ThemedDialog {

    fun show(
        context: Context,
        tokens: ThemeTokens,
        title: String,
        message: String,
        positiveText: String,
        negativeText: String? = null,
        iconKind: IconKind = IconKind.INFO,
        onPositive: () -> Unit = {}
    ): AlertDialog {
        val dp = { v: Float -> GlassDrawables.dpInt(context, v) }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(20f), dp(20f), dp(20f), dp(18f))
            background = GlassDrawables.dialogBackground(context, tokens)
        }

        // Icon + Title header
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12f)
            }
        }

        val iconWrap = LinearLayout(context).apply {
            gravity = Gravity.CENTER
            background = GlassDrawables.chipDrawable(
                context,
                tokens.accentSoft,
                GlassDrawables.adjustAlpha(tokens.accent, 0.45f),
                12f
            )
            layoutParams = LinearLayout.LayoutParams(dp(40f), dp(40f)).apply {
                marginEnd = dp(12f)
            }
        }
        iconWrap.addView(
            VectorIconView(context, iconKind, tokens.accent, 2f),
            LinearLayout.LayoutParams(dp(22f), dp(22f))
        )
        header.addView(iconWrap)

        val titleView = TextView(context).apply {
            text = title
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(tokens.textPrimary)
            gravity = Gravity.START
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        header.addView(titleView)
        container.addView(header)

        // Message body
        val msgView = TextView(context).apply {
            text = message
            textSize = 13.5f
            setTextColor(tokens.textSecondary)
            setLineSpacing(GlassDrawables.dp(context, 4f), 1f)
            gravity = Gravity.START
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(18f)
            }
        }
        container.addView(msgView)

        val dialog = AlertDialog.Builder(context)
            .setView(container)
            .create()

        // Action row
        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        if (negativeText != null) {
            val negBtn = Button(context).apply {
                text = negativeText
                textSize = 13f
                isAllCaps = false
                setTypeface(null, Typeface.BOLD)
                setTextColor(tokens.textSecondary)
                background = GlassDrawables.neutralGlassButton(context, tokens)
                setOnClickListener { dialog.dismiss() }
            }
            GlassDrawables.attachPressScale(negBtn)
            actions.addView(
                negBtn,
                LinearLayout.LayoutParams(0, dp(44f), 1f).apply { marginEnd = dp(8f) }
            )
        }

        val posBtn = Button(context).apply {
            text = positiveText
            textSize = 13f
            isAllCaps = false
            setTypeface(null, Typeface.BOLD)
            setTextColor(tokens.textOnAccent)
            background = GlassDrawables.gradientButton(
                context, tokens, tokens.buttonPrimaryStart, tokens.buttonPrimaryEnd
            )
            setOnClickListener {
                dialog.dismiss()
                onPositive()
            }
        }
        GlassDrawables.attachPressScale(posBtn)
        actions.addView(
            posBtn,
            LinearLayout.LayoutParams(0, dp(44f), 1f)
        )

        container.addView(actions)

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.show()
        return dialog
    }
}
