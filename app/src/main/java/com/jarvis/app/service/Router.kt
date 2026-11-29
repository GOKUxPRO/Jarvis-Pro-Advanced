package com.jarvis.app.service

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.telephony.SmsManager
import com.jarvis.app.data.Memory
import com.jarvis.app.data.Prefs
import com.jarvis.app.util.Perms
import java.net.URLEncoder

/** Offline command router. Returns a reply if the text was a device command, else null (-> AI model). */
object Router {
    @Volatile private var pending: (() -> String)? = null

    private fun launch(ctx: Context, i: Intent) = ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    private fun confirm(ctx: Context, what: String, action: () -> String): String {
        if (!Prefs.get(ctx).askBefore) return action()
        pending = action
        return "$what — karu? (yes / no)"
    }

    fun handle(ctx: Context, raw: String): String? {
        val t = raw.trim()
        val l = t.lowercase()
        val acc = JarvisAccessibilityService.instance

        pending?.let { p ->
            pending = null
            if (l in setOf("yes", "y", "haa", "ha", "han", "ok", "okay", "kar do", "kari de")) return p()
            if (l in setOf("no", "n", "na", "nahi", "cancel")) return "Cancel karyu"
        }

        Regex("^(remember|yaad rakh)[: ]+(.+)", RegexOption.IGNORE_CASE).find(t)?.let {
            Memory.remember(ctx, it.groupValues[2]); return "Yaad rakhi lidhu ✅"
        }
        Regex("^(open|kholo|khol)\\s+(.+)", RegexOption.IGNORE_CASE).find(t)?.let {
            return if (openApp(ctx, it.groupValues[2])) "Opening ${it.groupValues[2]}" else "App na malyo"
        }
        Regex("^(play|song)\\s+(.+)", RegexOption.IGNORE_CASE).find(t)?.let {
            val q = URLEncoder.encode(it.groupValues[2], "UTF-8")
            launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$q")))
            return "YouTube par ${it.groupValues[2]} search karyu"
        }
        Regex("^alarm\\s+(\\d{1,2})[:. ](\\d{2})", RegexOption.IGNORE_CASE).find(t)?.let {
            launch(ctx, Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, it.groupValues[1].toInt())
                .putExtra(AlarmClock.EXTRA_MINUTES, it.groupValues[2].toInt())
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true))
            return "Alarm set: ${it.groupValues[1]}:${it.groupValues[2]}"
        }
        Regex("^call\\s+(\\+?[0-9 ]{5,15})", RegexOption.IGNORE_CASE).find(t)?.let {
            val num = it.groupValues[1].replace(" ", "")
            return confirm(ctx, "Call $num") {
                val action = if (Perms.has(ctx, Manifest.permission.CALL_PHONE)) Intent.ACTION_CALL else Intent.ACTION_DIAL
                launch(ctx, Intent(action, Uri.parse("tel:$num")))
                "Calling $num"
            }
        }
        Regex("^whatsapp\\s+(\\+?[0-9]{8,15})\\s+(.+)", RegexOption.IGNORE_CASE).find(t)?.let {
            val number = it.groupValues[1].removePrefix("+")
            val text = it.groupValues[2]
            return confirm(ctx, "WhatsApp $number: \"$text\"") {
                val msg = URLEncoder.encode(text, "UTF-8")
                launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$number?text=$msg")))
                JarvisAccessibilityService.instance?.let { a -> Thread { Thread.sleep(2500); a.clickByText("Send") }.start() }
                "WhatsApp message ready"
            }
        }
        if (l == "busy reply" || l == "busy chu") {
            val n = Prefs.get(ctx).lastCaller
            if (n.isBlank()) return "Last caller nathi"
            return confirm(ctx, "$n ne SMS: \"Hu abhi busy chu\"") {
                try {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault().sendTextMessage(n, null, "Hu abhi busy chu, pachhi call karish.", null, null)
                    "SMS moklyo: $n"
                } catch (e: Exception) { "SMS fail: ${e.message}" }
            }
        }

        if (l == "back" || l == "pachhi ja") return if (acc?.back() == true) "Back" else needAcc()
        if (l == "home") return if (acc?.home() == true) "Home" else needAcc()
        if (l.startsWith("click ")) {
            return if (acc == null) needAcc() else if (acc.clickByText(t.substring(6))) "Clicked" else "Button na malyu"
        }
        if (l.startsWith("type ")) {
            return if (acc == null) needAcc() else if (acc.typeText(t.substring(5))) "Typed" else "Input focus nathi"
        }
        if (l == "screenshot") {
            if (acc == null) return needAcc()
            acc.screenshot { }
            return "Screenshot lidho"
        }
        return null
    }

    private fun needAcc() = "Settings ma Phone control (Accessibility) ON karo."

    fun openApp(ctx: Context, name: String): Boolean {
        val pm = ctx.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val match = pm.queryIntentActivities(main, 0)
            .firstOrNull { it.loadLabel(pm).toString().contains(name.trim(), ignoreCase = true) } ?: return false
        val i = pm.getLaunchIntentForPackage(match.activityInfo.packageName) ?: return false
        launch(ctx, i)
        return true
    }
}
