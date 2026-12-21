package com.solosystem.app.tracking

import kotlin.math.acos
import kotlin.math.hypot

object Geometry {
    /** Angle in degrees at joint [b] between segments b->a and b->c (2D, aspect-corrected). NaN if degenerate. */
    fun angleDeg(a: Landmark, b: Landmark, c: Landmark, aspect: Float = 1f): Float {
        val v1x = (a.x - b.x) * aspect
        val v1y = a.y - b.y
        val v2x = (c.x - b.x) * aspect
        val v2y = c.y - b.y
        val n1 = hypot(v1x, v1y)
        val n2 = hypot(v2x, v2y)
        if (n1 < 1e-6f || n2 < 1e-6f) return Float.NaN
        val cos = ((v1x * v2x + v1y * v2y) / (n1 * n2)).coerceIn(-1f, 1f)
        return Math.toDegrees(acos(cos.toDouble())).toFloat()
    }

    fun distance(a: Landmark, b: Landmark, aspect: Float = 1f): Float =
        hypot((a.x - b.x) * aspect, a.y - b.y)
}

/** Exponential moving average over all landmark coordinates; visibility is passed through untouched. */
class LandmarkSmoother(private val alpha: Float) {
    private var prev: List<Landmark>? = null

    fun smooth(frame: PoseFrame): PoseFrame {
        val p = prev
        val out = if (p == null || p.size != frame.landmarks.size) {
            frame.landmarks
        } else {
            frame.landmarks.mapIndexed { i, l ->
                val o = p[i]
                Landmark(
                    o.x + alpha * (l.x - o.x),
                    o.y + alpha * (l.y - o.y),
                    o.z + alpha * (l.z - o.z),
                    l.visibility
                )
            }
        }
        prev = out
        return PoseFrame(out, frame.timestampMs, frame.aspect)
    }

    fun reset() {
        prev = null
    }
}
