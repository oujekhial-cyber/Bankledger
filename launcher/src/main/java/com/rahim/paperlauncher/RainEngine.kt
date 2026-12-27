package com.rahim.paperlauncher

import kotlin.math.*
import kotlin.random.Random

/** Logical dp coordinates. No Android dependency: deterministic, unit-testable simulation. */
internal data class RainSurface(val id: String, val left: Float, val top: Float, val right: Float, val bottom: Float, val radius: Float) {
    fun edge(x: Float): Float {
        val r = min(radius, (right - left) / 2)
        val d = when { x < left + r -> left + r - x; x > right - r -> x - (right - r); else -> 0f }
        return top + r - sqrt(max(0f, r * r - d * d))
    }
}
internal data class RainDrop(var x: Float, var y: Float, val vx: Float, var vy: Float, val radius: Float)
internal data class Splash(var x: Float, var y: Float, var vx: Float, var vy: Float, val radius: Float, var life: Float, val duration: Float)
internal data class Bead(val surface: String, var x: Float, var y: Float, var radius: Float, var life: Float = 7f)
internal class RainEngine(seed: Int = 7) {
    private val random = Random(seed)
    val drops = mutableListOf<RainDrop>()
    val splashes = mutableListOf<Splash>()
    val beads = mutableListOf<Bead>()
    var impacts = 0; private set
    private var spawn = 0f
    private fun range(low: Float, high: Float) = low + random.nextFloat() * (high - low)
    fun clear() { drops.clear(); splashes.clear(); beads.clear(); spawn = 0f }
    fun step(seconds: Float, width: Float, height: Float, surfaces: List<RainSurface>, intensity: Float, speed: Float) {
        if (width <= 0 || height <= 0) return
        val dt = seconds.coerceIn(0f, 1f / 30f)
        spawn += dt * intensity.coerceIn(0f, 1f) * 110f
        while (spawn >= 1f && drops.size < 300) {
            spawn--
            drops += RainDrop(range(0f, width), -20f, range(-12f, 5f), range(180f, 400f), range(.45f, 1.6f))
        }
        spawn = spawn.coerceAtMost(1f)
        val byId = surfaces.associateBy { it.id }
        val iterator = drops.iterator()
        val runoff = mutableListOf<RainDrop>()
        while (iterator.hasNext()) {
            val d = iterator.next()
            val oldY = d.y
            val oldX = d.x
            d.x += d.vx * dt * speed; d.y += d.vy * dt * speed
            // Swept crossing, including rounded top corners; choose first surface along the ray.
            val hit = surfaces.mapNotNull { s ->
                if (d.x < s.left || d.x > s.right) null else {
                    val edge = s.edge(d.x)
                    if (oldY <= edge && d.y >= edge) s to ((edge - oldY) / (d.y - oldY).coerceAtLeast(.001f)) else null
                }
            }.minByOrNull { it.second }
            if (hit != null) {
                val s = hit.first
                val x = oldX + (d.x - oldX) * hit.second
                val y = s.edge(x)
                impacts++
                repeat((4 + d.radius * 3).toInt()) {
                    if (splashes.size < 650) {
                        val duration = range(.18f, .55f)
                        splashes += Splash(x, y, range(-60f, 60f) * d.radius, range(-95f, -25f) * d.radius, range(.4f, 1.2f), duration, duration)
                    }
                }
                if (beads.size < 180) beads += Bead(s.id, (x - s.left) / (s.right - s.left), (y - s.top) / (s.bottom - s.top), d.radius)
                iterator.remove()
            } else if (d.y > height + 30 || d.x < -30 || d.x > width + 30) iterator.remove()
        }
        val particles = splashes.iterator()
        while (particles.hasNext()) {
            val p = particles.next()
            p.life -= dt; p.vy += 220f * dt; p.x += p.vx * dt; p.y += p.vy * dt
            if (p.life <= 0) particles.remove()
        }
        // Beads are attached in card-local normalized coordinates, so they follow scrolling cards.
        val wet = beads.iterator()
        while (wet.hasNext()) {
            val b = wet.next(); val s = byId[b.surface]
            b.life -= dt
            if (s == null || b.life <= 0) { wet.remove(); continue }
            b.y += dt * (.015f + b.radius * b.radius * .009f)
            if (b.y >= 1f) {
                runoff += RainDrop(s.left + b.x * (s.right - s.left), s.bottom + 3f, range(-3f, 3f), 45f, b.radius)
                wet.remove()
            }
        }
        for (i in beads.indices.reversed()) {
            if (i >= beads.size) continue
            val a = beads[i]; val s = byId[a.surface] ?: continue
            for (j in 0 until i) {
                val b = beads[j]
                if (a.surface == b.surface && hypot((a.x-b.x)*(s.right-s.left), (a.y-b.y)*(s.bottom-s.top)) < a.radius+b.radius+1f) {
                    b.radius = sqrt(a.radius*a.radius+b.radius*b.radius).coerceAtMost(4f)
                    b.life = max(a.life,b.life); beads.removeAt(i); break
                }
            }
        }
        drops.addAll(runoff.take((300-drops.size).coerceAtLeast(0)))
    }
}
