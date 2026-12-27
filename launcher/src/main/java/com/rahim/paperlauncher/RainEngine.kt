package com.rahim.paperlauncher

import kotlin.math.*
import kotlin.random.Random

internal data class RainSurface(val id: String, val left: Float, val top: Float, val right: Float, val bottom: Float, val radius: Float) {
    fun edge(x: Float): Float {
        val r = min(radius, (right - left) / 2).coerceAtLeast(0f)
        val d = when { x < left + r -> left + r - x; x > right - r -> x - (right - r); else -> 0f }
        return top + r - sqrt(max(0f, r * r - d * d))
    }
}
internal data class RainDrop(var x: Float, var y: Float, var vx: Float, var vy: Float, val radius: Float,
    val runoff: Boolean = false, var age: Float = 0f)
internal data class Splash(var x: Float, var y: Float, var vx: Float, var vy: Float, val radius: Float, var life: Float, val duration: Float)
internal data class Bead(val surface: String, var x: Float, var y: Float, var radius: Float, var life: Float = 6f,
    var velocity: Float = 0f, var hanging: Float = 0f, val phase: Float = 0f)
internal class RainEngine(seed: Int = 7) {
    private val random = Random(seed)
    val drops = mutableListOf<RainDrop>()
    val splashes = mutableListOf<Splash>()
    val beads = mutableListOf<Bead>()
    val impactsBySurface = mutableMapOf<String, Int>()
    var impacts = 0; private set
    private var spawn = 0f
    private var elapsed = 0f
    private val localFlux = mutableMapOf<String, Float>()
    private fun range(low: Float, high: Float) = low + random.nextFloat() * (high - low)
    fun clear() { drops.clear(); splashes.clear(); beads.clear(); localFlux.clear(); impactsBySurface.clear(); spawn = 0f }
    fun step(seconds: Float, width: Float, height: Float, surfaces: List<RainSurface>, intensity: Float, speed: Float, slant: Float = 0f) {
        if (width <= 0 || height <= 0) return
        val dt = seconds.coerceIn(0f, 1f / 30f)
        val rate = intensity.coerceIn(0f, 1f)
        val wind = slant.coerceIn(-.4f, .4f)
        elapsed += dt
        val visible = surfaces.filter { it.bottom > 0 && it.top < height && it.right > it.left && it.bottom > it.top }
        val byId = visible.associateBy { it.id }
        impactsBySurface.keys.retainAll(byId.keys)
        localFlux.keys.retainAll(byId.keys)
        spawn += dt * rate * 95f
        while (spawn >= 1f && drops.size < 300) {
            spawn--
            val vy = range(230f, 460f)
            drops += RainDrop(range(-width*.1f, width*1.1f), -18f, vy * wind, vy, range(.35f, 1.05f))
        }
        spawn = spawn.coerceAtMost(1f)
        // Screen-space rain volume: lower depth planes receive attenuated flux rather than
        // every column being completely occluded by the first 2D card. Still real swept hits.
        for (s in visible) {
            val blockers = visible.count { it.id != s.id && it.top < s.top - 3f && it.right > s.left && it.left < s.right }
            val attenuation = .38f / (1f + blockers * .75f + (s.top / height).coerceAtLeast(0f))
            var flux = (localFlux[s.id] ?: 0f) + dt * rate * (s.right-s.left) * .07f * attenuation
            while (flux >= 1f && drops.size < 300) {
                flux--
                val vy = range(210f, 330f)
                val distance = range(7f, 20f)
                val x = range(s.left+2f, s.right-2f)
                drops += RainDrop(x - distance*wind, s.edge(x)-distance, vy*wind, vy, range(.3f,.75f))
            }
            localFlux[s.id] = flux.coerceAtMost(1f)
        }
        val runoff = mutableListOf<RainDrop>()
        val iterator = drops.iterator()
        while (iterator.hasNext()) {
            val d = iterator.next()
            d.age += dt
            if (d.runoff) { d.vy += 620f * dt; d.vx += (wind*35f-d.vx) * dt }
            else d.vx = d.vy * wind
            val oldY = d.y; val oldX = d.x
            val multiplier = if (d.runoff) 1f else speed.coerceIn(.3f,2f)
            d.x += d.vx * dt * multiplier; d.y += d.vy * dt * multiplier
            var hit: RainSurface? = null
            var first = 2f
            for (s in visible) {
                // Solve segment/top-boundary intersection, refining x for oblique motion.
                var t = (s.top-oldY)/(d.y-oldY).coerceAtLeast(.001f)
                repeat(4) {
                    val x = oldX + (d.x-oldX)*t.coerceIn(0f,1f)
                    t = (s.edge(x)-oldY)/(d.y-oldY).coerceAtLeast(.001f)
                }
                val x = oldX + (d.x-oldX)*t
                if (t in 0f..1f && x in s.left..s.right && t < first) { first = t; hit = s }
            }
            val s = hit
            if (s != null) {
                val x = oldX+(d.x-oldX)*first; val y = s.edge(x)
                impacts++; impactsBySurface[s.id] = (impactsBySurface[s.id] ?: 0)+1
                val energy = (d.vy/350f).coerceIn(.4f,1.4f) * d.radius
                repeat((3+energy*4).toInt()) {
                    if (splashes.size < 500) {
                        val duration = range(.12f,.38f)
                        splashes += Splash(x,y,range(-50f,50f)*energy + d.vx*.1f,range(-80f,-20f)*energy,
                            range(.25f,.65f),duration,duration)
                    }
                }
                if (beads.size < 150) beads += Bead(s.id,(x-s.left)/(s.right-s.left),(y-s.top)/(s.bottom-s.top),
                    (d.radius*.65f).coerceIn(.3f,1.5f),range(3.5f,7f),phase=range(0f,6.28f))
                iterator.remove()
            } else if (d.y > height+25 || d.x < -width*.2f || d.x > width*1.2f) iterator.remove()
        }
        val particles = splashes.iterator()
        while (particles.hasNext()) {
            val p = particles.next()
            p.life -= dt; p.vy += 260f*dt; p.x += p.vx*dt; p.y += p.vy*dt
            if (p.life <= 0) particles.remove()
        }
        val wet = beads.iterator()
        while (wet.hasNext()) {
            val b = wet.next(); val s = byId[b.surface]
            b.life -= dt
            if (s == null || b.life <= 0) { wet.remove(); continue }
            b.radius = (b.radius - dt*.018f).coerceAtLeast(.15f)
            // Small beads pin to the surface. Larger merged beads overcome surface tension,
            // accelerate and meander, instead of marching down at a constant velocity.
            val target = if (b.radius < .95f) 0f else (b.radius-.85f)*12f
            b.velocity += (target-b.velocity)*dt*3f
            b.y += b.velocity*dt/(s.bottom-s.top)
            b.x = (b.x + sin(elapsed*2.2f+b.phase)*b.velocity*dt*.06f/(s.right-s.left)).coerceIn(.02f,.98f)
            if (b.y >= .99f) {
                b.y = .995f; b.hanging += dt
                if (b.hanging > .10f) {
                    runoff += RainDrop(s.left+b.x*(s.right-s.left),s.bottom+b.radius+1f,wind*8f,28f,b.radius.coerceAtMost(2f),true)
                    wet.remove()
                }
            }
        }
        for (i in beads.indices.reversed()) {
            if (i >= beads.size) continue
            val a = beads[i]; val s = byId[a.surface] ?: continue
            for (j in 0 until i) {
                val b = beads[j]
                if (a.surface == b.surface && hypot((a.x-b.x)*(s.right-s.left),(a.y-b.y)*(s.bottom-s.top)) < a.radius+b.radius) {
                    val massA = a.radius*a.radius; val massB = b.radius*b.radius
                    b.x = (a.x*massA+b.x*massB)/(massA+massB)
                    b.y = (a.y*massA+b.y*massB)/(massA+massB)
                    b.radius = sqrt(massA+massB).coerceAtMost(2.3f)
                    b.life = max(a.life,b.life); beads.removeAt(i); break
                }
            }
        }
        drops.addAll(runoff.take((300-drops.size).coerceAtLeast(0)))
    }
}
