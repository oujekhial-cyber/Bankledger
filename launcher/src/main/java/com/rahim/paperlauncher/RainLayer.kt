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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity

@Composable
internal fun RainLayer(surfaces: List<RainSurface>, running: Boolean, intensity: Float, speed: Float, slant: Float = 0f, contrast: Float = 1.25f) {
    val engine = remember { RainEngine(System.nanoTime().toInt()) }
    val currentSurfaces by rememberUpdatedState(surfaces)
    val currentIntensity by rememberUpdatedState(intensity)
    val currentSpeed by rememberUpdatedState(speed)
    val currentSlant by rememberUpdatedState(slant)
    val water = remember { WaterPainter() }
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
                            currentSurfaces, currentIntensity, currentSpeed, currentSlant)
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
            water.begin()
            for (drop in engine.drops) {
                if (drop.runoff) {
                    // Runoff is a compact accelerating water bead, NEVER a rain streak.
                    water.paint(this, drop.x, drop.y, drop.radius,
                        (1f + drop.vy/900f).coerceAtMost(1.65f), .7f*contrast)
                } else {
                    val exposure = .012f
                    val alpha = (.12f + drop.radius * .22f).coerceIn(0f, .5f)
                    drawLine(Color(0xFFD9E8F8).copy(alpha = (alpha*contrast).coerceAtMost(.8f)), Offset(drop.x, drop.y),
                        Offset(drop.x-drop.vx*exposure,drop.y-drop.vy*exposure),
                        (drop.radius*.65f).coerceIn(.45f,.8f),StrokeCap.Round)
                }
            }
            for (p in engine.splashes) {
                val fade = (p.life / p.duration).coerceIn(0f, 1f)
                drawCircle(Color.White.copy(alpha = (fade * .65f * contrast).coerceAtMost(1f)), p.radius * fade, Offset(p.x, p.y))
            }
            val byId = surfaces.associateBy { it.id }
            for (b in engine.beads) {
                val s = byId[b.surface] ?: continue
                val x = s.left + b.x * (s.right - s.left)
                val y = s.top + b.y * (s.bottom - s.top)
                val fade = (b.life / 2f).coerceIn(0f, 1f)
                val path = androidx.compose.ui.graphics.Path().apply {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(
                        androidx.compose.ui.geometry.Rect(s.left,s.top,s.right,s.bottom),
                        androidx.compose.ui.geometry.CornerRadius(s.radius,s.radius)))
                }
                clipPath(path) {
                    water.paint(this,x,y,b.radius,1f+(b.velocity/70f).coerceAtMost(.4f),fade*.8f*contrast)
                }
            }
        }
    }
}
