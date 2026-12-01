package com.jarvis.app.service

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.telephony.SmsManager
import com.jarvis.app.data.Memory
import com.jarvis.app.util.Perms
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import kotlin.concurrent.thread

/** Everything Jarvis can DO on the phone. The AI returns JSON actions, this executes them. */
object Actions {
    private var appCache: List<Pair<String, String>>? = null

    fun apps(ctx: Context): List<Pair<String, String>> {
        appCache?.let { return it }
        val pm = ctx.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(main, 0)
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
            .distinctBy { it.second }.sortedBy { it.first.lowercase() }
        appCache = list
        return list
    }

    fun protocol(ctx: Context): String = """
# PHONE CONTROL PROTOCOL
You control the user's Android phone. ALWAYS answer with ONE JSON object only (no markdown, no text outside JSON):
{"reply":"short sentence to say to the user","actions":[ ... ]}
Use "actions":[] for normal chat. NEVER say something was done unless you emitted the matching action.
Action types:
{"type":"open_app","app":"app name"}
{"type":"youtube_play","query":"song or video","app":"optional: exact YouTube app name if user names one, e.g. YouTube ReVanced"}   (do NOT add open_app before it)
{"type":"alarm","hour":9,"minute":0,"label":""}   (24-hour clock)
{"type":"call","number":"digits"}  or  {"type":"call","name":"contact name"}
{"type":"sms","number":"digits" or "name":"contact","text":"message"}
{"type":"whatsapp","number":"digits" or "name":"contact","text":"message"}
{"type":"open_url","url":"https://..."}
{"type":"search","query":"web search text"}
{"type":"click","text":"visible button text"}   {"type":"type","text":"text to type"}
{"type":"scroll","dir":"down"}   {"type":"back"}   {"type":"home"}   {"type":"screenshot"}   {"type":"wait","ms":1500}
{"type":"remember","fact":"something to remember about the user"}
Several actions run in order, e.g. open app then click. If a needed detail is missing (alarm time, who to call), ask in "reply" with empty actions.
Reply in the same language AND style the user uses: if they write Gujarati/Hindi in English letters, reply the same way, short and friendly. No emojis.
Installed apps: ${apps(ctx).take(150).joinToString(", ") { it.first }}
""".trimIndent()

    private fun launch(ctx: Context, i: Intent) = ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    // ---------- helpers ----------
    private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    private fun lev(a: String, b: String): Int {
        val d = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = d[0]; d[0] = i
            for (j in 1..b.length) {
                val tmp = d[j]
                d[j] = minOf(d[j] + 1, d[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = tmp
            }
        }
        return d[b.length]
    }

    fun findApp(ctx: Context, name: String): Pair<String, String>? {
        val q = norm(name)
        if (q.isEmpty()) return null
        val all = apps(ctx)
        return all.firstOrNull { norm(it.first) == q }
            ?: all.firstOrNull { norm(it.first).contains(q) }
            ?: all.firstOrNull { norm(it.first).length >= 3 && q.contains(norm(it.first)) }
            ?: all.minByOrNull { lev(norm(it.first), q) }?.takeIf { lev(norm(it.first), q) <= maxOf(2, q.length / 3) }
    }

    fun openApp(ctx: Context, name: String): Boolean {
        val hit = findApp(ctx, name) ?: return false
        val i = ctx.packageManager.getLaunchIntentForPackage(hit.second) ?: return false
        launch(ctx, i)
        return true
    }

    /** appName = which YouTube app to use (e.g. "YouTube ReVanced"). Blank = Settings default, else system default. */
    fun youtubePlay(ctx: Context, query: String, appName: String? = null) {
        val q = URLEncoder.encode(query, "UTF-8")
        val view = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$q"))
        val chosen = appName?.takeIf { it.isNotBlank() } ?: com.jarvis.app.data.Prefs.get(ctx).ytApp
        val pkg = chosen.takeIf { it.isNotBlank() }?.let { findApp(ctx, it)?.second }
        try {
            if (pkg != null) launch(ctx, Intent(view).setPackage(pkg)) else launch(ctx, view)
        } catch (e: Exception) {
            launch(ctx, view)
        }
        JarvisAccessibilityService.instance?.let { a ->
            thread { Thread.sleep(4500); a.tapFraction(0.5f, 0.32f) }   // best effort: first result
        }
    }

    fun alarm(ctx: Context, hour: Int, minute: Int, label: String) {
        launch(ctx, Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour).putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_MESSAGE, label).putExtra(AlarmClock.EXTRA_SKIP_UI, true))
    }

    fun call(ctx: Context, number: String) {
        val act = if (Perms.has(ctx, Manifest.permission.CALL_PHONE)) Intent.ACTION_CALL else Intent.ACTION_DIAL
        launch(ctx, Intent(act, Uri.parse("tel:$number")))
    }

    fun whatsapp(ctx: Context, number: String, text: String) {
        val n = number.filter { it.isDigit() }
        launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$n?text=${URLEncoder.encode(text, "UTF-8")}")))
        JarvisAccessibilityService.instance?.let { a -> thread { Thread.sleep(3000); a.clickByText("Send") } }
    }

    fun sms(ctx: Context, number: String, text: String) {
        @Suppress("DEPRECATION")
        SmsManager.getDefault().sendTextMessage(number, null, text, null, null)
    }

    fun findContact(ctx: Context, name: String): String? {
        if (!Perms.has(ctx, Manifest.permission.READ_CONTACTS)) return null
        return try {
            ctx.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?", arrayOf("%$name%"), null
            )?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (e: Exception) { null }
    }

    private fun resolveNumber(ctx: Context, a: JSONObject): String? {
        val raw = a.optString("number").ifBlank { a.optString("name") }.trim()
        if (raw.isEmpty()) return null
        val digits = raw.filter { it.isDigit() || it == '+' }
        return if (digits.length >= 5 && digits.length >= raw.length - 3) digits else findContact(ctx, raw)
    }

    // ---------- executor ----------
    fun run(ctx: Context, actions: JSONArray): String {
        val errors = mutableListOf<String>()
        var lastApp = ""
        for (i in 0 until actions.length()) {
            val a = actions.optJSONObject(i) ?: continue
            if (a.optString("type") == "open_app") {
                lastApp = a.optString("app")
                // youtube_play opens the app itself, so skip a separate open to avoid opening two apps
                val next = actions.optJSONObject(i + 1)?.optString("type")
                if (next == "youtube_play") continue
            }
            if (a.optString("type") == "youtube_play" && a.optString("app").isBlank() && lastApp.isNotBlank())
                a.put("app", lastApp)
            try { one(ctx, a)?.let { errors.add(it) } } catch (e: Exception) {
                errors.add("${a.optString("type")}: ${e.message}")
            }
            Thread.sleep(900)
        }
        return errors.joinToString("\n")
    }

    private fun one(ctx: Context, a: JSONObject): String? {
        val acc = JarvisAccessibilityService.instance
        val needAcc = "Phone control (Accessibility) ON nathi"
        return when (a.optString("type")) {
            "open_app" -> if (openApp(ctx, a.optString("app"))) null else "App na malyo: ${a.optString("app")}"
            "youtube_play" -> { youtubePlay(ctx, a.optString("query"), a.optString("app")); null }
            "alarm" -> { alarm(ctx, a.optInt("hour"), a.optInt("minute"), a.optString("label")); null }
            "call" -> {
                val n = resolveNumber(ctx, a) ?: return "Number na malyo"
                call(ctx, n); null
            }
            "sms" -> {
                val n = resolveNumber(ctx, a) ?: return "Number na malyo"
                sms(ctx, n, a.optString("text")); null
            }
            "whatsapp" -> {
                val n = resolveNumber(ctx, a) ?: return "Number na malyo"
                whatsapp(ctx, n, a.optString("text")); null
            }
            "open_url" -> { launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(a.optString("url")))); null }
            "search" -> {
                launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" +
                    URLEncoder.encode(a.optString("query"), "UTF-8")))); null
            }
            "click" -> {
                if (acc == null) return needAcc
                var ok = false
                repeat(3) { if (!ok) { ok = acc.clickByText(a.optString("text")); if (!ok) Thread.sleep(700) } }
                if (ok) null else "Button na malyu: ${a.optString("text")}"
            }
            "type" -> if (acc == null) needAcc else if (acc.typeText(a.optString("text"))) null else "Input focus nathi"
            "scroll" -> if (acc == null) needAcc else { acc.scroll(a.optString("dir") != "up"); null }
            "back" -> if (acc?.back() == true) null else needAcc
            "home" -> if (acc?.home() == true) null else needAcc
            "screenshot" -> if (acc == null) needAcc else { acc.screenshot { }; null }
            "wait" -> { Thread.sleep(a.optLong("ms", 1000).coerceIn(0, 5000)); null }
            "remember" -> { Memory.remember(ctx, a.optString("fact")); null }
            else -> "Unknown action: ${a.optString("type")}"
        }
    }
}
