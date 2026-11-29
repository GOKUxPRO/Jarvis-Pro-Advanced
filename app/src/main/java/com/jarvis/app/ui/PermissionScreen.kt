package com.jarvis.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

private data class Perm(val label: String, val perm: String?)

private fun perms(): List<Perm> = buildList {
    add(Perm("Microphone (wake word / voice)", Manifest.permission.RECORD_AUDIO))
    add(Perm("Location (weather)", Manifest.permission.ACCESS_FINE_LOCATION))
    add(Perm("Phone calls", Manifest.permission.CALL_PHONE))
    add(Perm("Phone state (incoming call)", Manifest.permission.READ_PHONE_STATE))
    add(Perm("Call log (caller number)", Manifest.permission.READ_CALL_LOG))
    add(Perm("Contacts (caller name)", Manifest.permission.READ_CONTACTS))
    add(Perm("SMS (auto reply)", Manifest.permission.SEND_SMS))
    if (Build.VERSION.SDK_INT >= 33) add(Perm("Notifications", Manifest.permission.POST_NOTIFICATIONS))
    add(Perm("Accessibility (screen control)", null))
}

private fun accessibilityOn(ctx: Context): Boolean {
    val s = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
    return s.contains(ctx.packageName)
}

private fun granted(ctx: Context, p: Perm) =
    if (p.perm == null) accessibilityOn(ctx)
    else ContextCompat.checkSelfPermission(ctx, p.perm) == PackageManager.PERMISSION_GRANTED

@Composable
fun PermissionScreen() {
    val ctx = LocalContext.current
    val list = remember { perms() }
    var tick by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Permission Manager", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list) { p ->
                val on = remember(tick) { granted(ctx, p) }
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(p.label) }
                        Text(if (on) "ON" else "OFF", color = if (on) Color(0xFF00E676) else Color(0xFFFF5252))
                        Spacer(Modifier.width(8.dp))
                        if (!on) TextButton({
                            if (p.perm == null) {
                                ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            } else launcher.launch(p.perm)
                        }) { Text("Allow") }
                        else TextButton({
                            ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }) { Text("Manage") }
                    }
                }
            }
        }
    }
}
