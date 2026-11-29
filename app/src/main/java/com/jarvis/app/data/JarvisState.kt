package com.jarvis.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class OrbState { Idle, Listening, Thinking, Speaking }

/** Shared live state (service <-> UI). */
object JarvisState {
    var orb by mutableStateOf(OrbState.Idle)
    var status by mutableStateOf("")
    var modelProgress by mutableIntStateOf(-1)
}
