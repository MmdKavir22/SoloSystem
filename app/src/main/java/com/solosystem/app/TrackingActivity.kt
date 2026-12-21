package com.solosystem.app

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.solosystem.app.data.GameRepository
import com.solosystem.app.profile.UserProfile
import com.solosystem.app.theme.AppThemeTokens
import com.solosystem.app.theme.ThemeCatalog
import com.solosystem.app.theme.ThemeManager
import com.solosystem.app.tracking.CalorieEstimator
import com.solosystem.app.tracking.ExerciseCatalog
import com.solosystem.app.tracking.PoseFrame
import com.solosystem.app.tracking.PoseLandmarkerHelper
import com.solosystem.app.tracking.PoseOverlayView
import com.solosystem.app.tracking.RepEvent
import com.solosystem.app.tracking.SessionLedger
import com.solosystem.app.tracking.TrackingEngine
import com.solosystem.app.tracking.TrackingResult
import com.solosystem.app.tracking.TrackingStatus
import com.solosystem.app.ui.ButtonStyle
import com.solosystem.app.ui.GlassUi
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Live camera workout: CameraX preview + on-device MediaPipe pose -> TrackingEngine -> HUD.
 * Camera frames are never stored or uploaded. Verified reps are written to the daily quest on "finish".
 */
class TrackingActivity : ComponentActivity(), PoseLandmarkerHelper.Listener {

    private lateinit var tokens: AppThemeTokens
    private lateinit var repo: GameRepository
    private lateinit var profile: UserProfile
    private lateinit var engine: TrackingEngine
    private lateinit var helper: PoseLandmarkerHelper

    private lateinit var previewView: PreviewView
    private lateinit var overlay: PoseOverlayView
    private lateinit var repText: TextView
    private lateinit var phaseText: TextView
    private lateinit var statusText: TextView
    private lateinit var feedbackText: TextView
    private lateinit var timerText: TextView
    private lateinit var exerciseRow: LinearLayout
    private lateinit var buttonsBox: LinearLayout

    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val ledger = SessionLedger()

    private var exerciseId = "situp"
    private var cameraProvider: ProcessCameraProvider? = null
    private var cameraRunning = false
    private var useFront = false
    private var modelReady = false
    private var saved = false

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera() else toast("برای شمارش با دوربین، اجازه‌ی دوربین لازم است")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = GameRepository(this)
        repo.checkNewDay()
        profile = UserProfile(this)
        tokens = ThemeCatalog.get(ThemeManager.getThemeId(this))
        ThemeManager.applySystemBars(window, tokens)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val requested = intent.getStringExtra(EXTRA_EXERCISE) ?: "situp"
        exerciseId = if (ExerciseCatalog.isSupported(requested)) requested else "situp"
        engine = TrackingEngine(ExerciseCatalog.get(exerciseId)!!, remainingFor(exerciseId))

        helper = PoseLandmarkerHelper(this, this)
        val err = helper.setup()
        modelReady = err == null

        buildUi()
        if (err != null) {
            feedbackText.text = err
            feedbackText.setTextColor(tokens.warning)
        } else {
            feedbackText.text = engine.config.cameraHintFa
        }
        refreshChips()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = handleBack()
        })
    }

    // ---------- UI ----------

    private fun dp(v: Int) = GlassUi.dp(this, v)

    private fun label(text: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
        }

    private fun scrim(): GradientDrawable = GradientDrawable().apply {
        setColor(Color.parseColor("#B3000000"))
        cornerRadius = dp(16).toFloat()
    }

    private fun buildUi() {
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        previewView = PreviewView(this).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
        overlay = PoseOverlayView(this)
        root.addView(previewView, FrameLayout.LayoutParams(-1, -1))
        root.addView(overlay, FrameLayout.LayoutParams(-1, -1))

        // Top HUD
        val hud = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = scrim()
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        repText = label("0 / 0", 30f, Color.WHITE, true)
        topRow.addView(repText, LinearLayout.LayoutParams(0, -2, 1f))
        timerText = label("00:00", 15f, tokens.textSecondary)
        topRow.addView(timerText)
        hud.addView(topRow)
        phaseText = label("", 13f, tokens.accentPrimary, true)
        statusText = label("", 12f, tokens.textSecondary)
        feedbackText = label("", 14.5f, Color.WHITE, true).apply { setPadding(0, dp(6), 0, 0) }
        hud.addView(phaseText)
        hud.addView(statusText)
        hud.addView(feedbackText)
        root.addView(
            hud,
            FrameLayout.LayoutParams(-1, -2, Gravity.TOP).apply {
                setMargins(dp(12), dp(40), dp(12), 0)
            }
        )

        // Bottom controls
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = scrim()
            setPadding(dp(10), dp(10), dp(10), dp(10))
        }
        exerciseRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        bottom.addView(exerciseRow)
        buttonsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        bottom.addView(buttonsBox)
        root.addView(
            bottom,
            FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { setMargins(dp(12), 0, dp(12), dp(20)) }
        )
        setContentView(root)
        refreshButtons()
        updateHud(null)
    }

    private fun rowParams() = LinearLayout.LayoutParams(0, -2, 1f).apply {
        marginStart = dp(3); marginEnd = dp(3)
    }

    private fun refreshChips() {
        exerciseRow.removeAllViews()
        for (id in ExerciseCatalog.supportedIds) {
            val cfg = ExerciseCatalog.get(id) ?: continue
            exerciseRow.addView(
                GlassUi.glassButton(
                    this, tokens, cfg.titleFa,
                    if (id == exerciseId) ButtonStyle.PRIMARY else ButtonStyle.SECONDARY,
                    minHeightDp = 38
                ) { selectExercise(id) },
                rowParams()
            )
        }
    }

    private fun refreshButtons() {
        buttonsBox.removeAllViews()
        fun row(vararg b: View): LinearLayout {
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(0, dp(6), 0, 0)
            }
            b.forEach { r.addView(it, rowParams()) }
            return r
        }
        val startStop = GlassUi.glassButton(
            this, tokens, if (cameraRunning) "توقف دوربین" else "شروع دوربین",
            if (cameraRunning) ButtonStyle.SECONDARY else ButtonStyle.SUCCESS, minHeightDp = 42
        ) { if (cameraRunning) stopCamera() else requestCamera() }
        val pause = GlassUi.glassButton(
            this, tokens, if (engine.paused) "ادامه" else "مکث",
            ButtonStyle.SECONDARY, minHeightDp = 42
        ) { togglePause() }
        val reset = GlassUi.glassButton(this, tokens, "ریست", ButtonStyle.SECONDARY, minHeightDp = 42) {
            engine.reset(SystemClock.uptimeMillis())
            saved = false
            updateHud(null)
        }
        val finish = GlassUi.glassButton(this, tokens, "پایان و ذخیره", ButtonStyle.PRIMARY, minHeightDp = 42) {
            finishAndSave()
        }
        val skeleton = GlassUi.glassButton(
            this, tokens, if (overlay.skeletonVisible) "اسکلت: روشن" else "اسکلت: خاموش",
            ButtonStyle.SECONDARY, minHeightDp = 38
        ) {
            overlay.skeletonVisible = !overlay.skeletonVisible
            refreshButtons()
        }
        val flip = GlassUi.glassButton(
            this, tokens, if (useFront) "دوربین: جلو" else "دوربین: عقب",
            ButtonStyle.SECONDARY, minHeightDp = 38
        ) {
            useFront = !useFront
            if (cameraRunning) startCamera()
            refreshButtons()
        }
        buttonsBox.addView(row(startStop, pause))
        buttonsBox.addView(row(reset, finish))
        buttonsBox.addView(row(skeleton, flip))
    }

    private fun updateHud(r: TrackingResult?) {
        val reps = r?.repetitions ?: engine.repetitions
        repText.text = "$reps / ${engine.target}"
        phaseText.text = r?.phaseFa ?: ""
        timerText.text = r?.let { String.format("%02d:%02d", it.sessionDurationSeconds / 60, it.sessionDurationSeconds % 60) } ?: "00:00"
        if (r != null) {
            statusText.text = when (r.trackingStatus) {
                TrackingStatus.VALID -> "ردیابی بدن: فعال"
                TrackingStatus.SEARCHING -> "ردیابی بدن: در حال جستجو"
                TrackingStatus.PAUSED -> "ردیابی بدن: متوقف"
                else -> "ردیابی بدن: ناپایدار"
            }
            statusText.setTextColor(if (r.trackingStatus == TrackingStatus.VALID) tokens.success else tokens.warning)
            feedbackText.text = r.feedbackFa
            feedbackText.setTextColor(
                if (r.trackingStatus == TrackingStatus.VALID) Color.WHITE else tokens.warning
            )
        }
    }

    // ---------- Exercise / session logic ----------

    private fun remainingFor(id: String): Int {
        val q = repo.quests().firstOrNull { it.key == id } ?: return 20
        return (q.target - repo.questProgress(id)).toInt().coerceAtLeast(1)
    }

    private fun selectExercise(id: String) {
        if (id == exerciseId) return
        val cfg = ExerciseCatalog.get(id) ?: run { toast(ExerciseCatalog.UNSUPPORTED_FA); return }
        exerciseId = id
        saved = false
        engine.switchExercise(cfg, remainingFor(id), SystemClock.uptimeMillis())
        refreshChips()
        updateHud(null)
        feedbackText.text = cfg.cameraHintFa
        feedbackText.setTextColor(Color.WHITE)
    }

    private fun togglePause() {
        if (!cameraRunning) return
        val now = SystemClock.uptimeMillis()
        if (engine.paused) engine.resume(now) else engine.pause(now)
        refreshButtons()
        updateHud(null)
    }

    private fun finishAndSave() {
        val now = SystemClock.uptimeMillis()
        val s = engine.finish(now)
        if (s.repetitions == 0) {
            toast("هنوز تکراری ثبت نشده است")
            return
        }
        // Reps are only written once per session, even if this is pressed again.
        if (ledger.tryRecord(s.sessionId) && !saved) {
            val quest = repo.quests().firstOrNull { it.key == s.exerciseId }
            if (quest != null) repo.addProgress(quest, s.repetitions.toFloat())
            saved = true
        }
        val weight = if (profile.hasBody()) profile.weightKg else 70f
        val kcal = CalorieEstimator.estimateKcal(engine.config.met, weight, s.durationSeconds)
        val mm = s.durationSeconds / 60
        val ss = s.durationSeconds % 60
        AlertDialog.Builder(this)
            .setTitle("تمرین ذخیره شد")
            .setMessage(
                "${engine.config.titleFa}: ${s.repetitions} تکرار\n" +
                    "مدت: ${String.format("%02d:%02d", mm, ss)}\n" +
                    "انرژی مصرفی تقریبی: حدود $kcal کیلوکالری (فقط یک تخمین است)"
            )
            .setCancelable(false)
            .setPositiveButton("باشه") { _, _ -> finish() }
            .show()
    }

    private fun handleBack() {
        if (engine.repetitions > 0 && !saved) {
            AlertDialog.Builder(this)
                .setTitle("خروج")
                .setMessage("${engine.repetitions} تکرار ثبت شده و هنوز ذخیره نشده است.")
                .setPositiveButton("ذخیره و خروج") { _, _ -> finishAndSave() }
                .setNegativeButton("خروج بدون ذخیره") { _, _ -> finish() }
                .setNeutralButton("ادامه", null)
                .show()
        } else {
            finish()
        }
    }

    // ---------- Camera ----------

    private fun requestCamera() {
        if (!modelReady) {
            toast("مدل تشخیص بدن در دسترس نیست")
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            try {
                val provider = future.get()
                cameraProvider = provider
                val preview = Preview.Builder()
                    .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                    .build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val analysis = ImageAnalysis.Builder()
                    .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                    .also { it.setAnalyzer(analysisExecutor) { proxy -> helper.detect(proxy) } }
                val selector = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                provider.unbindAll()
                provider.bindToLifecycle(this, selector, preview, analysis)
                overlay.mirror = useFront
                cameraRunning = true
                if (engine.paused) engine.resume(SystemClock.uptimeMillis())
                refreshButtons()
            } catch (e: Exception) {
                cameraRunning = false
                toast("باز کردن دوربین ناموفق بود: ${e.message}")
                refreshButtons()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun stopCamera() {
        cameraProvider?.unbindAll()
        cameraRunning = false
        engine.pause(SystemClock.uptimeMillis())
        overlay.clear()
        refreshButtons()
        updateHud(null)
    }

    // ---------- Pose callbacks (background thread -> main thread) ----------

    override fun onPose(frame: PoseFrame?, imageWidth: Int, imageHeight: Int) {
        main.post { handlePose(frame, imageWidth, imageHeight) }
    }

    override fun onError(message: String) {
        main.post { feedbackText.text = "خطا: $message" }
    }

    private fun handlePose(frame: PoseFrame?, w: Int, h: Int) {
        if (!cameraRunning || isFinishing) return
        overlay.setPose(frame, w, h)
        val result = engine.processFrame(frame, SystemClock.uptimeMillis())
        updateHud(result)
        if (result.event == RepEvent.REP_COUNTED) {
            repText.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    // ---------- Lifecycle ----------

    override fun onPause() {
        if (cameraRunning) engine.pause(SystemClock.uptimeMillis())
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (cameraRunning) refreshButtons()
    }

    override fun onDestroy() {
        cameraProvider?.unbindAll()
        helper.close()
        analysisExecutor.shutdown()
        super.onDestroy()
    }

    private fun toast(msg: String) = android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_LONG).show()

    companion object {
        const val EXTRA_EXERCISE = "exercise"

        fun intent(context: android.content.Context, exerciseId: String): Intent =
            Intent(context, TrackingActivity::class.java).putExtra(EXTRA_EXERCISE, exerciseId)
    }
}
