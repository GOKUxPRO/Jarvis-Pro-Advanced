package com.jarvis.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jarvis.app.data.OrbState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Cyan = Color(0xFF22D3EE)
private val Blue = Color(0xFF4F7CFF)
private val Violet = Color(0xFFA78BFA)

private fun blob(c: Offset, r: Float, amp: Float, t: Float, k1: Int, k2: Int): Path {
    val p = Path()
    val n = 96
    for (i in 0..n) {
        val a = (i.toFloat() / n) * (2f * PI.toFloat())
        val rad = r * (1f + amp * (0.6f * sin(k1 * a + t) + 0.4f * sin(k2 * a - t * 1.3f)))
        val x = c.x + rad * cos(a)
        val y = c.y + rad * sin(a)
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

/**
 * Living orb: 3 morphing glow blobs (additive blend), breathing core, orbit rings, particles.
 * Listening = ripples, Thinking = fast spin, Speaking = big wobble.
 */
@Composable
fun Orb(state: OrbState, modifier: Modifier = Modifier, size: Dp = 300.dp) {
    val amp by animateFloatAsState(
        when (state) { OrbState.Idle -> 0.06f; OrbState.Listening -> 0.13f; OrbState.Thinking -> 0.10f; OrbState.Speaking -> 0.22f },
        tween(700), label = "amp"
    )
    val speed by animateFloatAsState(
        when (state) { OrbState.Idle -> 0.55f; OrbState.Listening -> 1.1f; OrbState.Thinking -> 2.6f; OrbState.Speaking -> 1.8f },
        tween(700), label = "speed"
    )
    val speedNow = rememberUpdatedState(speed)
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { n ->
                if (last != 0L) phase += (n - last) / 1e9f * speedNow.value
                last = n
            }
        }
    }
    val listening = state == OrbState.Listening

    Canvas(modifier.size(size)) {
        val c = center
        val bigR = this.size.minDimension / 2
        val base = bigR * 0.46f * (1f + 0.03f * sin(phase * 1.4f))

        drawCircle(Brush.radialGradient(listOf(Cyan.copy(alpha = 0.20f), Violet.copy(alpha = 0.08f), Color.Transparent), c, bigR), radius = bigR)

        if (listening) {
            val rp = (phase * 0.45f) % 1f
            for (k in 0..1) {
                val q = (rp + k * 0.5f) % 1f
                drawCircle(Cyan.copy(alpha = (1f - q) * 0.35f), radius = base * (1.05f + q * 0.95f), style = Stroke(2.5f))
            }
        }

        val palettes = listOf(
            listOf(Cyan, Blue, Violet, Cyan),
            listOf(Violet, Cyan, Blue, Violet),
            listOf(Blue, Violet, Cyan, Blue)
        )
        for (i in 0 until 3) {
            val path = blob(c, base * (1f + i * 0.07f), amp * (1f + i * 0.3f), phase * (1f + i * 0.35f) + i * 2f, 2 + i, 3 + i)
            rotate(phase * (18f + i * 14f) * (if (i % 2 == 0) 1f else -1f), c) {
                drawPath(path, Brush.sweepGradient(palettes[i], c), alpha = 0.55f - i * 0.08f, blendMode = BlendMode.Plus)
            }
        }

        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.95f), Cyan.copy(alpha = 0.5f), Color.Transparent), c, base * 0.85f),
            radius = base * 0.85f
        )

        rotate(phase * 28f, c) {
            val d = bigR * 1.62f
            val tl = Offset(c.x - d / 2, c.y - d / 2)
            drawArc(Cyan.copy(alpha = 0.9f), 0f, 70f, false, tl, Size(d, d), style = Stroke(4f, cap = StrokeCap.Round))
            drawArc(Violet.copy(alpha = 0.9f), 180f, 70f, false, tl, Size(d, d), style = Stroke(4f, cap = StrokeCap.Round))
        }
        rotate(-phase * 16f, c) {
            drawCircle(Blue.copy(alpha = 0.55f), radius = bigR * 0.93f,
                style = Stroke(1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 16f))))
        }
        for (i in 0 until 7) {
            val a = phase * 0.9f + i * (2f * PI.toFloat() / 7f)
            val rr = bigR * (0.80f + 0.05f * sin(phase * 2f + i))
            drawCircle(Color.White.copy(alpha = 0.85f), 3.2f, Offset(c.x + rr * cos(a), c.y + rr * sin(a)))
        }
    }
}
