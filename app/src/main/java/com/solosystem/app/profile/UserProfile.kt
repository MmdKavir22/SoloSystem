package com.solosystem.app.profile

import android.content.Context
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/** Player body profile + simple nutrition math (Mifflin-St Jeor). Stored locally only. */
class UserProfile(context: Context) {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)

    var onboarded: Boolean
        get() = prefs.getBoolean("onboarded", false)
        set(v) { prefs.edit().putBoolean("onboarded", v).apply() }
    var name: String
        get() = prefs.getString("name", "") ?: ""
        set(v) { prefs.edit().putString("name", v).apply() }
    var gender: String // m / f
        get() = prefs.getString("gender", "m") ?: "m"
        set(v) { prefs.edit().putString("gender", v).apply() }
    var age: Int
        get() = prefs.getInt("age", 0)
        set(v) { prefs.edit().putInt("age", v).apply() }
    var heightCm: Float
        get() = prefs.getFloat("height", 0f)
        set(v) { prefs.edit().putFloat("height", v).apply() }
    var weightKg: Float
        get() = prefs.getFloat("weight", 0f)
        set(v) { prefs.edit().putFloat("weight", v).apply() }
    var activity: String // low / mid / high
        get() = prefs.getString("activity", "mid") ?: "mid"
        set(v) { prefs.edit().putString("activity", v).apply() }
    var goal: String // lose / keep / gain
        get() = prefs.getString("goal", "keep") ?: "keep"
        set(v) { prefs.edit().putString("goal", v).apply() }
    var place: String // home / outdoor / gym
        get() = prefs.getString("place", "home") ?: "home"
        set(v) { prefs.edit().putString("place", v).apply() }

    fun hasBody(): Boolean = heightCm > 0f && weightKg > 0f && age > 0

    fun bmi(): Float {
        val m = heightCm / 100f
        return if (m <= 0f) 0f else weightKg / (m * m)
    }

    fun bmiLabel(): String {
        val b = bmi()
        return when {
            b < 18.5f -> "کم‌وزن"
            b < 25f -> "نرمال"
            b < 30f -> "اضافه‌وزن"
            else -> "چاقی"
        }
    }

    fun idealRangeKg(): Pair<Int, Int> {
        val m = heightCm / 100f
        return Pair((18.5f * m * m).roundToInt(), (24.9f * m * m).roundToInt())
    }

    fun bmr(): Int {
        val base = 10f * weightKg + 6.25f * heightCm - 5f * age
        return (base + if (gender == "m") 5f else -161f).roundToInt()
    }

    fun tdee(): Int {
        val factor = when (activity) {
            "low" -> 1.375f
            "high" -> 1.725f
            else -> 1.55f
        }
        return (bmr() * factor).roundToInt()
    }

    fun targetCalories(): Int {
        val t = tdee()
        if (age < 18) return t // no deficit for teenagers
        val raw = when (goal) {
            "lose" -> t - 450
            "gain" -> t + 350
            else -> t
        }
        return max(raw, if (gender == "f") 1200 else 1500)
    }

    fun proteinGrams(): Int = (weightKg * if (goal == "keep") 1.4f else 1.8f).roundToInt()

    fun waterLiters(): String = String.format(Locale.US, "%.1f", weightKg * 0.035f)

    fun genderFa() = if (gender == "m") "مرد" else "زن"
    fun activityFa() = when (activity) { "low" -> "کم‌تحرک"; "high" -> "فعال"; else -> "متوسط" }
    fun goalFa() = when (goal) { "lose" -> "کاهش وزن"; "gain" -> "افزایش وزن و عضله"; else -> "حفظ وزن" }
    fun placeFa() = when (place) { "outdoor" -> "بیرون (فضای باز)"; "gym" -> "باشگاه"; else -> "خانه (بدون وسیله)" }

    fun num(v: Float): String = if (v % 1f == 0f) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

    /** One-line description of the player used inside AI prompts. */
    fun summary(): String {
        if (!hasBody()) return "مشخصات بدنی هنوز وارد نشده."
        return "نام: ${name.ifBlank { "بازیکن" }}، جنسیت: ${genderFa()}، سن: $age، قد: ${num(heightCm)} سانتی‌متر، " +
            "وزن: ${num(weightKg)} کیلوگرم، BMI: ${String.format(Locale.US, "%.1f", bmi())} (${bmiLabel()})، " +
            "سطح فعالیت: ${activityFa()}، هدف: ${goalFa()}، کالری هدف روزانه: ${targetCalories()}، " +
            "محل تمرین ترجیحی: ${placeFa()}."
    }
}
