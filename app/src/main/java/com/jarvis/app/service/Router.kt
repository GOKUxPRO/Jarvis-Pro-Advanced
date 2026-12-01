package com.jarvis.app.service

import android.content.Context
import android.telephony.SmsManager
import com.jarvis.app.data.Memory
import com.jarvis.app.data.Prefs

/** Fast offline commands + yes/no confirmation. Anything else goes to the AI (Assistant). */
object Router {
    @Volatile private var pending: (() -> String)? = null

    fun setPending(action: () -> String) { pending = action }

    fun confirm(ctx: Context, what: String, action: () -> String): String {
        if (!Prefs.get(ctx).askBefore) return action()
        pending = action
        return "$what (yes / no)"
    }

    fun handle(ctx: Context, raw: String): String? {
        val t = raw.trim()
        val l = t.lowercase()
        val acc = JarvisAccessibilityService.instance

        pending?.let { p ->
            pending = null
            if (l in setOf("yes", "y", "yeah", "haa", "ha", "han", "haan", "ok", "okay", "kar do", "kari de")) return p()
            if (l in setOf("no", "n", "na", "nahi", "nahin", "cancel")) return "Cancel karyu"
        }

        Regex("^(remember|yaad rakh)[: ]+(.+)", RegexOption.IGNORE_CASE).find(t)?.let {
            Memory.remember(ctx, it.groupValues[2]); return "Yaad rakhi lidhu"
        }
        Regex("^open\\s+(.+?)\\s+and\\s+play\\s+(.+)", RegexOption.IGNORE_CASE).find(t)?.let {
            Actions.youtubePlay(ctx, it.groupValues[2].removeSuffix(" song").trim().ifBlank { it.groupValues[2] }, it.groupValues[1])
            return "YouTube par ${it.groupValues[2]} chalu karu chu"
        }
        Regex("^(open|kholo|khol)\\s+((?:(?!\\band\\b).)+)$", RegexOption.IGNORE_CASE).find(t)?.let {
            return if (Actions.openApp(ctx, it.groupValues[2])) "Opening ${it.groupValues[2]}" else "App na malyo: ${it.groupValues[2]}"
        }
        Regex("^(play|song)\\s+(.+)", RegexOption.IGNORE_CASE).find(t)?.let {
            Actions.youtubePlay(ctx, it.groupValues[2])
            return "YouTube par ${it.groupValues[2]} chalu karu chu"
        }
        Regex("^alarm\\s+(\\d{1,2})[:. ](\\d{2})$", RegexOption.IGNORE_CASE).find(t)?.let {
            Actions.alarm(ctx, it.groupValues[1].toInt(), it.groupValues[2].toInt(), "")
            return "Alarm set: ${it.groupValues[1]}:${it.groupValues[2]}"
        }
        Regex("^call\\s+(\\+?[0-9 ]{5,15})$", RegexOption.IGNORE_CASE).find(t)?.let {
            val num = it.groupValues[1].replace(" ", "")
            return confirm(ctx, "Call $num") { Actions.call(ctx, num); "Calling $num" }
        }
        if (l == "busy reply" || l == "busy chu") {
            val n = Prefs.get(ctx).lastCaller
            if (n.isBlank()) return "Last caller nathi"
            return confirm(ctx, "$n ne SMS: Hu abhi busy chu") {
                try {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault().sendTextMessage(n, null, "Hu abhi busy chu, pachhi call karish.", null, null)
                    "SMS moklyo: $n"
                } catch (e: Exception) { "SMS fail: ${e.message}" }
            }
        }

        val needAcc = "Settings ma Phone control (Accessibility) ON karo."
        if (l == "back") return if (acc?.back() == true) "Back" else needAcc
        if (l == "home") return if (acc?.home() == true) "Home" else needAcc
        if (l == "screenshot") { if (acc == null) return needAcc; acc.screenshot { }; return "Screenshot lidho" }
        return null
    }
}
