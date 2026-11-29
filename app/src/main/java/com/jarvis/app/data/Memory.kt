package com.jarvis.app.data

import android.content.Context
import java.io.File

/** SOUL.md = personality, USER.md = facts about you, AGENT.md = rules/skills. Works fully offline. */
object Memory {
    private fun file(ctx: Context, name: String): File {
        val f = File(ctx.filesDir, name)
        if (!f.exists()) f.writeText(default(name))
        return f
    }

    private fun default(name: String) = when (name) {
        "SOUL.md" -> "# SOUL\nYou are Jarvis, a loyal, smart, witty personal assistant. Reply in the user's language (Gujarati/Hindi/English mix is fine). Keep replies short."
        "USER.md" -> "# USER\n"
        else -> "# AGENT\nYou can open apps, play YouTube, set alarms, call, send WhatsApp messages and control the screen. Always confirm before calling or sending messages."
    }

    fun read(ctx: Context, name: String): String = file(ctx, name).readText()
    fun write(ctx: Context, name: String, text: String) = file(ctx, name).writeText(text)
    fun remember(ctx: Context, fact: String) = file(ctx, "USER.md").appendText("\n- $fact")

    fun systemPrompt(ctx: Context): String =
        listOf("SOUL.md", "USER.md", "AGENT.md").joinToString("\n\n") { read(ctx, it) }
}
