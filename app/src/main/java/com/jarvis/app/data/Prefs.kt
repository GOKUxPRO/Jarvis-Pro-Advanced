package com.jarvis.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject

data class AiModel(
    val id: String,
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val model: String
)

object Presets {
    val list = listOf(
        Triple("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
        Triple("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
        Triple("Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
        Triple("Claude", "https://api.anthropic.com/v1", "claude-sonnet-5-5"),
        Triple("Ollama", "http://127.0.0.1:11434/v1", "llama3.2"),
        Triple("LM Studio", "http://127.0.0.1:1234/v1", "local-model")
    )
}

/** All settings + API keys are stored encrypted and survive app restarts. */
class Prefs private constructor(ctx: Context) {
    private val sp: SharedPreferences = EncryptedSharedPreferences.create(
        ctx.applicationContext, "jarvis_secure",
        MasterKey.Builder(ctx.applicationContext).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun models(): List<AiModel> {
        val arr = JSONArray(sp.getString("models", "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            AiModel(o.getString("id"), o.getString("name"), o.getString("baseUrl"),
                o.getString("apiKey"), o.getString("model"))
        }
    }

    fun saveModels(list: List<AiModel>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("baseUrl", it.baseUrl)
                .put("apiKey", it.apiKey).put("model", it.model))
        }
        sp.edit().putString("models", arr.toString()).apply()
    }

    var primaryId: String
        get() = sp.getString("primary", "") ?: ""
        set(v) = sp.edit().putString("primary", v).apply()

    var backupId: String
        get() = sp.getString("backup", "") ?: ""
        set(v) = sp.edit().putString("backup", v).apply()

    var useEleven: Boolean
        get() = sp.getBoolean("useEleven", false)
        set(v) = sp.edit().putBoolean("useEleven", v).apply()

    var elevenKey: String
        get() = sp.getString("elevenKey", "") ?: ""
        set(v) = sp.edit().putString("elevenKey", v).apply()

    var elevenVoiceId: String
        get() = sp.getString("elevenVoice", "") ?: ""
        set(v) = sp.edit().putString("elevenVoice", v).apply()

    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(v) = sp.edit().putBoolean("onboarded", v).apply()

    var useBackup: Boolean
        get() = sp.getBoolean("useBackup", true)
        set(v) = sp.edit().putBoolean("useBackup", v).apply()

    var askBefore: Boolean
        get() = sp.getBoolean("askBefore", true)
        set(v) = sp.edit().putBoolean("askBefore", v).apply()

    var listen: Boolean
        get() = sp.getBoolean("listen", false)
        set(v) = sp.edit().putBoolean("listen", v).apply()

    var autoStart: Boolean
        get() = sp.getBoolean("autoStart", false)
        set(v) = sp.edit().putBoolean("autoStart", v).apply()

    var speed: Float
        get() = sp.getFloat("speed", 1f)
        set(v) = sp.edit().putFloat("speed", v).apply()

    fun upsertModel(m: AiModel) {
        val l = models().toMutableList()
        val i = l.indexOfFirst { it.id == m.id }
        if (i >= 0) l[i] = m else l.add(m)
        saveModels(l)
        if (primaryId.isBlank() || l.none { it.id == primaryId }) primaryId = m.id
    }

    fun deleteModel(id: String) {
        val l = models().filter { it.id != id }
        saveModels(l)
        if (primaryId == id) primaryId = l.firstOrNull()?.id ?: ""
    }

    var speakReplies: Boolean
        get() = sp.getBoolean("speakReplies", false)
        set(v) = sp.edit().putBoolean("speakReplies", v).apply()

    var keepListening: Boolean
        get() = sp.getBoolean("keepListening", true)
        set(v) = sp.edit().putBoolean("keepListening", v).apply()

    var voiceLang: String
        get() = sp.getString("voiceLang", "en-IN") ?: "en-IN"
        set(v) = sp.edit().putString("voiceLang", v).apply()

    var wakeReply: String
        get() = sp.getString("wakeReply", "Yes, shu kaam che?") ?: ""
        set(v) = sp.edit().putString("wakeReply", v).apply()

    var wakeEngine: String
        get() = sp.getString("wakeEngine", "google") ?: "google"
        set(v) = sp.edit().putString("wakeEngine", v).apply()

    var muteBeep: Boolean
        get() = sp.getBoolean("muteBeep", false)
        set(v) = sp.edit().putBoolean("muteBeep", v).apply()

    var ytApp: String
        get() = sp.getString("ytApp", "") ?: ""
        set(v) = sp.edit().putString("ytApp", v).apply()

    var lastCaller: String
        get() = sp.getString("lastCaller", "") ?: ""
        set(v) = sp.edit().putString("lastCaller", v).apply()

    companion object {
        @Volatile private var inst: Prefs? = null
        fun get(ctx: Context): Prefs =
            inst ?: synchronized(this) { inst ?: Prefs(ctx).also { inst = it } }
    }
}
