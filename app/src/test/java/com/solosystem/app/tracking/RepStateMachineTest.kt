package com.solosystem.app.tracking

import org.junit.Assert.assertEquals
import org.junit.Test

class RepStateMachineTest {
    private val cfg = ExerciseCatalog.situp

    private fun run(m: RepStateMachine, points: List<Pair<Long, Float>>) = points.map { (t, a) -> m.update(a, t) }

    @Test fun startPoseNeedsToBeHeld() {
        val m = RepStateMachine(cfg)
        assertEquals(RepEvent.NONE, m.update(150f, 0))
        assertEquals(Phase.WAITING_START, m.phase)
        assertEquals(RepEvent.START_CONFIRMED, m.update(150f, cfg.holdStartMs))
        assertEquals(Phase.AT_START, m.phase)
    }

    @Test fun briefTouchOfStartPoseDoesNotConfirm() {
        val m = RepStateMachine(cfg)
        m.update(150f, 0)
        m.update(100f, 100) // leaves before the hold time
        m.update(150f, 200)
        assertEquals(Phase.WAITING_START, m.phase)
    }

    @Test fun oneFullCycleCountsExactlyOnce() {
        val m = RepStateMachine(cfg)
        m.update(150f, 0); m.update(150f, 500)
        m.update(100f, 600); m.update(80f, 900)
        m.update(120f, 1200)
        assertEquals(RepEvent.REP_COUNTED, m.update(150f, 1500))
        assertEquals(1, m.repetitions)
        // staying in the start pose must not count again
        for (t in 1600L..3000L step 100) m.update(150f, t)
        assertEquals(1, m.repetitions)
    }

    @Test fun peakBounceDoesNotDoubleCount() {
        val m = RepStateMachine(cfg)
        m.update(150f, 0); m.update(150f, 500)
        m.update(100f, 600); m.update(80f, 900)
        m.update(100f, 1000) // leaves the peak zone...
        m.update(80f, 1100)  // ...and falls back to the peak
        m.update(120f, 1500) // leaves the peak zone again (one phase change per update)
        m.update(150f, 1900)
        assertEquals(1, m.repetitions)
    }

    @Test fun halfwayRepIsIncomplete() {
        val m = RepStateMachine(cfg)
        m.update(150f, 0); m.update(150f, 500)
        m.update(100f, 600)
        assertEquals(RepEvent.INCOMPLETE, m.update(150f, 1400))
        assertEquals(0, m.repetitions)
    }

    @Test fun tooFastCycleIsRejected() {
        val m = RepStateMachine(cfg)
        m.update(150f, 0); m.update(150f, 500)
        m.update(100f, 600); m.update(80f, 650); m.update(120f, 700)
        assertEquals(RepEvent.TOO_FAST, m.update(150f, 750))
        assertEquals(0, m.repetitions)
    }

    @Test fun stuckInTheMiddleTimesOut() {
        val m = RepStateMachine(cfg)
        m.update(150f, 0); m.update(150f, 500)
        m.update(100f, 600)
        assertEquals(RepEvent.TIMEOUT, m.update(100f, 600 + cfg.maxRepMs + 1))
        assertEquals(Phase.WAITING_START, m.phase)
    }

    @Test fun trackingLossResetsPhaseButKeepsCount() {
        val m = RepStateMachine(cfg)
        m.update(150f, 0); m.update(150f, 500)
        m.update(100f, 600); m.update(80f, 900); m.update(120f, 1200); m.update(150f, 1700)
        assertEquals(1, m.repetitions)
        m.update(100f, 1800)
        m.onTrackingLost()
        assertEquals(Phase.WAITING_START, m.phase)
        assertEquals(1, m.repetitions)
    }

    @Test fun resetClearsCount() {
        val m = RepStateMachine(cfg)
        m.update(150f, 0); m.update(150f, 500)
        m.update(100f, 600); m.update(80f, 900); m.update(120f, 1200); m.update(150f, 1700)
        assertEquals(1, m.repetitions)
        m.resetAll()
        assertEquals(0, m.repetitions)
        assertEquals(Phase.WAITING_START, m.phase)
    }
}
