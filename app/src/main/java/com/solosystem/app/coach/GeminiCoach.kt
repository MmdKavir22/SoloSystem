package com.solosystem.app.coach

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class ChatMsg(val fromUser: Boolean, val text: String)

/** Stores Worker URL / app token / model name and the chat history (local only). */
class CoachConfig(context: Context) {
    private val prefs = context.getSharedPreferences("coach_cfg", Context.MODE_PRIVATE)

    var workerUrl: String
        get() = prefs.getString("url", "") ?: ""
        set(v) { prefs.edit().putString("url", v.trim()).apply() }

    var token: String
        get() = prefs.getString("token", "") ?: ""
        set(v) { prefs.edit().putString("token", v.trim()).apply() }

    var model: String
        get() = prefs.getString("model", "gemini-2.5-flash") ?: "gemini-2.5-flash"
        set(v) { prefs.edit().putString("model", v.trim().ifEmpty { "gemini-2.5-flash" }).apply() }

    fun saved(key: String): String = prefs.getString("saved_$key", "") ?: ""
    fun save(key: String, value: String) { prefs.edit().putString("saved_$key", value).apply() }

    fun isReady(): Boolean = workerUrl.startsWith("http") && token.isNotBlank()

    fun loadMessages(): MutableList<ChatMsg> {
        val out = mutableListOf<ChatMsg>()
        try {
            val arr = JSONArray(prefs.getString("history", "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(ChatMsg(o.getBoolean("u"), o.getString("t")))
            }
        } catch (_: Exception) {
        }
        return out
    }

    fun saveMessages(list: List<ChatMsg>) {
        val arr = JSONArray()
        for (m in list.takeLast(30)) arr.put(JSONObject().put("u", m.fromUser).put("t", m.text))
        prefs.edit().putString("history", arr.toString()).apply()
    }
}

object GeminiClient {
    private val main = Handler(Looper.getMainLooper())

    /** onDone(text, error): exactly one of them is non-null. Always called on the main thread. */
    fun ask(
        cfg: CoachConfig,
        systemPrompt: String,
        history: List<ChatMsg>,
        onDone: (String?, String?) -> Unit
    ) {
        val url = cfg.workerUrl.trimEnd('/') + "/v1beta/models/" + cfg.model + ":generateContent"
        val token = cfg.token
        thread {
            var text: String? = null
            var error: String? = null
            try {
                // Gemini wants alternating roles: merge consecutive messages of the same role.
                val contents = JSONArray()
                var lastRole = ""
                var buffer = StringBuilder()
                fun flush() {
                    if (lastRole.isNotEmpty()) {
                        contents.put(
                            JSONObject().put("role", lastRole).put(
                                "parts", JSONArray().put(JSONObject().put("text", buffer.toString()))
                            )
                        )
                    }
                }
                for (m in history.takeLast(14)) {
                    val role = if (m.fromUser) "user" else "model"
                    if (role != lastRole) {
                        flush()
                        buffer = StringBuilder()
                        lastRole = role
                    } else buffer.append("\n")
                    buffer.append(m.text)
                }
                flush()

                val body = JSONObject()
                    .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
                    .put("contents", contents)
                    .put("generationConfig", JSONObject().put("temperature", 0.7).put("maxOutputTokens", 2048))

                val conn = URL(url).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 20000
                conn.readTimeout = 60000
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("x-app-token", token)
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

                val code = conn.responseCode
                val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.readText() ?: ""

                if (code !in 200..299) {
                    val msg = try {
                        JSONObject(raw).getJSONObject("error").getString("message")
                    } catch (_: Exception) {
                        raw
                    }
                    error = when (code) {
                        403 -> "توکن برنامه اشتباهه یا ورکر دسترسی رو رد کرد (403)"
                        429 -> "سقف درخواست پر شده، چند لحظه بعد دوباره امتحان کن (429)"
                        else -> "خطا $code: ${msg.take(220)}"
                    }
                } else {
                    val json = JSONObject(raw)
                    val cands = json.optJSONArray("candidates")
                    if (cands == null || cands.length() == 0) {
                        val block = json.optJSONObject("promptFeedback")?.optString("blockReason")
                        error = if (!block.isNullOrEmpty()) "درخواست توسط Gemini مسدود شد ($block)" else "پاسخی دریافت نشد"
                    } else {
                        val parts = cands.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts")
                        val sb = StringBuilder()
                        if (parts != null) {
                            for (i in 0 until parts.length()) sb.append(parts.getJSONObject(i).optString("text"))
                        }
                        if (sb.isBlank()) error = "پاسخ خالی بود، دوباره بپرس" else text = sb.toString().trim()
                    }
                }
            } catch (e: Exception) {
                error = "اتصال به ورکر برقرار نشد: ${e.message ?: e.javaClass.simpleName}"
            }
            main.post { onDone(text, error) }
        }
    }
}
