package com.jarvis.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.jarvis.app.data.Memory
import com.jarvis.app.data.Prefs
import com.jarvis.app.service.JarvisService
import com.jarvis.app.voice.Speaker

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val prefs = Prefs.get(ctx)
    var useEleven by remember { mutableStateOf(prefs.useEleven) }
    var key by remember { mutableStateOf(prefs.elevenKey) }
    var voice by remember { mutableStateOf(prefs.elevenVoiceId) }
    var saved by remember { mutableStateOf(false) }
    var soul by remember { mutableStateOf(Memory.read(ctx, "SOUL.md")) }
    var user by remember { mutableStateOf(Memory.read(ctx, "USER.md")) }
    var agent by remember { mutableStateOf(Memory.read(ctx, "AGENT.md")) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)

        Text("Voice", style = MaterialTheme.typography.titleMedium)
        Text("Default: system voice. ElevenLabs ON karo to tamaro voice vaparse.")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(useEleven, { useEleven = it })
            Spacer(Modifier.width(8.dp)); Text("Use ElevenLabs")
        }
        OutlinedTextField(voice, { voice = it }, Modifier.fillMaxWidth(), label = { Text("ElevenLabs Voice ID") }, singleLine = true)
        OutlinedTextField(key, { key = it }, Modifier.fillMaxWidth(), label = { Text("ElevenLabs API key") },
            singleLine = true, visualTransformation = PasswordVisualTransformation())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({
                prefs.useEleven = useEleven; prefs.elevenKey = key.trim(); prefs.elevenVoiceId = voice.trim(); saved = true
            }) { Text("Save") }
            OutlinedButton({ Speaker.speak(ctx, "Hello, I am Jarvis. Voice test.") }) { Text("Test voice") }
        }
        if (saved) Text("Saved ✅")

        HorizontalDivider()
        Text("Background / Wake word", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ runCatching { JarvisService.start(ctx) } }) { Text("Start service") }
            OutlinedButton({ JarvisService.stop(ctx) }) { Text("Stop") }
        }
        OutlinedButton({
            ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }) { Text("Open Accessibility settings") }

        HorizontalDivider()
        Text("Memory files", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(soul, { soul = it }, Modifier.fillMaxWidth(), label = { Text("SOUL.md") })
        OutlinedTextField(user, { user = it }, Modifier.fillMaxWidth(), label = { Text("USER.md") })
        OutlinedTextField(agent, { agent = it }, Modifier.fillMaxWidth(), label = { Text("AGENT.md") })
        Button({
            Memory.write(ctx, "SOUL.md", soul); Memory.write(ctx, "USER.md", user); Memory.write(ctx, "AGENT.md", agent)
        }) { Text("Save memory") }
        Text("Tip: chat ma 'remember: mari bike red che' lakho to USER.md ma auto save thase.",
            style = MaterialTheme.typography.bodySmall)
    }
}
