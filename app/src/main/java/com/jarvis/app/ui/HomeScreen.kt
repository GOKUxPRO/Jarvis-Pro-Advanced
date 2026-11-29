package com.jarvis.app.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.app.util.DeviceInfo
import com.jarvis.app.util.WeatherState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    var battery by remember { mutableStateOf(DeviceInfo.battery(ctx)) }
    var weather by remember { mutableStateOf<WeatherState?>(null) }
    var locTick by remember { mutableIntStateOf(0) }
    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { locTick++ }

    LaunchedEffect(locTick) {
        while (true) {
            battery = DeviceInfo.battery(ctx)
            weather = withContext(Dispatchers.IO) { DeviceInfo.weather(ctx) }
            delay(60_000)
        }
    }

    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Jarvis", fontSize = 22.sp, fontWeight = FontWeight.Medium, color = JC.muted)
        Spacer(Modifier.weight(1f))
        Orb()
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoCard("🔋 Battery", "${battery.percent}%" + if (battery.charging) " ⚡" else "", Modifier.weight(1f))
            InfoCard("🌡 Temperature", "${"%.1f".format(battery.tempC)}°C", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        val w = weather
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoCard("☁️ Weather", if (w != null) "${w.tempC}°C ${w.label}" else "Tap to allow location", Modifier.weight(1f)) {
                if (w == null) locLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
            InfoCard("💨 Wind", if (w != null) "${w.windKmh} km/h" else "—", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun InfoCard(title: String, value: String, modifier: Modifier, onClick: () -> Unit = {}) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(20.dp), color = JC.card) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = JC.muted, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Medium)
        }
    }
}
