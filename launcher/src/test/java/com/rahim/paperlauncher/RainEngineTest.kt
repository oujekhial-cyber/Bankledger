package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test

class RainEngineTest {
    private val card = RainSurface("card", 0f, 100f, 150f, 160f, 14f)
    @Test fun sweptImpactProducesSplashAndWetness() {
        val engine = RainEngine()
        engine.drops += RainDrop(70f, 99f, 0f, 400f, 1.5f)
        engine.step(1f/60, 300f, 700f, listOf(card), 0f, 1f)
        assertEquals(1, engine.impacts)
        assertTrue(engine.drops.isEmpty())
        assertTrue(engine.splashes.isNotEmpty())
        assertEquals("card", engine.beads.single().surface)
    }
    @Test fun missedCardDoesNotCollide() {
        val engine = RainEngine()
        engine.drops += RainDrop(200f, 99f, 0f, 400f, 1f)
        engine.step(1f/60, 300f, 700f, listOf(card), 0f, 1f)
        assertEquals(0, engine.impacts)
    }
    @Test fun removedCardReleasesWetState() {
        val engine = RainEngine()
        engine.beads += Bead("card", .5f, .2f, 1f)
        engine.step(.016f,300f,700f,emptyList(),0f,1f)
        assertTrue(engine.beads.isEmpty())
    }
    @Test fun runoffAndEvaporation() {
        val engine = RainEngine()
        engine.beads += Bead("card", .5f, .9999f, 3f)
        engine.step(.03f,300f,700f,listOf(card),0f,1f)
        assertTrue(engine.beads.isEmpty())
        assertEquals(1, engine.drops.size)
        assertTrue(engine.drops.single().y > card.bottom)
    }
    @Test fun longSimulationIsBoundedAndResettable() {
        val engine = RainEngine()
        repeat(18000) { engine.step(1f/60,360f,800f,listOf(card),1f,1f) }
        assertTrue(engine.drops.size <= 300)
        assertTrue(engine.beads.size <= 180)
        assertTrue(engine.splashes.size <= 650)
        engine.clear()
        assertTrue(engine.drops.isEmpty() && engine.beads.isEmpty() && engine.splashes.isEmpty())
    }
}
