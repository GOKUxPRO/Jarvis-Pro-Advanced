package com.jarvis.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jarvis.app.util.DeviceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    var battery by remember { mutableStateOf(DeviceInfo.battery(ctx)) }
    var weather by remember { mutableStateOf<com.jarvis.app.util.WeatherState?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            battery = DeviceInfo.battery(ctx)
            weather = withContext(Dispatchers.IO) { DeviceInfo.weather(ctx) }
            delay(60_000)
        }
    }

    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("J.A.R.V.I.S", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.weight(1f))
        Orb()
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Info("🔋 Battery", "${battery.percent}%" + if (battery.charging) " ⚡" else "")
            Info("🌡 Temp", "${"%.1f".format(battery.tempC)}°C")
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            val w = weather
            Info("☁️ Weather", if (w != null) "${w.tempC}°C ${w.label}" else "Location permission joiye")
            Info("💨 Wind", if (w != null) "${w.windKmh} km/h" else "—")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Info(title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.labelMedium)
        Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}
