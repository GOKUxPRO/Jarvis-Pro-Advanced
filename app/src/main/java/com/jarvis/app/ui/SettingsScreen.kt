package com.jarvis.app.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.jarvis.app.data.Memory
import com.jarvis.app.data.Prefs
import com.jarvis.app.service.JarvisService
import com.jarvis.app.util.Perms
import com.jarvis.app.voice.Speaker

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(onRerunSetup: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs.get(ctx) }
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }

    var useEleven by remember { mutableStateOf(prefs.useEleven) }
    var voiceId by remember { mutableStateOf(prefs.elevenVoiceId) }
    var key by remember { mutableStateOf(prefs.elevenKey) }
    var speed by remember { mutableFloatStateOf(prefs.speed) }
    var listen by remember { mutableStateOf(prefs.listen) }
    var autoStart by remember { mutableStateOf(prefs.autoStart) }
    var askBefore by remember { mutableStateOf(prefs.askBefore) }
    var user by remember { mutableStateOf(Memory.read(ctx, "USER.md")) }
    var tips by remember { mutableStateOf(Memory.read(ctx, "TIPS.md")) }
    var showMem by remember { mutableStateOf(false) }

    val micOnly = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val micForListen = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { listen = true; prefs.listen = true; runCatching { JarvisService.start(ctx) } }
        tick++
    }
    val multi = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { tick++ }

    val micOn = remember(tick) { Perms.mic(ctx) }
    val accOn = remember(tick) { Perms.accessibility(ctx) }
    val batOn = remember(tick) { Perms.battery(ctx) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Text("Settings", fontSize = 36.sp, fontWeight = FontWeight.Medium)

        SectionCard("Voice") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip("System voice", !useEleven) { useEleven = false; prefs.useEleven = false }
                Chip("ElevenLabs", useEleven) { useEleven = true; prefs.useEleven = true }
            }
            if (useEleven) {
                OutlinedTextField(voiceId, { voiceId = it; prefs.elevenVoiceId = it.trim() }, Modifier.fillMaxWidth(),
                    label = { Text("Voice ID") }, singleLine = true)
                OutlinedTextField(key, { key = it; prefs.elevenKey = it.trim() }, Modifier.fillMaxWidth(),
                    label = { Text("API key") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
            } else {
                Text("Using your phone's system voice. Works offline.", color = JC.muted, fontSize = 14.sp)
            }
            Text("Speed ${"%.2f".format(speed)}×", color = JC.muted, fontSize = 15.sp)
            Slider(speed, { speed = it }, valueRange = 0.5f..1.5f, onValueChangeFinished = { prefs.speed = speed },
                colors = SliderDefaults.colors(thumbColor = JC.text, activeTrackColor = JC.text, inactiveTrackColor = JC.line))
            SoftButton("▶  Preview voice", { Speaker.speak(ctx, "Hello, I am Jarvis. This is how I sound.") })
        }

        SectionCard("Listening") {
            ToggleRow("Listen in the background",
                "Keeps Jarvis running with the screen off. Wake word detection is coming in a later update.", listen) { on ->
                if (on) {
                    if (Perms.mic(ctx)) { listen = true; prefs.listen = true; runCatching { JarvisService.start(ctx) } }
                    else micForListen.launch(Manifest.permission.RECORD_AUDIO)
                } else { listen = false; prefs.listen = false; JarvisService.stop(ctx) }
            }
            ToggleRow("Start when the phone turns on", null, autoStart) { autoStart = it; prefs.autoStart = it }
        }

        SectionCard("Permissions") {
            StatusRow("🎤", "Microphone", "So Jarvis can hear you", micOn) { micOnly.launch(Manifest.permission.RECORD_AUDIO) }
            StatusRow("👆", "Phone control", "Lets Jarvis tap, type and scroll for you", accOn) { Perms.openAccessibility(ctx) }
            StatusRow("🔋", "Background power", "Keeps Jarvis running with the screen off", batOn) { Perms.requestBattery(ctx) }
        }

        SectionCard("About you") {
            OutlinedTextField(user, { user = it; Memory.write(ctx, "USER.md", it) }, Modifier.fillMaxWidth().heightIn(min = 110.dp),
                placeholder = { Text("Things Jarvis should know about you") })
            Text("e.g. My wife is saved as \"Amaka\" in WhatsApp", color = JC.muted, fontSize = 14.sp)
            OutlinedTextField(tips, { tips = it; Memory.write(ctx, "TIPS.md", it) }, Modifier.fillMaxWidth().heightIn(min = 110.dp),
                placeholder = { Text("Tips for apps") })
            Text("One per line, e.g. WhatsApp: the search icon is at the top right", color = JC.muted, fontSize = 14.sp)
        }

        TextButton({ onRerunSetup() }, Modifier.fillMaxWidth()) { Text("Run the setup walkthrough again", fontSize = 17.sp, color = JC.text) }

        SectionCard("Assistant") {
            ToggleRow("Ask before calls and messages", null, askBefore) { askBefore = it; prefs.askBefore = it }
            SoftButton("Allow contacts and calling", { multi.launch(Perms.contactsCalling) })
            SoftButton("Memories", { showMem = true })
        }
    }

    if (showMem) {
        var soul by remember { mutableStateOf(Memory.read(ctx, "SOUL.md")) }
        var agent by remember { mutableStateOf(Memory.read(ctx, "AGENT.md")) }
        AlertDialog(
            onDismissRequest = { showMem = false }, containerColor = JC.card,
            title = { Text("Memories") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(soul, { soul = it }, Modifier.fillMaxWidth(), label = { Text("SOUL (personality)") })
                    OutlinedTextField(agent, { agent = it }, Modifier.fillMaxWidth(), label = { Text("AGENT (rules)") })
                }
            },
            confirmButton = {
                TextButton({ Memory.write(ctx, "SOUL.md", soul); Memory.write(ctx, "AGENT.md", agent); showMem = false }) { Text("Save") }
            },
            dismissButton = { TextButton({ showMem = false }) { Text("Cancel", color = JC.muted) } }
        )
    }
}
