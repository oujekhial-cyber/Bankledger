package com.rahim.paperlauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity

@Composable
internal fun RainLayer(surfaces: List<RainSurface>, running: Boolean, intensity: Float, speed: Float) {
    val engine = remember { RainEngine(System.nanoTime().toInt()) }
    val currentSurfaces by rememberUpdatedState(surfaces)
    val currentIntensity by rememberUpdatedState(intensity)
    val currentSpeed by rememberUpdatedState(speed)
    val density = LocalDensity.current.density
    var viewport by remember { mutableStateOf(Size.Zero) }
    var frame by remember { mutableIntStateOf(0) }
    LaunchedEffect(running) {
        engine.clear()
        frame++
        if (running) {
            var previous = 0L
            while (true) {
                withFrameNanos { now ->
                    if (previous != 0L) {
                        val dt = (now - previous) / 1_000_000_000f
                        if (dt < .15f) engine.step(dt, viewport.width / density, viewport.height / density,
                            currentSurfaces, currentIntensity, currentSpeed)
                    }
                    previous = now
                    frame++
                }
            }
        }
    }
    // Canvas has no pointer handler: app cards remain directly tappable.
    Canvas(Modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE") val invalidation = frame
        if (viewport != size) viewport = size
        if (!running) return@Canvas
        scale(density, density, pivot = Offset.Zero) {
            for (drop in engine.drops) {
                val alpha = (.18f + drop.radius * .24f).coerceIn(0f, .75f)
                drawLine(Color(0xFFD9E8F8).copy(alpha = alpha), Offset(drop.x, drop.y),
                    Offset(drop.x - drop.vx * .025f, drop.y - drop.radius * 8f), drop.radius * .65f, StrokeCap.Round)
            }
            for (p in engine.splashes) {
                val fade = (p.life / p.duration).coerceIn(0f, 1f)
                drawCircle(Color.White.copy(alpha = fade * .85f), p.radius * fade, Offset(p.x, p.y))
            }
            val byId = surfaces.associateBy { it.id }
            for (b in engine.beads) {
                val s = byId[b.surface] ?: continue
                val x = s.left + b.x * (s.right - s.left)
                val y = s.top + b.y * (s.bottom - s.top)
                val fade = (b.life / 2f).coerceIn(0f, 1f)
                drawOval(Color(0xFFB7D5EB).copy(alpha = .25f * fade), Offset(x-b.radius,y-b.radius), Size(b.radius*2, b.radius*2.5f))
                drawCircle(Color.White.copy(alpha = .85f * fade), b.radius*.32f, Offset(x-b.radius*.3f,y-b.radius*.4f))
            }
        }
    }
}
