package com.jarvis.app.data

import android.content.Context
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Works with any OpenAI-compatible API (OpenAI, DeepSeek, Groq, custom base URL). */
object LlmClient {
    val http: OkHttpClient = OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS).build()

    /** Tries Primary first; if it fails, uses Backup automatically. */
    fun chat(ctx: Context, history: List<Pair<String, String>>): String {
        val prefs = Prefs.get(ctx)
        val all = prefs.models()
        val primary = all.find { it.id == prefs.primaryId } ?: all.firstOrNull()
        val order = if (primary == null) emptyList()
        else listOf(primary) + (if (prefs.useBackup) all.filter { it.id != primary.id } else emptyList())
        if (order.isEmpty()) return "Pehla Models tab ma AI model add karo ane Primary set karo."
        var last: Exception? = null
        for (m in order) {
            try { return call(m, ctx, history) } catch (e: Exception) { last = e }
        }
        throw last ?: IOException("Failed")
    }

    private fun call(m: AiModel, ctx: Context, history: List<Pair<String, String>>): String {
        val msgs = JSONArray()
        msgs.put(JSONObject().put("role", "system").put("content", Memory.systemPrompt(ctx)))
        history.takeLast(20).forEach {
            msgs.put(JSONObject().put("role", it.first).put("content", it.second))
        }
        val body = JSONObject().put("model", m.model).put("messages", msgs).toString()
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url(m.baseUrl.trimEnd('/') + "/chat/completions")
            .apply { if (m.apiKey.isNotBlank()) header("Authorization", "Bearer ${m.apiKey}") }
            .post(body).build()
        http.newCall(req).execute().use { r ->
            val s = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw IOException("${m.name}: HTTP ${r.code} ${s.take(150)}")
            return JSONObject(s).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content").trim()
        }
    }
}
