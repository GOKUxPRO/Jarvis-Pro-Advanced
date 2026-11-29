package com.jarvis.app.ui

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.jarvis.app.data.ChatStore
import com.jarvis.app.data.JarvisState
import com.jarvis.app.data.OrbState
import com.jarvis.app.data.Prefs
import com.jarvis.app.service.Assistant
import com.jarvis.app.voice.Speaker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ChatScreen() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs.get(ctx) }
    val scope = rememberCoroutineScope()
    val msgs = remember { mutableStateListOf<Pair<String, String>>().also { it.addAll(ChatStore.load(ctx)) } }
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var speak by remember { mutableStateOf(prefs.speakReplies) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val l = ChatStore.load(ctx)
        if (l.size != msgs.size && !busy) { msgs.clear(); msgs.addAll(l) }
    }
    LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) listState.animateScrollToItem(msgs.size - 1) }

    fun send(text: String, voice: Boolean) {
        if (text.isBlank() || busy) return
        msgs.add("user" to text)
        input = ""
        busy = true
        JarvisState.orb = OrbState.Thinking
        val history = msgs.toList()
        scope.launch {
            val reply = withContext(Dispatchers.IO) {
                ChatStore.append(ctx, "user", text)
                val r = Assistant.process(ctx, history)
                ChatStore.append(ctx, "assistant", r)
                r
            }
            msgs.add("assistant" to reply)
            busy = false
            JarvisState.orb = OrbState.Idle
            if (voice || speak) Speaker.speak(ctx, reply)
        }
    }

    val mic = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { send(it, true) }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Chat", fontSize = 32.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            IconButton({
                speak = !speak; prefs.speakReplies = speak
                if (!speak) Speaker.stop()
            }) {
                Icon(if (speak) JIcons.VolumeUp else JIcons.VolumeOff, if (speak) "Speech on" else "Speech off",
                    tint = if (speak) JC.accent else JC.muted)
            }
            IconButton({ ChatStore.clear(ctx); msgs.clear() }) {
                Icon(JIcons.Delete, "Clear chat", tint = JC.muted)
            }
        }

        LazyColumn(Modifier.weight(1f), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (msgs.isEmpty()) item {
                Text("Say hi or give a command, for example:\n\"open youtube and play golden brown\"\n\"alarm set kar savare 7 vage\"",
                    color = JC.muted, fontSize = 16.sp, lineHeight = 24.sp, modifier = Modifier.padding(top = 24.dp))
            }
            items(msgs) { (role, text) ->
                val me = role == "user"
                Box(Modifier.fillMaxWidth(), contentAlignment = if (me) Alignment.CenterEnd else Alignment.CenterStart) {
                    Surface(
                        color = if (me) Color(0xFF2B2B2E) else JC.card,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) { Text(text.replace("**", ""), Modifier.padding(horizontal = 14.dp, vertical = 10.dp), fontSize = 16.sp, lineHeight = 22.sp) }
                }
            }
            if (busy) item { Text("Jarvis is thinking...", color = JC.accent, fontSize = 14.sp) }
        }

        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                input, { input = it }, Modifier.weight(1f),
                placeholder = { Text("Message Jarvis") }, maxLines = 3,
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = JC.accent, unfocusedBorderColor = JC.line,
                    focusedContainerColor = JC.card, unfocusedContainerColor = JC.card, cursorColor = JC.accent
                )
            )
            Spacer(Modifier.width(6.dp))
            IconButton({
                mic.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, prefs.voiceLang))
            }) { Icon(JIcons.Mic, "Voice", tint = JC.text) }
            Surface(onClick = { send(input, false) }, shape = CircleShape, color = JC.text, modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(JIcons.Send, "Send", tint = JC.dark, modifier = Modifier.size(22.dp)) }
            }
        }
    }
}
