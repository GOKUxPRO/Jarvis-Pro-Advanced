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
        Triple("Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile")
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

    var lastCaller: String
        get() = sp.getString("lastCaller", "") ?: ""
        set(v) = sp.edit().putString("lastCaller", v).apply()

    companion object {
        @Volatile private var inst: Prefs? = null
        fun get(ctx: Context): Prefs =
            inst ?: synchronized(this) { inst ?: Prefs(ctx).also { inst = it } }
    }
}
