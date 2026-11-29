package com.jarvis.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.jarvis.app.data.Prefs
import com.jarvis.app.service.JarvisService
import com.jarvis.app.util.Perms

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Onboarding(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs.get(ctx) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    var showDialog by remember { mutableStateOf(false) }
    var hasModel by remember { mutableStateOf(prefs.models().isNotEmpty()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }

    fun next() { step++ }
    fun finish(start: Boolean) {
        prefs.onboarded = true
        prefs.listen = start && Perms.mic(ctx)
        if (prefs.listen) runCatching { JarvisService.start(ctx) }
        onDone()
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { step = 2 }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { finish(true) }

    val accOn = remember(tick) { Perms.accessibility(ctx) }
    val batOn = remember(tick) { Perms.battery(ctx) }
    var useEleven by remember { mutableStateOf(prefs.useEleven) }
    var voiceId by remember { mutableStateOf(prefs.elevenVoiceId) }
    var key by remember { mutableStateOf(prefs.elevenKey) }

    when (step) {
        0 -> StepScaffold(0, { Box(Modifier.size(88.dp).background(JC.text, CircleShape)) },
            "Hello, I'm Jarvis",
            "I can run your phone for you. Tell me what you need: send a message, open an app, set an alarm.\n\nLet's get me set up. It takes about two minutes.",
            "Get started", ::next, null, {})

        1 -> StepScaffold(1, { StepIcon(JIcons.Mic) },
            "Let me hear you",
            "I need the microphone to hear your voice commands.",
            "Allow microphone",
            { if (Perms.mic(ctx)) step = 2 else micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            "Skip for now", { step = 2 })

        2 -> StepScaffold(2, { StepIcon(JIcons.Touch) },
            "Let me use your phone",
            "To tap, type and scroll for you, Android needs you to switch on Jarvis in Accessibility settings:\n\n1. Tap Open settings below\n2. Find Installed apps (or Downloaded apps)\n3. Tap Jarvis and switch it on",
            if (accOn) "Continue" else "Open settings",
            { if (accOn) next() else Perms.openAccessibility(ctx) },
            "Skip for now", { next() }) {
            Spacer(Modifier.height(8.dp))
            Text("Greyed out or says \"Restricted setting\"? Open Jarvis's app info, tap the three dots in the top corner, choose \"Allow restricted settings\", then try again.",
                color = JC.muted, fontSize = 15.sp, lineHeight = 22.sp)
            Spacer(Modifier.height(16.dp))
            OutlinedButton({ Perms.openAppInfo(ctx) }, Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(28.dp)) {
                Text("Open Jarvis app info", color = JC.text, fontSize = 17.sp)
            }
        }

        3 -> StepScaffold(3, { StepIcon(JIcons.Battery) },
            "Stay awake for you",
            "Allow Jarvis to run in the background so I can keep listening when your screen is off.\n\nOn Samsung, Xiaomi and some other phones, also set Jarvis's battery setting to \"Unrestricted\".",
            if (batOn) "Continue" else "Allow",
            { if (batOn) next() else Perms.requestBattery(ctx) },
            "Skip for now", { next() })

        4 -> StepScaffold(4, { StepIcon(JIcons.VolumeUp) },
            "Pick my voice",
            "System voice works offline and needs nothing. ElevenLabs sounds more natural but needs your own API key.",
            "Continue", { prefs.useEleven = useEleven; next() }, "Skip for now", { next() }) {
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip("System voice", !useEleven) { useEleven = false; prefs.useEleven = false }
                Chip("ElevenLabs", useEleven) { useEleven = true; prefs.useEleven = true }
            }
            if (useEleven) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(voiceId, { voiceId = it; prefs.elevenVoiceId = it.trim() }, Modifier.fillMaxWidth(),
                    label = { Text("Voice ID") }, singleLine = true)
                OutlinedTextField(key, { key = it; prefs.elevenKey = it.trim() }, Modifier.fillMaxWidth(),
                    label = { Text("API key") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
            }
        }

        5 -> StepScaffold(5, { StepIcon(JIcons.Chip) },
            "Connect my brain",
            "Choose the AI that does the thinking: OpenAI, DeepSeek, Groq, Claude, or a model on your own computer with LM Studio or Ollama. You can add more later and pick a primary one.",
            if (hasModel) "Continue" else "Add a model",
            { if (hasModel) next() else showDialog = true },
            "Skip for now", { next() })

        else -> StepScaffold(6, {
            Box(Modifier.size(144.dp).border(1.dp, JC.line, CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(88.dp).background(JC.text, CircleShape))
            }
        },
            "All systems online",
            "Tap the mic in the app, or chat with me. Try: \"open youtube\", \"alarm 7:30\", or \"remember: my bike is red\".",
            "Turn on Jarvis",
            {
                if (Build.VERSION.SDK_INT >= 33 && !Perms.has(ctx, Manifest.permission.POST_NOTIFICATIONS))
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else finish(true)
            },
            "Go to the app without activating", { finish(false) })
    }

    if (showDialog) {
        ModelEditDialog(null, onSave = {
            prefs.upsertModel(it); hasModel = true; showDialog = false; step = 6
        }, onDismiss = { showDialog = false })
    }
}

@Composable
private fun StepScaffold(
    step: Int,
    icon: @Composable () -> Unit,
    title: String,
    body: String,
    primary: String,
    onPrimary: () -> Unit,
    skip: String?,
    onSkip: () -> Unit = {},
    extra: @Composable ColumnScope.() -> Unit = {}
) {
    Column(Modifier.fillMaxSize().background(JC.bg).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(JC.chip)) {
                Box(Modifier.fillMaxWidth((step / 6f).coerceAtLeast(0.02f)).fillMaxHeight().background(JC.text))
            }
            if (step > 0) { Spacer(Modifier.width(12.dp)); Text("$step / 6", color = JC.muted, fontSize = 16.sp) }
        }
        Spacer(Modifier.height(64.dp))
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally) {
            icon()
            Spacer(Modifier.height(36.dp))
            Text(title, fontSize = 28.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Text(body, color = JC.muted, fontSize = 18.sp, lineHeight = 27.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            extra()
        }
        PrimaryButton(primary, onPrimary)
        if (skip != null) {
            TextButton(onSkip, Modifier.fillMaxWidth().height(56.dp)) { Text(skip, color = JC.muted, fontSize = 17.sp) }
        } else Spacer(Modifier.height(56.dp))
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StepIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    IconBox(80.dp) { Icon(icon, null, tint = JC.text, modifier = Modifier.size(36.dp)) }
}
