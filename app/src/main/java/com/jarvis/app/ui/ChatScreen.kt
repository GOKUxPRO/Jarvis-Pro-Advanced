package com.jarvis.app.ui

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jarvis.app.data.LlmClient
import com.jarvis.app.service.Router
import com.jarvis.app.voice.Speaker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ChatScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val msgs = remember { mutableStateListOf<Pair<String, String>>() }
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun send(text: String) {
        if (text.isBlank() || busy) return
        msgs.add("user" to text); input = ""; busy = true
        val history = msgs.toList()
        scope.launch {
            val reply = withContext(Dispatchers.IO) {
                Router.handle(ctx, text) ?: try {
                    LlmClient.chat(ctx, history)
                } catch (e: Exception) { "Error: ${e.message}" }
            }
            msgs.add("assistant" to reply)
            busy = false
            Speaker.speak(ctx, reply)
            listState.animateScrollToItem(msgs.size - 1)
        }
    }

    val mic = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { send(it) }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        LazyColumn(Modifier.weight(1f), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(msgs) { (role, text) ->
                val me = role == "user"
                Box(Modifier.fillMaxWidth(), contentAlignment = if (me) Alignment.CenterEnd else Alignment.CenterStart) {
                    Surface(
                        color = if (me) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium
                    ) { Text(text, Modifier.padding(12.dp)) }
                }
            }
            if (busy) item { Text("Jarvis vichare che…") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                input, { input = it }, Modifier.weight(1f),
                placeholder = { Text("Jarvis ne kaho…") }, maxLines = 3
            )
            TextButton(onClick = {
                mic.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
            }) { Text("🎤") }
            Button(onClick = { send(input) }, enabled = !busy) { Text("Send") }
        }
    }
}
