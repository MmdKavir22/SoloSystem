package com.solosystem.app.tracking

enum class Problem { NONE, NO_BODY, LOW_CONFIDENCE, OUT_OF_FRAME, GLITCH }

data class Measurement(
    val problem: Problem,
    val angle: Float = Float.NaN,
    val refLength: Float = 0f,
    val jointX: Float = 0f,
    val jointY: Float = 0f
)

/** Validates landmark visibility, picks the better body side (with hysteresis) and measures the joint angle. */
class ExerciseAnalyzer(private val cfg: ExerciseConfig) {
    private var side = -1 // 0 = left, 1 = right

    fun reset() {
        side = -1
    }

    fun measure(frame: PoseFrame?): Measurement {
        if (frame == null || frame.landmarks.size < PoseIndex.COUNT) return Measurement(Problem.NO_BODY)
        val l = quality(frame, cfg.left)
        val r = quality(frame, cfg.right)
        val ok = { q: Float -> q >= cfg.minVisibility }
        val chosen = when {
            side == 0 && ok(l) && !(ok(r) && r > l + 0.15f) -> 0
            side == 1 && ok(r) && !(ok(l) && l > r + 0.15f) -> 1
            ok(l) && (!ok(r) || l >= r) -> 0
            ok(r) -> 1
            else -> -1
        }
        if (chosen < 0) return Measurement(Problem.LOW_CONFIDENCE)
        val t = if (chosen == 0) cfg.left else cfg.right
        val a = frame.landmarks[t.a]
        val b = frame.landmarks[t.b]
        val c = frame.landmarks[t.c]
        val m = cfg.frameMargin
        for (p in listOf(a, b, c)) {
            if (p.x < m || p.x > 1f - m || p.y < m || p.y > 1f - m) return Measurement(Problem.OUT_OF_FRAME)
        }
        val ang = Geometry.angleDeg(a, b, c, frame.aspect)
        if (ang.isNaN()) return Measurement(Problem.LOW_CONFIDENCE)
        side = chosen
        return Measurement(Problem.NONE, ang, Geometry.distance(a, b, frame.aspect), b.x, b.y)
    }

    private fun quality(frame: PoseFrame, t: JointTriple): Float =
        minOf(frame.landmarks[t.a].visibility, frame.landmarks[t.b].visibility, frame.landmarks[t.c].visibility)
}
