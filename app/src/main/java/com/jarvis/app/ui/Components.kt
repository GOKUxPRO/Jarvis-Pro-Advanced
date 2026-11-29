package com.jarvis.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object JC {
    val bg = Color(0xFF0F0F0F)
    val card = Color(0xFF1A1A1B)
    val chip = Color(0xFF1F1F20)
    val box = Color(0xFF202022)
    val line = Color(0xFF2E2E30)
    val text = Color(0xFFF2F2F2)
    val muted = Color(0xFF8E8E93)
    val ok = Color(0xFF4CC38A)
    val dark = Color(0xFF111111)
    val accent = Color(0xFF22D3EE)
}

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = JC.text, onPrimary = JC.dark,
            background = JC.bg, onBackground = JC.text,
            surface = JC.card, onSurface = JC.text,
            surfaceVariant = JC.chip, onSurfaceVariant = JC.muted,
            outline = JC.line, secondaryContainer = Color(0xFF2C2C2E), onSecondaryContainer = JC.text
        ),
        content = content
    )
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick, modifier.fillMaxWidth().height(56.dp), enabled = enabled, shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = JC.text, contentColor = JC.dark,
            disabledContainerColor = JC.chip, disabledContentColor = JC.muted
        )
    ) { Text(text, fontSize = 17.sp, fontWeight = FontWeight.Medium) }
}

@Composable
fun SoftButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick, modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = JC.chip, contentColor = JC.text)
    ) { Text(text, fontSize = 17.sp, fontWeight = FontWeight.Medium) }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(12.dp),
        color = if (selected) JC.text else JC.chip,
        contentColor = if (selected) JC.dark else JC.text,
        border = if (selected) null else BorderStroke(1.dp, JC.line)
    ) { Text(text, Modifier.padding(horizontal = 18.dp, vertical = 12.dp), fontSize = 16.sp, fontWeight = FontWeight.Medium) }
}

@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(title, color = JC.muted, fontSize = 15.sp, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
        Surface(shape = RoundedCornerShape(24.dp), color = JC.card, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
        }
    }
}

@Composable
fun ToggleRow(title: String, desc: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f).padding(end = 12.dp), fontSize = 17.sp)
            Switch(
                checked, onChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = JC.dark, checkedTrackColor = JC.text, checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = JC.muted, uncheckedTrackColor = JC.chip, uncheckedBorderColor = JC.line
                )
            )
        }
        if (desc != null) Text(desc, color = JC.muted, fontSize = 14.sp, lineHeight = 20.sp,
            modifier = Modifier.padding(top = 4.dp, end = 70.dp))
    }
}

@Composable
fun IconBox(size: Dp = 64.dp, content: @Composable () -> Unit) {
    Box(Modifier.size(size).background(JC.box, RoundedCornerShape(size / 3.2f)), contentAlignment = Alignment.Center) { content() }
}

@Composable
fun StatusRow(icon: ImageVector, title: String, desc: String, ok: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent, shape = RoundedCornerShape(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconBox(52.dp) { Icon(icon, null, tint = JC.text, modifier = Modifier.size(24.dp)) }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(title, fontSize = 17.sp)
                Text(desc, color = JC.muted, fontSize = 14.sp)
            }
            if (ok) Icon(JIcons.Check, "On", tint = JC.ok, modifier = Modifier.size(26.dp))
            else Text("Allow", color = JC.muted, fontSize = 15.sp)
        }
    }
}
