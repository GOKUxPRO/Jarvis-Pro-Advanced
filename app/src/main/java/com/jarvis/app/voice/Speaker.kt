package com.jarvis.app.voice

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import com.jarvis.app.data.LlmClient
import com.jarvis.app.data.Prefs
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import kotlin.concurrent.thread

/** Default = system TTS. If ElevenLabs is enabled and works, uses it; else falls back to system voice. */
object Speaker {
    private var tts: TextToSpeech? = null
    private var ready = false

    private fun ensureTts(ctx: Context) {
        if (tts == null) {
            tts = TextToSpeech(ctx.applicationContext) { ready = it == TextToSpeech.SUCCESS }
        }
    }

    fun speak(ctx: Context, text: String) {
        val app = ctx.applicationContext
        ensureTts(app)
        val prefs = Prefs.get(app)
        thread {
            if (prefs.useEleven && prefs.elevenKey.isNotBlank() && prefs.elevenVoiceId.isNotBlank()) {
                if (elevenLabs(app, text, prefs.elevenKey, prefs.elevenVoiceId)) return@thread
            }
            systemSpeak(text, prefs.speed)
        }
    }

    private fun systemSpeak(text: String, speed: Float) {
        var tries = 0
        while (!ready && tries++ < 20) Thread.sleep(100)
        tts?.setSpeechRate(speed)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
    }

    private fun elevenLabs(ctx: Context, text: String, key: String, voice: String): Boolean = try {
        val body = JSONObject().put("text", text).put("model_id", "eleven_multilingual_v2").toString()
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url("https://api.elevenlabs.io/v1/text-to-speech/$voice")
            .header("xi-api-key", key).post(body).build()
        LlmClient.http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) false else {
                val f = File(ctx.cacheDir, "tts.mp3")
                f.writeBytes(r.body!!.bytes())
                val mp = MediaPlayer()
                mp.setDataSource(f.absolutePath)
                mp.prepare(); mp.start()
                mp.setOnCompletionListener { it.release() }
                true
            }
        }
    } catch (e: Exception) { false }

    fun stop() { tts?.stop() }
}
