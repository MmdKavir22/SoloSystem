package com.solosystem.app.tracking

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.max

/**
 * Draws the skeleton above a PreviewView (scale type FILL_CENTER). The mapping accounts for the
 * center-crop scaling and for front-camera mirroring.
 */
class PoseOverlayView(context: Context) : View(context) {
    private var frame: PoseFrame? = null
    private var imgW = 0
    private var imgH = 0
    var mirror = false
    var skeletonVisible = true
        set(v) { field = v; invalidate() }

    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4FC3F7")
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

    fun setPose(f: PoseFrame?, w: Int, h: Int) {
        frame = f; imgW = w; imgH = h
        invalidate()
    }

    fun clear() = setPose(null, 0, 0)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val f = frame ?: return
        if (!skeletonVisible || imgW == 0 || imgH == 0 || width == 0 || height == 0) return
        val scale = max(width / imgW.toFloat(), height / imgH.toFloat())
        val dx = (width - imgW * scale) / 2f
        val dy = (height - imgH * scale) / 2f
        fun px(l: Landmark) = (if (mirror) 1f - l.x else l.x) * imgW * scale + dx
        fun py(l: Landmark) = l.y * imgH * scale + dy
        val lms = f.landmarks
        if (lms.size < PoseIndex.COUNT) return
        for ((a, b) in CONNECTIONS) {
            val la = lms[a]; val lb = lms[b]
            if (la.visibility < 0.5f || lb.visibility < 0.5f) continue
            canvas.drawLine(px(la), py(la), px(lb), py(lb), line)
        }
        for (i in JOINTS) {
            val l = lms[i]
            if (l.visibility < 0.5f) continue
            canvas.drawCircle(px(l), py(l), 8f, dot)
        }
    }

    companion object {
        private val CONNECTIONS = listOf(
            11 to 12, 11 to 13, 13 to 15, 12 to 14, 14 to 16,
            11 to 23, 12 to 24, 23 to 24,
            23 to 25, 25 to 27, 24 to 26, 26 to 28
        )
        private val JOINTS = listOf(11, 12, 13, 14, 15, 16, 23, 24, 25, 26, 27, 28)
    }
}
