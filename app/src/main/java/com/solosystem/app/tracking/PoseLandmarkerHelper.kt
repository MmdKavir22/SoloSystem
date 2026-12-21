package com.solosystem.app.tracking

import android.content.Context
import android.os.SystemClock
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.ImageProcessingOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult

/**
 * Runs MediaPipe Pose Landmarker fully on-device (LIVE_STREAM mode, one pose).
 * The model file `pose_landmarker_lite.task` must be in app/src/main/assets (CI downloads it).
 * Frames are processed latest-first (the camera uses KEEP_ONLY_LATEST) and never leave the phone.
 */
class PoseLandmarkerHelper(
    private val context: Context,
    private val listener: Listener
) {
    interface Listener {
        /** Called on a background thread. [frame] is null when no person was found. */
        fun onPose(frame: PoseFrame?, imageWidth: Int, imageHeight: Int)
        fun onError(message: String)
    }

    @Volatile private var landmarker: PoseLandmarker? = null
    @Volatile private var uprightW = 0
    @Volatile private var uprightH = 0
    private var lastTs = 0L

    var usingGpu = false
        private set

    /** Returns null on success, otherwise a user-facing error message. */
    fun setup(): String? {
        return try {
            landmarker = try {
                usingGpu = true
                create(Delegate.GPU)
            } catch (e: Exception) {
                usingGpu = false
                create(Delegate.CPU)
            }
            null
        } catch (e: Exception) {
            val msg = e.message ?: e.javaClass.simpleName
            if (msg.contains(MODEL, ignoreCase = true) || msg.contains("asset", ignoreCase = true)) {
                "فایل مدل $MODEL داخل برنامه پیدا نشد (بیلد باید آن را دانلود کند)"
            } else {
                "راه‌اندازی تشخیص بدن ناموفق بود: $msg"
            }
        }
    }

    private fun create(delegate: Delegate): PoseLandmarker {
        val base = BaseOptions.builder()
            .setModelAssetPath(MODEL)
            .setDelegate(delegate)
            .build()
        val options = PoseLandmarker.PoseLandmarkerOptions.builder()
            .setBaseOptions(base)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumPoses(1)
            .setMinPoseDetectionConfidence(0.5f)
            .setMinPosePresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setResultListener { result: PoseLandmarkerResult, _ -> onResult(result) }
            .setErrorListener { e -> listener.onError(e.message ?: "pose error") }
            .build()
        return PoseLandmarker.createFromOptions(context, options)
    }

    /** Takes ownership of [proxy] and always closes it. */
    fun detect(proxy: ImageProxy) {
        val lm = landmarker
        if (lm == null) {
            proxy.close()
            return
        }
        try {
            val bitmap = proxy.toBitmap()
            val rotation = proxy.imageInfo.rotationDegrees
            if (rotation % 180 == 0) {
                uprightW = bitmap.width; uprightH = bitmap.height
            } else {
                uprightW = bitmap.height; uprightH = bitmap.width
            }
            val mpImage = BitmapImageBuilder(bitmap).build()
            val opts = ImageProcessingOptions.builder().setRotationDegrees(rotation).build()
            lastTs = maxOf(lastTs + 1, SystemClock.uptimeMillis())
            lm.detectAsync(mpImage, opts, lastTs)
        } catch (e: Exception) {
            listener.onError(e.message ?: "detect error")
        } finally {
            proxy.close()
        }
    }

    private fun onResult(result: PoseLandmarkerResult) {
        val w = uprightW
        val h = uprightH
        val first = result.landmarks().firstOrNull()
        if (first == null || w == 0 || h == 0) {
            listener.onPose(null, w, h)
            return
        }
        val list = first.map {
            Landmark(it.x(), it.y(), it.z(), it.visibility().orElse(0f))
        }
        listener.onPose(PoseFrame(list, SystemClock.uptimeMillis(), w.toFloat() / h.toFloat()), w, h)
    }

    fun close() {
        try {
            landmarker?.close()
        } catch (_: Exception) {
        }
        landmarker = null
    }

    companion object {
        const val MODEL = "pose_landmarker_lite.task"
    }
}
