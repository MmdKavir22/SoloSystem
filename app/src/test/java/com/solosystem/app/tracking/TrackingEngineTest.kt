package com.solosystem.app.tracking

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingEngineTest {
    private val cfg = ExerciseCatalog.situp
    private fun engine(target: Int = 20) = TrackingEngine(cfg, target)

    @Test fun oneCompleteRepetition() {
        val s = Script(engine())
        s.settle(); s.rep()
        assertEquals(1, s.last.repetitions)
        assertTrue(RepEvent.REP_COUNTED in s.events())
    }

    @Test fun fiveCompleteRepetitions() {
        val s = Script(engine())
        s.settle()
        repeat(5) { s.rep() }
        assertEquals(5, s.last.repetitions)
        assertEquals(TrackingStatus.VALID, s.last.trackingStatus)
    }

    @Test fun incompleteRepetitionIsNotCounted() {
        val s = Script(engine())
        s.settle()
        s.ramp(150f, 100f, 600); s.ramp(100f, 150f, 600); s.hold(150f, 300)
        assertEquals(0, s.last.repetitions)
        assertTrue(RepEvent.INCOMPLETE in s.events())
    }

    @Test fun smallMovementsNearTheThresholdAreIgnored() {
        val s = Script(engine())
        s.settle()
        repeat(10) { s.hold(112f, 200); s.hold(122f, 200) }
        assertEquals(0, s.last.repetitions)
        assertEquals(Phase.AT_START, s.last.phase)
    }

    @Test fun landmarkJitterDoesNotChangeTheCount() {
        val rnd = Random(42)
        val s = Script(engine())
        s.settle()
        repeat(3) {
            // noisy start, noisy peak
            for (i in 1..20) s.ramp(150f + rnd.nextFloat() * 10 - 5, 60f + rnd.nextFloat() * 10 - 5, 40)
            for (i in 1..12) s.hold(60f + rnd.nextFloat() * 10 - 5, 33)
            for (i in 1..20) s.ramp(60f + rnd.nextFloat() * 10 - 5, 150f + rnd.nextFloat() * 10 - 5, 40)
        }
        s.hold(150f, 400)
        assertTrue("noisy reps should stay close to 3, got ${s.last.repetitions}", s.last.repetitions in 3..3)
    }

    @Test fun tooFastMovementIsNotCounted() {
        val s = Script(engine())
        s.settle()
        s.ramp(150f, 60f, 130); s.ramp(60f, 150f, 130); s.hold(150f, 300)
        assertEquals(0, s.last.repetitions)
    }

    @Test fun lowConfidenceStopsCountingAndRecoversSafely() {
        val s = Script(engine())
        s.settle()
        s.ramp(150f, 60f, 800)
        s.hold(60f, 2000, vis = 0.2f)
        assertEquals(TrackingStatus.LOW_CONFIDENCE, s.last.trackingStatus)
        assertEquals(Phase.WAITING_START, s.last.phase)
        assertEquals(0, s.last.repetitions)
        // tracking returns while still at the peak: nothing counted until a fresh start pose
        s.hold(60f, 300)
        s.ramp(60f, 150f, 800)
        assertEquals(0, s.last.repetitions)
        s.settle(); s.rep()
        assertEquals(1, s.last.repetitions)
    }

    @Test fun userLeavingAndReturningToTheFrame() {
        val s = Script(engine())
        s.settle(); s.rep()
        s.noHuman(3000)
        assertEquals(TrackingStatus.LOST, s.last.trackingStatus)
        assertEquals(Phase.WAITING_START, s.last.phase)
        assertEquals(1, s.last.repetitions)
        s.settle(); s.rep()
        assertEquals(2, s.last.repetitions)
    }

    @Test fun shortDropoutDoesNotResetTheMovement() {
        val s = Script(engine())
        s.settle()
        s.ramp(150f, 60f, 800)
        s.noHuman(300)
        s.hold(60f, 300)
        s.ramp(60f, 150f, 800); s.hold(150f, 300)
        assertEquals(1, s.last.repetitions)
    }

    @Test fun pauseIgnoresMovementAndResumeReinitializes() {
        val e = engine()
        val s = Script(e)
        s.settle()
        e.pause(s.t)
        s.rep(); s.rep()
        assertEquals(TrackingStatus.PAUSED, s.last.trackingStatus)
        assertEquals(0, s.last.repetitions)
        e.resume(s.t)
        s.settle(); s.rep()
        assertEquals(1, s.last.repetitions)
    }

    @Test fun pausedTimeIsNotPartOfTheSessionDuration() {
        val e = engine()
        val s = Script(e)
        s.hold(150f, 3000)
        e.pause(s.t)
        s.advance(10_000)
        e.resume(s.t)
        s.hold(150f, 2000)
        assertTrue("duration ${s.last.sessionDurationSeconds}", s.last.sessionDurationSeconds in 4..6)
    }

    @Test fun resetClearsCountAndRestartsTheSession() {
        val e = engine()
        val s = Script(e)
        s.settle(); s.rep(); s.rep()
        val oldId = e.sessionId
        e.reset(s.t)
        s.settle()
        assertEquals(0, s.last.repetitions)
        assertNotEquals(oldId, e.sessionId)
    }

    @Test fun switchingExerciseStartsFresh() {
        val e = engine()
        val s = Script(e)
        s.settle(); s.rep()
        assertEquals(1, e.repetitions)
        val squat = ExerciseCatalog.squat
        e.switchExercise(squat, 15, s.t)
        val s2 = Script(e, squat)
        s2.t = s.t
        assertEquals(0, e.repetitions)
        s2.hold(170f, 600)
        s2.ramp(170f, 90f, 900); s2.hold(90f, 300); s2.ramp(90f, 170f, 900); s2.hold(170f, 300)
        assertEquals(1, s2.last.repetitions)
        assertEquals("squat", s2.last.exercise)
    }

    @Test fun startingHalfwayThroughAMovement() {
        val s = Script(engine())
        s.hold(90f, 300)
        s.ramp(90f, 150f, 600)
        s.hold(150f, 200) // not yet confirmed (hold time not reached)
        assertEquals(0, s.last.repetitions)
        s.settle(); s.rep()
        assertEquals(1, s.last.repetitions)
    }

    @Test fun suddenBodySizeJumpResetsThePhase() {
        val s = Script(engine())
        s.settle()
        s.ramp(150f, 60f, 800)
        val firstGlitchFrame = s.results.size
        s.hold(60f, 100, segment = 0.45f) // a different, much closer person appears
        assertEquals(TrackingStatus.LOST, s.results[firstGlitchFrame].trackingStatus)
        assertEquals(Phase.WAITING_START, s.last.phase)
        assertEquals(0, s.last.repetitions)
    }

    @Test fun targetReachedFlag() {
        val s = Script(engine(target = 2))
        s.settle(); s.rep()
        assertFalse(s.last.targetReached)
        s.rep()
        assertTrue(s.last.targetReached)
    }

    @Test fun sessionIsFinishedAndRecordedOnlyOnce() {
        val e = engine()
        val s = Script(e)
        s.settle(); s.rep(); s.rep()
        val a = e.finish(s.t)
        val b = e.finish(s.t + 5000)
        assertEquals(a, b)
        assertEquals(2, a.repetitions)
        val ledger = SessionLedger()
        assertTrue(ledger.tryRecord(a.sessionId))
        assertFalse(ledger.tryRecord(b.sessionId))
        e.reset(s.t)
        assertTrue(ledger.tryRecord(e.finish(s.t).sessionId))
    }

    @Test fun calorieEstimateIsDeterministic() {
        assertEquals(44, CalorieEstimator.estimateKcal(3.8f, 70f, 600))
        assertEquals(0, CalorieEstimator.estimateKcal(3.8f, 70f, 0))
    }

    @Test fun unsupportedExerciseHasNoCameraConfig() {
        assertFalse(ExerciseCatalog.isSupported("run"))
        assertTrue(ExerciseCatalog.isSupported("pushup"))
    }
}
