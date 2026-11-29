package com.jarvis.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.jarvis.app.data.Prefs

private data class Tab(val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("Home", Icons.Filled.Home),
    Tab("Chat", Icons.Filled.Email),
    Tab("Models", Icons.Filled.Build),
    Tab("Settings", Icons.Filled.Settings)
)

@Composable
fun JarvisApp() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs.get(ctx) }
    var onboarded by remember { mutableStateOf(prefs.onboarded) }
    var tab by rememberSaveable { mutableIntStateOf(0) }

    if (!onboarded) {
        Onboarding { onboarded = true; tab = 0 }
        return
    }

    Scaffold(
        containerColor = JC.bg,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF1C1C1E)) {
                tabs.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { tab = i },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = JC.text, selectedTextColor = JC.text,
                            unselectedIconColor = JC.muted, unselectedTextColor = JC.muted,
                            indicatorColor = Color(0xFF2C2C2E)
                        )
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().background(JC.bg).padding(pad)) {
            when (tab) {
                0 -> HomeScreen()
                1 -> ChatScreen()
                2 -> ModelsScreen()
                else -> SettingsScreen(onRerunSetup = { prefs.onboarded = false; onboarded = false })
            }
        }
    }
}
