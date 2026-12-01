package com.jarvis.app.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.app.data.JarvisState
import com.jarvis.app.data.OrbState
import com.jarvis.app.data.Prefs
import com.jarvis.app.service.JarvisService
import com.jarvis.app.util.DeviceInfo
import com.jarvis.app.util.Perms
import com.jarvis.app.util.WeatherState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs.get(ctx) }
    var battery by remember { mutableStateOf(DeviceInfo.battery(ctx)) }
    var weather by remember { mutableStateOf<WeatherState?>(null) }
    var locTick by remember { mutableIntStateOf(0) }
    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { locTick++ }
    var listen by remember { mutableStateOf(prefs.listen) }
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++; listen = prefs.listen }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) JarvisService.talk(ctx)
    }
    val listenLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { listen = true; prefs.listen = true; runCatching { JarvisService.start(ctx) } }
    }
    val batOk = remember(tick) { Perms.battery(ctx) }

    LaunchedEffect(locTick) {
        while (true) {
            battery = DeviceInfo.battery(ctx)
            weather = withContext(Dispatchers.IO) { DeviceInfo.weather(ctx) }
            delay(60_000)
        }
    }

    val state = JarvisState.orb
    val status = when {
        JarvisState.status.isNotBlank() -> JarvisState.status
        state == OrbState.Listening -> "Listening..."
        state == OrbState.Thinking -> "Thinking..."
        state == OrbState.Speaking -> "Speaking..."
        listen -> "Say \"Jarvis\" any time"
        else -> "Tap the orb to talk"
    }

    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("JARVIS", color = JC.muted, fontSize = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = 6.sp)
        Spacer(Modifier.weight(1f))
        Orb(state, size = 260.dp, modifier = Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
            if (Perms.mic(ctx)) JarvisService.talk(ctx) else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        })
        Spacer(Modifier.height(8.dp))
        Text(status, color = JC.accent, fontSize = 16.sp)
        Spacer(Modifier.weight(1f))
        Surface(shape = RoundedCornerShape(20.dp), color = JC.card, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                ToggleRow("Always listening",
                    if (listen) "Jarvis stays on in the background. Just say \"Jarvis\"." else "Turn on so Jarvis answers when you say \"Jarvis\".",
                    listen) { on ->
                    if (on) {
                        if (Perms.mic(ctx)) { listen = true; prefs.listen = true; runCatching { JarvisService.start(ctx) } }
                        else listenLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else { listen = false; prefs.listen = false; JarvisService.stop(ctx) }
                }
                if (listen && !batOk) {
                    Spacer(Modifier.height(10.dp))
                    Chip("Allow background power (recommended)", false) { Perms.requestBattery(ctx) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoCard(JIcons.Battery, "Battery", "${battery.percent}%" + if (battery.charging) " charging" else "", Modifier.weight(1f))
            InfoCard(JIcons.Thermo, "Temperature", "${"%.1f".format(battery.tempC)}°C", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        val w = weather
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoCard(JIcons.Cloud, "Weather", if (w != null) "${w.tempC}°C ${w.label}" else "Tap to allow location", Modifier.weight(1f)) {
                if (w == null) locLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
            InfoCard(JIcons.Wind, "Wind", if (w != null) "${w.windKmh} km/h" else "-", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun InfoCard(icon: ImageVector, title: String, value: String, modifier: Modifier, onClick: () -> Unit = {}) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(20.dp), color = JC.card) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = JC.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, color = JC.muted, fontSize = 14.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Medium)
        }
    }
}
