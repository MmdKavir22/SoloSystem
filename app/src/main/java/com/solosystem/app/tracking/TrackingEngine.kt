package com.solosystem.app.tracking

import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class TrackingStatus { SEARCHING, VALID, LOW_CONFIDENCE, OUT_OF_FRAME, LOST, PAUSED }

data class TrackingResult(
    val exercise: String,
    val repetitions: Int,
    val targetRepetitions: Int,
    val phase: Phase,
    val phaseFa: String,
    val trackingStatus: TrackingStatus,
    val sessionDurationSeconds: Int,
    val feedbackFa: String,
    val angleDeg: Float?,
    val event: RepEvent,
    val targetReached: Boolean
)

data class SessionSummary(
    val sessionId: String,
    val exerciseId: String,
    val repetitions: Int,
    val durationSeconds: Int
)

/** Remembers which sessions were already saved so a session can never be recorded twice. */
class SessionLedger {
    private val ids = HashSet<String>()
    fun tryRecord(sessionId: String): Boolean = ids.add(sessionId)
}

object CalorieEstimator {
    /** kcal ~= MET x weight(kg) x hours. A rough estimate only. */
    fun estimateKcal(met: Float, weightKg: Float, durationSeconds: Int): Int =
        (met * weightKg * (durationSeconds / 3600f)).roundToInt()
}

/**
 * Camera -> landmarks -> [processFrame] -> repetition count. Pure Kotlin (no Android types) and driven
 * by the timestamps passed in, so it is fully deterministic and unit-testable.
 */
class TrackingEngine(config: ExerciseConfig, targetRepetitions: Int) {
    var config: ExerciseConfig = config
        private set
    var target: Int = targetRepetitions
        private set
    var paused: Boolean = false
        private set
    var sessionId: String = UUID.randomUUID().toString()
        private set

    private var analyzer = ExerciseAnalyzer(config)
    private var smoother = LandmarkSmoother(config.smoothingAlpha)
    private var machine = RepStateMachine(config)

    private var startedAtMs = -1L
    private var pausedTotalMs = 0L
    private var pauseBeganMs = -1L
    private var lastValidMs = -1L
    private var everValid = false
    private var lostHandled = false
    private var prevRef = 0f
    private var prevX = 0f
    private var prevY = 0f
    private var prevMs = 0L
    private var lastEvent = RepEvent.NONE
    private var lastEventMs = -10_000L
    private var lastStatus = TrackingStatus.SEARCHING
    private var lastAngle: Float? = null
    private var summary: SessionSummary? = null

    val repetitions: Int get() = machine.repetitions

    fun processFrame(frame: PoseFrame?, nowMs: Long): TrackingResult {
        if (startedAtMs < 0) startedAtMs = nowMs
        if (paused) return build(TrackingStatus.PAUSED, nowMs, RepEvent.NONE)

        val smoothed = frame?.let { smoother.smooth(it) }
        var m = analyzer.measure(smoothed)
        if (m.problem == Problem.NONE && isGlitch(m, nowMs)) {
            m = Measurement(Problem.GLITCH)
            smoother.reset()
            analyzer.reset()
        }

        var event = RepEvent.NONE
        val status: TrackingStatus
        if (m.problem == Problem.NONE) {
            lastValidMs = nowMs
            everValid = true
            lostHandled = false
            prevRef = m.refLength
            prevX = m.jointX
            prevY = m.jointY
            prevMs = nowMs
            lastAngle = m.angle
            event = machine.update(m.angle, nowMs)
            if (event != RepEvent.NONE) {
                lastEvent = event
                lastEventMs = nowMs
            }
            status = TrackingStatus.VALID
        } else {
            lastAngle = null
            val lostFor = if (lastValidMs < 0) 0L else nowMs - lastValidMs
            if (m.problem == Problem.GLITCH || (everValid && lostFor > config.lostGraceMs && !lostHandled)) {
                machine.onTrackingLost()
                lostHandled = true
                prevRef = 0f
            }
            status = when (m.problem) {
                Problem.NO_BODY -> if (everValid) TrackingStatus.LOST else TrackingStatus.SEARCHING
                Problem.LOW_CONFIDENCE -> TrackingStatus.LOW_CONFIDENCE
                Problem.OUT_OF_FRAME -> TrackingStatus.OUT_OF_FRAME
                else -> TrackingStatus.LOST
            }
        }
        return build(status, nowMs, event)
    }

    /** A sudden jump in body size or position (e.g. another person, a model glitch) is not a real movement. */
    private fun isGlitch(m: Measurement, nowMs: Long): Boolean {
        if (prevRef <= 0f) return false
        val scaleJump = abs(m.refLength - prevRef) / prevRef
        val posJump = hypot(m.jointX - prevX, m.jointY - prevY)
        val fast = nowMs - prevMs <= 250
        return scaleJump > config.maxScaleJump || (fast && posJump > config.maxPositionJump)
    }

    fun pause(nowMs: Long) {
        if (paused) return
        paused = true
        pauseBeganMs = nowMs
    }

    fun resume(nowMs: Long) {
        if (!paused) return
        pausedTotalMs += nowMs - pauseBeganMs
        paused = false
        pauseBeganMs = -1L
        reinitTracking()
    }

    /** Resets the repetition counter and the session timer, and starts a new session id. */
    fun reset(nowMs: Long) {
        machine.resetAll()
        reinitTracking()
        startedAtMs = nowMs
        pausedTotalMs = 0L
        pauseBeganMs = if (paused) nowMs else -1L
        lastEvent = RepEvent.NONE
        summary = null
        sessionId = UUID.randomUUID().toString()
    }

    /** Switching exercise starts a completely new session. */
    fun switchExercise(newConfig: ExerciseConfig, newTarget: Int, nowMs: Long) {
        config = newConfig
        target = newTarget
        analyzer = ExerciseAnalyzer(newConfig)
        smoother = LandmarkSmoother(newConfig.smoothingAlpha)
        machine = RepStateMachine(newConfig)
        everValid = false
        lastStatus = TrackingStatus.SEARCHING
        reset(nowMs)
    }

    /** Idempotent: calling it again returns the very same summary (same session id). */
    fun finish(nowMs: Long): SessionSummary {
        summary?.let { return it }
        val s = SessionSummary(sessionId, config.id, machine.repetitions, durationSeconds(nowMs))
        summary = s
        return s
    }

    private fun reinitTracking() {
        machine.onTrackingLost()
        smoother.reset()
        analyzer.reset()
        lastValidMs = -1L
        lostHandled = false
        prevRef = 0f
    }

    private fun durationSeconds(nowMs: Long): Int {
        if (startedAtMs < 0) return 0
        val currentPause = if (paused && pauseBeganMs >= 0) nowMs - pauseBeganMs else 0L
        return ((nowMs - startedAtMs - pausedTotalMs - currentPause).coerceAtLeast(0L) / 1000L).toInt()
    }

    private fun build(status: TrackingStatus, nowMs: Long, event: RepEvent): TrackingResult {
        lastStatus = status
        return TrackingResult(
            exercise = config.id,
            repetitions = machine.repetitions,
            targetRepetitions = target,
            phase = machine.phase,
            phaseFa = phaseLabelFa(machine.phase),
            trackingStatus = status,
            sessionDurationSeconds = durationSeconds(nowMs),
            feedbackFa = feedback(status, nowMs),
            angleDeg = lastAngle,
            event = event,
            targetReached = target > 0 && machine.repetitions >= target
        )
    }

    private fun feedback(status: TrackingStatus, nowMs: Long): String = when (status) {
        TrackingStatus.PAUSED -> "شمارش متوقف شد"
        TrackingStatus.SEARCHING -> "در حال شناسایی بدن"
        TrackingStatus.OUT_OF_FRAME -> "بدن را کامل در کادر قرار دهید"
        TrackingStatus.LOW_CONFIDENCE -> "زاویه دوربین را تنظیم کنید"
        TrackingStatus.LOST -> "شمارش متوقف شد؛ بدن را در کادر قرار دهید"
        TrackingStatus.VALID -> {
            if (target > 0 && machine.repetitions >= target) {
                "هدف کامل شد؛ پایان و ذخیره را بزن"
            } else if (lastEvent != RepEvent.NONE && nowMs - lastEventMs < 1200) {
                eventFeedback(lastEvent)
            } else {
                when (machine.phase) {
                    Phase.WAITING_START -> "به حالت شروع برگردید"
                    Phase.AT_START -> "آماده‌ی تکرار بعدی"
                    Phase.MOVING_TO_PEAK -> "ادامه بده"
                    Phase.AT_PEAK -> "حالا به حالت شروع برگردید"
                    Phase.RETURNING -> "تقریباً تمام شد"
                }
            }
        }
    }

    private fun eventFeedback(e: RepEvent): String = when (e) {
        RepEvent.REP_COUNTED -> "یک تکرار ثبت شد"
        RepEvent.INCOMPLETE -> "حرکت را کامل کنید"
        RepEvent.TOO_FAST -> "حرکت را کنترل‌شده‌تر انجام دهید"
        RepEvent.TOO_SLOW, RepEvent.TIMEOUT -> "به حالت شروع برگردید"
        RepEvent.START_CONFIRMED -> "آماده‌ی تکرار"
        RepEvent.PEAK_REACHED -> "حالا به حالت شروع برگردید"
        RepEvent.NONE -> ""
    }

    companion object {
        fun phaseLabelFa(p: Phase): String = when (p) {
            Phase.WAITING_START -> "منتظر حالت شروع"
            Phase.AT_START -> "حالت شروع"
            Phase.MOVING_TO_PEAK -> "در حال حرکت"
            Phase.AT_PEAK -> "نقطه‌ی اوج"
            Phase.RETURNING -> "در حال بازگشت"
        }
    }
}
