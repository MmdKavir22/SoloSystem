package com.solosystem.app.data

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Quest(
    val key: String,
    val title: String,
    val unit: String,
    val target: Float,
    val step: Float
)

data class AttributeItem(
    val key: String,
    val code: String,
    val titleFa: String
)

data class CompletionResult(
    val completedNow: Boolean,
    val leveledUp: Boolean,
    val newLevel: Int,
    val rewardXp: Int
)

/**
 * Preserves all original SharedPreferences ("solo") keys, formulas, and daily reset behavior
 * so existing player progress is never lost or altered across updates or theme changes.
 */
class GameRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("solo", Context.MODE_PRIVATE)

    val attributes: List<AttributeItem> = listOf(
        AttributeItem("str", "STR", "قدرت"),
        AttributeItem("agi", "AGI", "چابکی"),
        AttributeItem("vit", "VIT", "جان"),
        AttributeItem("end", "END", "استقامت")
    )

    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun level(): Int = prefs.getInt("level", 1)
    fun xp(): Int = prefs.getInt("xp", 0)
    fun xpNeeded(l: Int = level()): Int = 100 * l
    fun points(): Int = prefs.getInt("points", 0)
    fun streak(): Int = prefs.getInt("streak", 0)
    fun totalCompleted(): Int = prefs.getInt("total", 0)
    fun isDone(): Boolean = prefs.getBoolean("done", false)
    fun hasPenalty(): Boolean = prefs.getBoolean("penalty", false)
    fun dailyRewardXp(): Int = 50 + level() * 10

    fun statValue(key: String): Int = prefs.getInt(key, 10)
    fun questProgress(key: String): Float = prefs.getFloat("p_$key", 0f)

    fun rank(): String {
        val l = level()
        return when {
            l < 5 -> "E"
            l < 10 -> "D"
            l < 20 -> "C"
            l < 30 -> "B"
            l < 45 -> "A"
            else -> "S"
        }
    }

    fun quests(): List<Quest> {
        val l = level()
        val reps = minOf(100, 10 + l * 3).toFloat()
        val km = minOf(10f, Math.round((1f + l * 0.3f) * 2) / 2f)
        return listOf(
            Quest("pushup", "شنا", "بار", reps, 5f),
            Quest("situp", "دراز و نشست", "بار", reps, 5f),
            Quest("squat", "اسکات", "بار", reps, 5f),
            Quest("run", "دویدن", "کیلومتر", km, 0.5f)
        )
    }

    fun checkNewDay() {
        val t = today()
        val last = prefs.getString("date", "") ?: ""
        if (last == t) return
        val editor = prefs.edit()
        var penalty = false
        if (last.isNotEmpty() && !isDone()) {
            penalty = true
            editor.putInt("xp", maxOf(0, xp() - 30))
            editor.putInt("streak", 0)
        }
        for (k in listOf("pushup", "situp", "squat", "run")) {
            editor.putFloat("p_$k", 0f)
        }
        editor.putBoolean("done", false)
        editor.putBoolean("penalty", penalty)
        editor.putString("date", t)
        editor.apply()
    }

    fun addProgress(quest: Quest, amount: Float): CompletionResult? {
        if (isDone()) return null
        val cur = questProgress(quest.key)
        prefs.edit().putFloat("p_${quest.key}", minOf(quest.target, cur + amount)).apply()
        return checkCompletion()
    }

    private fun checkCompletion(): CompletionResult? {
        if (isDone()) return null
        val allDone = quests().all { questProgress(it.key) >= it.target }
        if (!allDone) return null

        val reward = dailyRewardXp()
        val editor = prefs.edit()
        editor.putBoolean("done", true)
        editor.putInt("streak", streak() + 1)
        editor.putInt("total", totalCompleted() + 1)

        var x = xp() + reward
        var l = level()
        var p = points()
        var leveled = false
        while (x >= xpNeeded(l)) {
            x -= xpNeeded(l)
            l++
            p += 3
            leveled = true
        }
        editor.putInt("xp", x).putInt("level", l).putInt("points", p).apply()
        return CompletionResult(
            completedNow = true,
            leveledUp = leveled,
            newLevel = l,
            rewardXp = reward
        )
    }

    fun addStat(key: String): Boolean {
        if (points() <= 0) return false
        prefs.edit()
            .putInt(key, statValue(key) + 1)
            .putInt("points", points() - 1)
            .apply()
        return true
    }

    companion object {
        fun formatNumber(v: Float): String =
            if (v % 1f == 0f) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
    }
}
