package com.solosystem.app.tracking

enum class Phase { WAITING_START, AT_START, MOVING_TO_PEAK, AT_PEAK, RETURNING }

enum class RepEvent { NONE, START_CONFIRMED, PEAK_REACHED, REP_COUNTED, INCOMPLETE, TOO_FAST, TOO_SLOW, TIMEOUT }

/**
 * Counts a repetition only after a complete cycle: confirmed start pose -> peak pose -> back to start.
 * Hysteresis, a hold time for the start pose and min/max cycle durations guard against jitter.
 */
class RepStateMachine(private val cfg: ExerciseConfig) {
    var phase: Phase = Phase.WAITING_START
        private set
    var repetitions: Int = 0
        private set

    private var holdBeganMs = -1L
    private var cycleBeganMs = 0L

    fun update(angle: Float, nowMs: Long): RepEvent {
        val startExit = cfg.startAngle - cfg.hysteresisDeg
        val peakExit = cfg.peakAngle + cfg.hysteresisDeg

        if ((phase == Phase.MOVING_TO_PEAK || phase == Phase.AT_PEAK || phase == Phase.RETURNING) &&
            nowMs - cycleBeganMs > cfg.maxRepMs
        ) {
            toWaiting()
            return RepEvent.TIMEOUT
        }

        when (phase) {
            Phase.WAITING_START -> {
                if (angle >= cfg.startAngle) {
                    if (holdBeganMs < 0) holdBeganMs = nowMs
                    if (nowMs - holdBeganMs >= cfg.holdStartMs) {
                        phase = Phase.AT_START
                        return RepEvent.START_CONFIRMED
                    }
                } else {
                    holdBeganMs = -1L
                }
            }
            Phase.AT_START -> {
                if (angle < startExit) {
                    phase = Phase.MOVING_TO_PEAK
                    cycleBeganMs = nowMs
                }
            }
            Phase.MOVING_TO_PEAK -> {
                if (angle <= cfg.peakAngle) {
                    phase = Phase.AT_PEAK
                    return RepEvent.PEAK_REACHED
                } else if (angle >= cfg.startAngle) {
                    phase = Phase.AT_START
                    return RepEvent.INCOMPLETE
                }
            }
            Phase.AT_PEAK -> {
                if (angle > peakExit) phase = Phase.RETURNING
            }
            Phase.RETURNING -> {
                if (angle <= cfg.peakAngle) {
                    phase = Phase.AT_PEAK
                } else if (angle >= cfg.startAngle) {
                    val duration = nowMs - cycleBeganMs
                    phase = Phase.AT_START
                    return when {
                        duration < cfg.minRepMs -> RepEvent.TOO_FAST
                        duration > cfg.maxRepMs -> RepEvent.TOO_SLOW
                        else -> {
                            repetitions++
                            RepEvent.REP_COUNTED
                        }
                    }
                }
            }
        }
        return RepEvent.NONE
    }

    /** Tracking was lost or paused: forget the movement phase (the count is kept). */
    fun onTrackingLost() = toWaiting()

    fun resetAll() {
        repetitions = 0
        toWaiting()
    }

    private fun toWaiting() {
        phase = Phase.WAITING_START
        holdBeganMs = -1L
    }
}
