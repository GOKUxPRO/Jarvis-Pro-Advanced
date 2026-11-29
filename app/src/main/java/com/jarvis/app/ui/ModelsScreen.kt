package com.jarvis.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.app.data.AiModel
import com.jarvis.app.data.Prefs
import com.jarvis.app.data.Presets
import java.util.UUID

@Composable
fun ModelsScreen() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs.get(ctx) }
    var models by remember { mutableStateOf(prefs.models()) }
    var primary by remember { mutableStateOf(prefs.primaryId) }
    var useBackup by remember { mutableStateOf(prefs.useBackup) }
    var editing by remember { mutableStateOf<AiModel?>(null) }
    var adding by remember { mutableStateOf(false) }
    fun reload() { models = prefs.models(); primary = prefs.primaryId }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Models", fontSize = 36.sp, fontWeight = FontWeight.Medium)
        Text("Jarvis uses your primary model (star). Tap a model to edit it or make it primary.", color = JC.muted, fontSize = 17.sp)

        if (models.isEmpty()) {
            Surface(shape = RoundedCornerShape(24.dp), color = JC.card, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    IconBox(52.dp) { Icon(JIcons.Chip, null, tint = JC.text, modifier = Modifier.size(26.dp)) }
                    Spacer(Modifier.height(16.dp))
                    Text("No models yet", fontSize = 20.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Add OpenAI, DeepSeek, Groq, Claude, or a model running on your own computer with LM Studio or Ollama.",
                        color = JC.muted, fontSize = 16.sp, textAlign = TextAlign.Center)
                }
            }
            PrimaryButton("Add your first model", { adding = true })
        } else {
            models.forEach { m ->
                Surface(onClick = { editing = m }, shape = RoundedCornerShape(20.dp), color = JC.card, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(m.name, fontSize = 18.sp)
                            Text(m.model, color = JC.muted, fontSize = 14.sp)
                        }
                        if (m.id == primary) Icon(JIcons.Star, "Primary", tint = JC.text, modifier = Modifier.size(22.dp))
                    }
                }
            }
            SoftButton("Add another model", { adding = true })
        }

        Surface(shape = RoundedCornerShape(24.dp), color = JC.card, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                ToggleRow("Use backup models",
                    "If the primary model can't be reached (offline, out of credit, server down), Jarvis carries on with your other models, top to bottom.",
                    useBackup) { useBackup = it; prefs.useBackup = it }
            }
        }
    }

    if (adding) ModelEditDialog(null, { prefs.upsertModel(it); reload(); adding = false }, { adding = false })
    editing?.let { m ->
        ModelEditDialog(m,
            onSave = { prefs.upsertModel(it); reload(); editing = null },
            onDismiss = { editing = null },
            onDelete = { prefs.deleteModel(m.id); reload(); editing = null },
            onMakePrimary = { prefs.primaryId = m.id; reload(); editing = null })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelEditDialog(
    initial: AiModel?,
    onSave: (AiModel) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onMakePrimary: (() -> Unit)? = null
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var url by remember { mutableStateOf(initial?.baseUrl ?: "") }
    var model by remember { mutableStateOf(initial?.model ?: "") }
    var key by remember { mutableStateOf(initial?.apiKey ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss, containerColor = JC.card,
        title = { Text(if (initial == null) "Add a model" else "Edit model") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (initial == null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Presets.list.forEach { (n, u, m) -> Chip(n, name == n) { name = n; url = u; model = m } }
                    }
                }
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true)
                OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), label = { Text("Base URL") }, singleLine = true)
                OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(), label = { Text("Model name") }, singleLine = true)
                OutlinedTextField(key, { key = it }, Modifier.fillMaxWidth(), label = { Text("API key (optional for local)") },
                    singleLine = true, visualTransformation = PasswordVisualTransformation())
            }
        },
        confirmButton = {
            TextButton({
                if (name.isNotBlank() && url.isNotBlank() && model.isNotBlank())
                    onSave(AiModel(initial?.id ?: UUID.randomUUID().toString(), name.trim(), url.trim(), key.trim(), model.trim()))
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                onMakePrimary?.let { TextButton(it) { Text("Make primary") } }
                onDelete?.let { TextButton(it) { Text("Delete", color = Color(0xFFFF6B6B)) } }
                TextButton(onDismiss) { Text("Cancel", color = JC.muted) }
            }
        }
    )
}
