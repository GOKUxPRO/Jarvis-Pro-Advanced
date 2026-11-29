package com.jarvis.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Cyan = Color(0xFF00E5FF)
private val Blue = Color(0xFF2979FF)

/** Animated Jarvis orb: pulsing core, glow, rotating arcs, dashed ring, orbiting particles. */
@Composable
fun Orb(modifier: Modifier = Modifier, active: Boolean = false) {
    val t = rememberInfiniteTransition(label = "orb")
    val pulse by t.animateFloat(
        0.92f, 1.08f,
        infiniteRepeatable(tween(if (active) 600 else 2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(8000, easing = LinearEasing)), label = "rot")
    val rot2 by t.animateFloat(360f, 0f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "rot2")

    Canvas(modifier.size(280.dp)) {
        val c = center
        val r = size.minDimension / 2

        drawCircle(Brush.radialGradient(listOf(Cyan.copy(alpha = 0.30f), Color.Transparent), c, r), radius = r)

        val core = r * 0.55f * pulse
        drawCircle(
            Brush.radialGradient(listOf(Color.White, Cyan, Blue.copy(alpha = 0.6f), Color.Transparent), c, core),
            radius = core
        )

        rotate(rot, c) {
            val d = r * 1.6f
            val tl = Offset(c.x - d / 2, c.y - d / 2)
            drawArc(Cyan, 0f, 80f, false, tl, Size(d, d), style = Stroke(5f, cap = StrokeCap.Round))
            drawArc(Cyan, 180f, 80f, false, tl, Size(d, d), style = Stroke(5f, cap = StrokeCap.Round))
        }
        rotate(rot2, c) {
            drawCircle(
                Blue.copy(alpha = 0.8f), radius = r * 0.92f,
                style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 16f)))
            )
        }
        for (i in 0 until 6) {
            val a = (rot * 2 + i * 60) * PI / 180
            val rr = r * 0.78f
            drawCircle(Color.White.copy(alpha = 0.9f), 4f, Offset(c.x + rr * cos(a).toFloat(), c.y + rr * sin(a).toFloat()))
        }
    }
}
