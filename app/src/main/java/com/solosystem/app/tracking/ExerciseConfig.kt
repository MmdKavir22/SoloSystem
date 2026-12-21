package com.solosystem.app.tracking

/** Three landmark indices (a, b, c); the tracked angle is the one at the middle joint b. */
data class JointTriple(val a: Int, val b: Int, val c: Int)

/**
 * All tunable numbers for one exercise. Angles decrease from the start pose (>= [startAngle])
 * to the peak pose (<= [peakAngle]); a repetition is a full start -> peak -> start cycle.
 * These defaults are reasonable starting points, NOT calibrated values: calibrate on real devices.
 */
data class ExerciseConfig(
    val id: String,
    val titleFa: String,
    val left: JointTriple,
    val right: JointTriple,
    val startAngle: Float,
    val peakAngle: Float,
    val hysteresisDeg: Float = 8f,
    val minVisibility: Float = 0.5f,
    val holdStartMs: Long = 400,
    val minRepMs: Long = 700,
    val maxRepMs: Long = 10_000,
    val lostGraceMs: Long = 700,
    val smoothingAlpha: Float = 0.5f,
    val frameMargin: Float = 0.02f,
    val maxScaleJump: Float = 0.35f,
    val maxPositionJump: Float = 0.35f,
    val met: Float,
    val cameraHintFa: String
) {
    init {
        require(startAngle - peakAngle > 2 * hysteresisDeg) { "start/peak thresholds too close for the hysteresis" }
    }
}

object ExerciseCatalog {
    val situp = ExerciseConfig(
        id = "situp",
        titleFa = "دراز و نشست",
        left = JointTriple(PoseIndex.L_SHOULDER, PoseIndex.L_HIP, PoseIndex.L_KNEE),
        right = JointTriple(PoseIndex.R_SHOULDER, PoseIndex.R_HIP, PoseIndex.R_KNEE),
        startAngle = 115f,
        peakAngle = 85f,
        met = 3.8f,
        cameraHintFa = "گوشی را از کنار (نیم‌رخ) و حدود ۲ متر دورتر روی زمین بگذار تا شانه، لگن و زانو کامل دیده شوند. زانوها خم باشند."
    )

    val squat = ExerciseConfig(
        id = "squat",
        titleFa = "اسکات",
        left = JointTriple(PoseIndex.L_HIP, PoseIndex.L_KNEE, PoseIndex.L_ANKLE),
        right = JointTriple(PoseIndex.R_HIP, PoseIndex.R_KNEE, PoseIndex.R_ANKLE),
        startAngle = 158f,
        peakAngle = 115f,
        met = 5.0f,
        cameraHintFa = "گوشی را از کنار و روبه‌روی بدن، حدود ۲ تا ۳ متر دورتر بگذار تا کل بدن از سر تا پا دیده شود."
    )

    val pushup = ExerciseConfig(
        id = "pushup",
        titleFa = "شنا",
        left = JointTriple(PoseIndex.L_SHOULDER, PoseIndex.L_ELBOW, PoseIndex.L_WRIST),
        right = JointTriple(PoseIndex.R_SHOULDER, PoseIndex.R_ELBOW, PoseIndex.R_WRIST),
        startAngle = 150f,
        peakAngle = 100f,
        met = 3.8f,
        cameraHintFa = "گوشی را از کنار و کف زمین، حدود ۲ متر دورتر بگذار تا شانه، آرنج و مچ کامل دیده شوند."
    )

    private val all: Map<String, ExerciseConfig> = listOf(situp, squat, pushup).associateBy { it.id }

    fun get(id: String): ExerciseConfig? = all[id]
    fun isSupported(id: String): Boolean = all.containsKey(id)
    val supportedIds: List<String> get() = all.keys.toList()
    const val UNSUPPORTED_FA = "شمارش با دوربین برای این تمرین هنوز پشتیبانی نمی‌شود"
}
