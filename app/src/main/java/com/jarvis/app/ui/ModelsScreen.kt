package com.jarvis.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.jarvis.app.data.AiModel
import com.jarvis.app.data.Prefs
import com.jarvis.app.data.Presets
import java.util.UUID

@Composable
fun ModelsScreen() {
    val prefs = Prefs.get(LocalContext.current)
    val models = remember { mutableStateListOf<AiModel>().also { it.addAll(prefs.models()) } }
    var primary by remember { mutableStateOf(prefs.primaryId) }
    var backup by remember { mutableStateOf(prefs.backupId) }

    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("AI Models", style = MaterialTheme.typography.headlineSmall) }

        items(models, key = { it.id }) { m ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(m.name + "  (${m.model})", style = MaterialTheme.typography.titleMedium)
                    Text(m.baseUrl, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(primary == m.id, { primary = m.id; prefs.primaryId = m.id }, { Text("Primary") })
                        FilterChip(backup == m.id, { backup = m.id; prefs.backupId = m.id }, { Text("Backup") })
                        TextButton({
                            models.remove(m); prefs.saveModels(models.toList())
                            if (primary == m.id) { primary = ""; prefs.primaryId = "" }
                            if (backup == m.id) { backup = ""; prefs.backupId = "" }
                        }) { Text("Delete") }
                    }
                }
            }
        }

        item {
            Text("Add model / Custom AI", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Presets.list.forEach { (n, u, m) ->
                    AssistChip({ name = n; url = u; model = m }, { Text(n) })
                }
            }
        }
        item { OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true) }
        item { OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), label = { Text("Base URL") }, singleLine = true) }
        item { OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(), label = { Text("Model name") }, singleLine = true) }
        item {
            OutlinedTextField(key, { key = it }, Modifier.fillMaxWidth(), label = { Text("API key") },
                singleLine = true, visualTransformation = PasswordVisualTransformation())
        }
        item {
            Button(onClick = {
                if (name.isNotBlank() && url.isNotBlank() && key.isNotBlank() && model.isNotBlank()) {
                    val m = AiModel(UUID.randomUUID().toString(), name.trim(), url.trim(), key.trim(), model.trim())
                    models.add(m); prefs.saveModels(models.toList())
                    if (primary.isBlank()) { primary = m.id; prefs.primaryId = m.id }
                    name = ""; url = ""; key = ""; model = ""
                }
            }) { Text("Add") }
        }
    }
}
