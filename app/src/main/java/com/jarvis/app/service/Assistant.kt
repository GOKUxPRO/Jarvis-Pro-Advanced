package com.jarvis.app.service

import android.content.Context
import com.jarvis.app.data.LlmClient
import com.jarvis.app.data.Prefs
import org.json.JSONArray
import org.json.JSONObject

/** One brain for chat + voice: offline commands first, then the AI model returns reply + actions. */
object Assistant {
    private val sensitive = setOf("call", "sms", "whatsapp")

    /** history's last item must be the new user message. Blocking, call from a background thread. */
    fun process(ctx: Context, history: List<Pair<String, String>>): String {
        val text = history.lastOrNull()?.second ?: return ""
        Router.handle(ctx, text)?.let { return it }

        val raw = try { LlmClient.chat(ctx, history) } catch (e: Exception) { return "Error: ${e.message}" }
        val (reply, actions) = parse(raw)
        if (actions.length() == 0) return reply

        val needsConfirm = Prefs.get(ctx).askBefore &&
            (0 until actions.length()).any { sensitive.contains(actions.optJSONObject(it)?.optString("type")) }
        if (needsConfirm) {
            Router.setPending {
                val err = Actions.run(ctx, actions)
                if (err.isBlank()) "Kari didhu" else err
            }
            return "$reply (yes / no)"
        }
        val err = Actions.run(ctx, actions)
        return if (err.isBlank()) reply else "$reply\n$err"
    }

    private fun parse(raw: String): Pair<String, JSONArray> {
        val s = raw.indexOf('{')
        val e = raw.lastIndexOf('}')
        if (s >= 0 && e > s) {
            try {
                val o = JSONObject(raw.substring(s, e + 1))
                val actions = o.optJSONArray("actions") ?: JSONArray()
                val reply = o.optString("reply", "").ifBlank { if (actions.length() > 0) "Done" else raw }
                return reply to actions
            } catch (ex: Exception) { /* fall through */ }
        }
        return raw to JSONArray()
    }
}
