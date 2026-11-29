package com.jarvis.app.data

import android.content.Context
import java.io.File

/** SOUL = personality, USER = about you, AGENT = rules, TIPS = app tips. Plain files, work offline. */
object Memory {
    private fun file(ctx: Context, name: String): File {
        val f = File(ctx.filesDir, name)
        if (!f.exists()) f.writeText(default(name))
        return f
    }

    private fun default(name: String) = when (name) {
        "SOUL.md" -> "You are Jarvis, a loyal, smart, witty personal assistant. Reply in the user's language (Gujarati/Hindi/English mix is fine). Keep replies short."
        "AGENT.md" -> "You can open apps, play YouTube, set alarms, call, send WhatsApp messages and control the screen. Always confirm before calling or sending messages."
        else -> ""
    }

    fun read(ctx: Context, name: String): String = file(ctx, name).readText()
    fun write(ctx: Context, name: String, text: String) = file(ctx, name).writeText(text)
    fun remember(ctx: Context, fact: String) = file(ctx, "USER.md").appendText("\n- $fact")

    fun systemPrompt(ctx: Context): String = buildString {
        append("# SOUL\n").append(read(ctx, "SOUL.md"))
        append("\n\n# ABOUT THE USER\n").append(read(ctx, "USER.md"))
        append("\n\n# AGENT RULES\n").append(read(ctx, "AGENT.md"))
        append("\n\n# APP TIPS\n").append(read(ctx, "TIPS.md"))
    }
}
