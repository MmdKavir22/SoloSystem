package com.solosystem.app.tracking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryTest {
    private fun lm(x: Float, y: Float) = Landmark(x, y)

    @Test fun rightAngleIs90() {
        assertEquals(90f, Geometry.angleDeg(lm(0.5f, 0.2f), lm(0.5f, 0.5f), lm(0.8f, 0.5f)), 0.01f)
    }

    @Test fun straightLineIs180() {
        assertEquals(180f, Geometry.angleDeg(lm(0.2f, 0.5f), lm(0.5f, 0.5f), lm(0.8f, 0.5f)), 0.01f)
    }

    @Test fun foldedLimbIs0() {
        assertEquals(0f, Geometry.angleDeg(lm(0.8f, 0.5f), lm(0.5f, 0.5f), lm(0.8f, 0.5f)), 0.01f)
    }

    @Test fun degenerateSegmentIsNaN() {
        assertTrue(Geometry.angleDeg(lm(0.5f, 0.5f), lm(0.5f, 0.5f), lm(0.8f, 0.5f)).isNaN())
    }

    @Test fun aspectRatioIsCorrected() {
        // 45 degrees in normalized space becomes a different real angle on a 16:9 image.
        val a = lm(0.6f, 0.6f)
        val b = lm(0.5f, 0.5f)
        val c = lm(0.6f, 0.5f)
        assertEquals(45f, Geometry.angleDeg(a, b, c, 1f), 0.01f)
        assertTrue(Geometry.angleDeg(a, b, c, 16f / 9f) < 40f)
    }

    @Test fun smootherMovesTowardTheNewValue() {
        val s = LandmarkSmoother(0.5f)
        val l1 = List(PoseIndex.COUNT) { Landmark(0f, 0f) }
        val l2 = List(PoseIndex.COUNT) { Landmark(1f, 1f) }
        s.smooth(PoseFrame(l1))
        val out = s.smooth(PoseFrame(l2))
        assertEquals(0.5f, out.landmarks[0].x, 1e-6f)
    }
}
