package com.jarvis.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.jarvis.app.MainActivity
import com.jarvis.app.data.ChatStore
import com.jarvis.app.data.JarvisState
import com.jarvis.app.data.OrbState
import com.jarvis.app.data.Prefs
import com.jarvis.app.voice.Speaker
import com.jarvis.app.voice.WakeModel
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.SpeechService
import kotlin.concurrent.thread

/**
 * Always-on voice service.
 * Wake engine "google": Google speech recognizer loop (no download).  "vosk": offline detector (no beeps).
 * Flow: wake word -> "Yes..." -> hear command -> Assistant runs it -> speak reply -> back to wake mode.
 */
class JarvisService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private var model: Model? = null
    private var speech: SpeechService? = null
    private var sr: SpeechRecognizer? = null
    private var wakeSr: SpeechRecognizer? = null
    private var wakeGen = 0
    private var beepMuted = false
    @Volatile private var busy = false
    private var followUps = 0
    private lateinit var prefs: Prefs

    private val wakeRegex = Regex("jarvis|jarves|jervis|jarvas|jar vis|gar vis|travis|jarvish|जार्विस|जारविस|जर्विस|જાર્વિસ|જારવિસ")

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs.get(this)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel("jarvis", "Jarvis", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, "jarvis")
            .setContentTitle("Jarvis is listening")
            .setContentText("Say \"Jarvis\" any time")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            else startForeground(1, n)
        } catch (e: Exception) {
            JarvisState.status = "Microphone permission needed"
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_TALK) {
            main.post { if (!busy) { busy = true; followUps = 0; stopWake(); listenCommand() } }
        } else if (prefs.listen) {
            main.post { startWake() }
        }
        return START_STICKY
    }

    // ---------- wake word ----------
    private fun startWake() {
        if (busy) return
        JarvisState.orb = OrbState.Idle
        if (prefs.wakeEngine == "vosk" && WakeModel.ready(this)) startVosk()
        else {
            JarvisState.status = if (prefs.wakeEngine == "vosk") "Offline model missing, using Google" else ""
            beginGoogle()
        }
    }

    private fun stopWake() {
        stopVosk()
        stopGoogle()
    }

    // --- Google loop ---
    private fun beginGoogle() {
        stopGoogle()
        if (busy) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            JarvisState.status = "Speech recognition not available (install Google app)"
            return
        }
        val gen = ++wakeGen
        muteBeep(true)
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        wakeSr = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                if (gen != wakeGen) return
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                if (!onHeard(list)) restartGoogle(gen, 250)
            }
            override fun onError(error: Int) {
                if (gen != wakeGen) return
                val d = when (error) {
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_CLIENT -> 1500L
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> { JarvisState.status = "Microphone permission needed"; return }
                    else -> 350L
                }
                restartGoogle(gen, d)
            }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        r.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, prefs.voiceLang)
        )
    }

    private fun restartGoogle(gen: Int, delay: Long) {
        runCatching { wakeSr?.destroy() }
        wakeSr = null
        main.postDelayed({ if (gen == wakeGen && !busy) beginGoogle() }, delay)
    }

    private fun stopGoogle() {
        wakeGen++
        runCatching { wakeSr?.destroy() }
        wakeSr = null
        muteBeep(false)
    }

    /** Returns true if a wake word was found. Text after the wake word is used as the command directly. */
    private fun onHeard(list: List<String>): Boolean {
        for (t in list) {
            val m = wakeRegex.find(t.lowercase()) ?: continue
            val after = t.substring(m.range.last + 1).trim()
            busy = true
            stopWake()
            if (after.split(" ").size >= 2) { followUps = 0; handle(after) } else onWake()
            return true
        }
        return false
    }

    private fun muteBeep(on: Boolean) {
        if (!prefs.muteBeep || beepMuted == on) return
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val dir = if (on) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE
        for (st in intArrayOf(AudioManager.STREAM_NOTIFICATION, AudioManager.STREAM_SYSTEM)) {
            runCatching { am.adjustStreamVolume(st, dir, 0) }
        }
        beepMuted = on
    }

    // --- Vosk (offline) ---
    private fun startVosk() {
        JarvisState.status = ""
        thread {
            try {
                if (model == null) model = Model(WakeModel.dir(this).absolutePath)
                main.post { beginVosk() }
            } catch (e: Exception) {
                JarvisState.status = "Wake word error: ${e.message}"
            }
        }
    }

    private fun beginVosk() {
        stopVosk()
        val m = model ?: return
        try {
            val s = SpeechService(Recognizer(m, 16000.0f), 16000.0f)
            s.startListening(object : org.vosk.android.RecognitionListener {
                override fun onPartialResult(hypothesis: String?) = check(hypothesis)
                override fun onResult(hypothesis: String?) = check(hypothesis)
                override fun onFinalResult(hypothesis: String?) {}
                override fun onError(exception: Exception?) { JarvisState.status = "Mic error: ${exception?.message}" }
                override fun onTimeout() {}
            })
            speech = s
        } catch (e: Exception) {
            JarvisState.status = "Wake word error: ${e.message}"
        }
    }

    private fun check(h: String?) {
        if (busy || h == null) return
        if (wakeRegex.containsMatchIn(h.lowercase())) {
            busy = true
            main.post { stopVosk(); onWake() }
        }
    }

    private fun stopVosk() {
        speech?.let { runCatching { it.stop() }; runCatching { it.shutdown() } }
        speech = null
    }

    private fun onWake() {
        followUps = 0
        val r = prefs.wakeReply
        if (r.isBlank()) listenCommand() else Speaker.speak(this, r) { main.post { listenCommand() } }
    }

    // ---------- command ----------
    private fun listenCommand() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { toWake(); return }
        JarvisState.orb = OrbState.Listening
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        sr = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val t = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                cleanupSr()
                if (t.isNullOrBlank()) toWake() else handle(t)
            }
            override fun onError(error: Int) { cleanupSr(); toWake() }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        r.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, prefs.voiceLang)
        )
    }

    private fun cleanupSr() { runCatching { sr?.destroy() }; sr = null }

    private fun handle(text: String) {
        JarvisState.orb = OrbState.Thinking
        thread {
            val history = ChatStore.load(this) + ("user" to text)
            ChatStore.append(this, "user", text)
            val reply = Assistant.process(this, history)
            ChatStore.append(this, "assistant", reply)
            main.post {
                Speaker.speak(this, reply) {
                    main.post {
                        if (prefs.keepListening && followUps++ < 2) listenCommand() else toWake()
                    }
                }
            }
        }
    }

    private fun toWake() {
        busy = false
        JarvisState.orb = OrbState.Idle
        if (prefs.listen) startWake() else stopSelf()
    }

    override fun onDestroy() {
        stopWake()
        cleanupSr()
        runCatching { model?.close() }
        JarvisState.orb = OrbState.Idle
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_TALK = "com.jarvis.app.TALK"

        fun start(ctx: Context) {
            ContextCompat.startForegroundService(ctx, Intent(ctx, JarvisService::class.java))
        }

        /** Tap-to-talk: listen for one command right away. */
        fun talk(ctx: Context) {
            ContextCompat.startForegroundService(ctx, Intent(ctx, JarvisService::class.java).setAction(ACTION_TALK))
        }

        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, JarvisService::class.java)) }
    }
}
