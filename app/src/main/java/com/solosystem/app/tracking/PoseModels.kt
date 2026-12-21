package com.solosystem.app.tracking

/** One body landmark, normalized to 0..1 in the (upright) camera image. */
data class Landmark(val x: Float, val y: Float, val z: Float = 0f, val visibility: Float = 1f)

/**
 * One pose result. [aspect] = imageWidth / imageHeight of the upright image; it is needed because
 * normalized x and y have different pixel scales, and angles must be computed in real proportions.
 */
class PoseFrame(
    val landmarks: List<Landmark>,
    val timestampMs: Long = 0L,
    val aspect: Float = 1f
)

/** MediaPipe Pose landmark indices that this project uses. */
object PoseIndex {
    const val L_SHOULDER = 11
    const val R_SHOULDER = 12
    const val L_ELBOW = 13
    const val R_ELBOW = 14
    const val L_WRIST = 15
    const val R_WRIST = 16
    const val L_HIP = 23
    const val R_HIP = 24
    const val L_KNEE = 25
    const val R_KNEE = 26
    const val L_ANKLE = 27
    const val R_ANKLE = 28
    const val COUNT = 33
}
