package com.jarvis.app.voice

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.jarvis.app.data.JarvisState
import com.jarvis.app.data.LlmClient
import com.jarvis.app.data.OrbState
import com.jarvis.app.data.Prefs
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import kotlin.concurrent.thread

/** Default = system TTS. ElevenLabs if enabled and working. onDone fires when speech ends. */
object Speaker {
    private var tts: TextToSpeech? = null
    @Volatile private var ready = false
    @Volatile private var cb: (() -> Unit)? = null

    private fun finish() {
        JarvisState.orb = OrbState.Idle
        val c = cb; cb = null
        c?.invoke()
    }

    private fun ensureTts(ctx: Context) {
        if (tts == null) {
            tts = TextToSpeech(ctx.applicationContext) { st ->
                ready = st == TextToSpeech.SUCCESS
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { finish() }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { finish() }
                })
            }
        }
    }

    fun speak(ctx: Context, text: String, onDone: (() -> Unit)? = null) {
        val clean = text.replace(Regex("[*_`#]"), "").trim()
        if (clean.isEmpty()) { onDone?.invoke(); return }
        val app = ctx.applicationContext
        ensureTts(app)
        val prefs = Prefs.get(app)
        cb = onDone
        JarvisState.orb = OrbState.Speaking
        thread {
            if (prefs.useEleven && prefs.elevenKey.isNotBlank() && prefs.elevenVoiceId.isNotBlank()) {
                if (elevenLabs(app, clean, prefs.elevenKey, prefs.elevenVoiceId)) return@thread
            }
            var tries = 0
            while (!ready && tries++ < 30) Thread.sleep(100)
            if (!ready) { finish(); return@thread }
            tts?.setSpeechRate(prefs.speed)
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
        }
    }

    private fun elevenLabs(ctx: Context, text: String, key: String, voice: String): Boolean = try {
        val body = JSONObject().put("text", text).put("model_id", "eleven_multilingual_v2").toString()
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url("https://api.elevenlabs.io/v1/text-to-speech/$voice")
            .header("xi-api-key", key).post(body).build()
        LlmClient.http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) false else {
                val f = File(ctx.cacheDir, "tts.mp3")
                f.writeBytes(r.body!!.bytes())
                val mp = MediaPlayer()
                mp.setDataSource(f.absolutePath)
                mp.prepare()
                mp.setOnCompletionListener { it.release(); finish() }
                mp.start()
                true
            }
        }
    } catch (e: Exception) { false }

    fun stop() { tts?.stop(); finish() }
}
