package com.jarvis.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Chat history saved on the phone (survives restarts). Shared by chat screen and voice mode. */
object ChatStore {
    private fun file(ctx: Context) = File(ctx.filesDir, "chat.json")

    @Synchronized
    fun load(ctx: Context): List<Pair<String, String>> = try {
        val arr = JSONArray(file(ctx).takeIf { it.exists() }?.readText() ?: "[]")
        (0 until arr.length()).map { arr.getJSONObject(it).let { o -> o.getString("r") to o.getString("t") } }
    } catch (e: Exception) { emptyList() }

    @Synchronized
    fun append(ctx: Context, role: String, text: String) {
        val list = (load(ctx) + (role to text)).takeLast(300)
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("r", it.first).put("t", it.second)) }
        file(ctx).writeText(arr.toString())
    }

    @Synchronized
    fun clear(ctx: Context) { file(ctx).delete() }
}
