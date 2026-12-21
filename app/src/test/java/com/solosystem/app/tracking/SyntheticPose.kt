package com.solosystem.app.tracking

import kotlin.math.cos
import kotlin.math.sin

/** Builds synthetic landmark frames where the tracked joint has exactly the requested angle. */
object SyntheticPose {
    fun frame(
        cfg: ExerciseConfig,
        angleDeg: Float,
        ts: Long,
        visibility: Float = 1f,
        segment: Float = 0.2f
    ): PoseFrame {
        val lms = MutableList(PoseIndex.COUNT) { Landmark(0.5f, 0.5f, 0f, 0.1f) }
        val t = cfg.left
        val rad = Math.toRadians(angleDeg.toDouble())
        lms[t.b] = Landmark(0.5f, 0.5f, 0f, visibility)
        lms[t.c] = Landmark(0.7f, 0.5f, 0f, visibility)
        lms[t.a] = Landmark(
            0.5f + segment * cos(rad).toFloat(),
            0.5f + segment * sin(rad).toFloat(),
            0f,
            visibility
        )
        return PoseFrame(lms, ts, 1f)
    }
}

/** Feeds an engine with a scripted movement at 30 fps and records every result. */
class Script(val engine: TrackingEngine, private val cfg: ExerciseConfig = engine.config) {
    var t = 1_000L
    private val step = 33L
    val results = mutableListOf<TrackingResult>()
    val last: TrackingResult get() = results.last()

    private fun feed(angle: Float?, vis: Float = 1f, segment: Float = 0.2f) {
        val frame = angle?.let { SyntheticPose.frame(cfg, it, t, vis, segment) }
        results.add(engine.processFrame(frame, t))
        t += step
    }

    fun hold(angle: Float, ms: Long, vis: Float = 1f, segment: Float = 0.2f) {
        var e = 0L
        while (e < ms) { feed(angle, vis, segment); e += step }
    }

    fun ramp(from: Float, to: Float, ms: Long) {
        val n = (ms / step).toInt().coerceAtLeast(1)
        for (i in 1..n) feed(from + (to - from) * i / n)
    }

    fun noHuman(ms: Long) {
        var e = 0L
        while (e < ms) { feed(null); e += step }
    }

    fun advance(ms: Long) { t += ms }

    /** One slow, complete repetition: start -> peak -> start. */
    fun rep(start: Float = 150f, peak: Float = 60f, downMs: Long = 800, upMs: Long = 800) {
        ramp(start, peak, downMs)
        hold(peak, 300)
        ramp(peak, start, upMs)
        hold(start, 300)
    }

    /** Wait in the start pose until the machine confirms it. */
    fun settle(start: Float = 150f) = hold(start, 600)

    fun events() = results.map { it.event }.filter { it != RepEvent.NONE }
}
