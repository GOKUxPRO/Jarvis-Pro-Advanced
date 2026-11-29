package com.jarvis.app.voice

import android.content.Context
import com.jarvis.app.data.JarvisState
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import kotlin.concurrent.thread

/** Offline wake-word model (Vosk small English, ~40 MB), downloaded once. */
object WakeModel {
    private const val URL = "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip"
    private const val NAME = "vosk-model-small-en-us-0.15"

    fun dir(ctx: Context) = File(ctx.filesDir, "vosk/$NAME")
    fun ready(ctx: Context) = File(dir(ctx), "am").exists()

    fun download(ctx: Context, onFinish: (String?) -> Unit) {
        if (JarvisState.modelProgress >= 0) return
        JarvisState.modelProgress = 0
        val app = ctx.applicationContext
        thread {
            try {
                val client = OkHttpClient.Builder().readTimeout(60, TimeUnit.SECONDS).build()
                val tmp = File(app.cacheDir, "vosk.zip")
                client.newCall(Request.Builder().url(URL).build()).execute().use { r ->
                    if (!r.isSuccessful) throw IllegalStateException("HTTP ${r.code}")
                    val body = r.body ?: throw IllegalStateException("empty body")
                    val total = body.contentLength()
                    body.byteStream().use { input ->
                        tmp.outputStream().use { out ->
                            val buf = ByteArray(65536)
                            var read = 0L
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                read += n
                                if (total > 0) JarvisState.modelProgress = (read * 90 / total).toInt()
                            }
                        }
                    }
                }
                val root = File(app.filesDir, "vosk")
                root.deleteRecursively(); root.mkdirs()
                ZipInputStream(tmp.inputStream()).use { z ->
                    var e = z.nextEntry
                    while (e != null) {
                        val f = File(root, e.name)
                        if (!f.canonicalPath.startsWith(root.canonicalPath)) throw SecurityException("bad zip")
                        if (e.isDirectory) f.mkdirs() else {
                            f.parentFile?.mkdirs()
                            f.outputStream().use { z.copyTo(it) }
                        }
                        e = z.nextEntry
                    }
                }
                tmp.delete()
                JarvisState.modelProgress = -1
                onFinish(null)
            } catch (e: Exception) {
                JarvisState.modelProgress = -1
                onFinish(e.message ?: "Download failed")
            }
        }
    }
}
