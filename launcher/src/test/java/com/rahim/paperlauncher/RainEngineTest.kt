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
        repeat(10) { engine.step(.03f,300f,700f,listOf(card),0f,1f) }
        assertTrue(engine.beads.isEmpty())
        assertEquals(1, engine.drops.size)
        assertTrue(engine.drops.single().y > card.bottom)
        assertTrue(engine.drops.single().runoff)
        assertTrue(engine.drops.single().vy > 28f)
    }
    @Test fun longSimulationIsBoundedAndResettable() {
        val engine = RainEngine()
        repeat(18000) { engine.step(1f/60,360f,800f,listOf(card),1f,1f) }
        assertTrue(engine.drops.size <= 300)
        assertTrue(engine.beads.size <= 180)
        assertTrue(engine.splashes.size <= 500)
        assertTrue(engine.contacts.size <= 80)
        assertTrue(engine.trails.size <= 400)
        engine.clear()
        assertTrue(engine.drops.isEmpty() && engine.beads.isEmpty() && engine.splashes.isEmpty() && engine.contacts.isEmpty() && engine.trails.isEmpty())
    }
    @Test fun lowerRowsReceiveAttenuatedRain() {
        val engine = RainEngine(22)
        val rows = listOf(card,card.copy(id="middle",top=280f,bottom=340f),card.copy(id="bottom",top=460f,bottom=520f))
        repeat(7200) { engine.step(1f/60,150f,700f,rows,1f,1f) }
        val upper=engine.impactsBySurface["card"] ?: 0
        val lower=engine.impactsBySurface["bottom"] ?: 0
        assertTrue("Lower rows must not be completely shielded",lower>0)
        assertTrue("Upper row must still get more rain",upper>lower)
    }
    @Test fun windAffectsOnlyRainDirectionAndRunoffAccelerates() {
        val engine=RainEngine()
        engine.drops += RainDrop(50f,0f,0f,300f,1f)
        engine.drops += RainDrop(100f,0f,0f,28f,1f,runoff=true)
        engine.step(.03f,300f,700f,emptyList(),0f,1f,.18f)
        assertTrue(engine.drops[0].x>50f)
        assertTrue(engine.drops[1].vy>28f)
        val vertical=RainEngine()
        vertical.drops += RainDrop(50f,0f,5f,300f,1f)
        vertical.step(.03f,300f,700f,emptyList(),0f,1f,0f)
        assertEquals(50f,vertical.drops.single().x,.0001f)
    }
    @Test fun smallBeadsStayPinnedAndEvaporate() {
        val engine=RainEngine()
        engine.beads += Bead("card",.5f,.3f,.5f,life=.1f)
        engine.step(.03f,300f,700f,listOf(card),0f,1f)
        assertEquals(.3f,engine.beads.single().y,.0001f)
        repeat(5) { engine.step(.03f,300f,700f,listOf(card),0f,1f) }
        assertTrue(engine.beads.isEmpty())
    }

    @Test fun contactCrownComesOnlyFromImpactAndFollowsSurface() {
        val engine=RainEngine()
        engine.step(.016f,300f,700f,listOf(card),0f,1f)
        assertTrue(engine.contacts.isEmpty())
        engine.drops+=RainDrop(70f,99f,0f,350f,1.2f)
        engine.step(.016f,300f,700f,listOf(card),0f,1f)
        assertEquals("card",engine.contacts.single().surface)
        assertTrue(engine.wetEdges.getValue("card")>0)
        engine.step(.016f,300f,700f,emptyList(),0f,1f)
        assertTrue(engine.contacts.isEmpty())
    }
    @Test fun slidingLeavesTrailsAndHangingPrecedesDetachment() {
        val engine=RainEngine()
        engine.beads+=Bead("card",.5f,.5f,2.3f)
        repeat(15){engine.step(.03f,300f,700f,listOf(card),0f,1f)}
        assertTrue(engine.trails.isNotEmpty())
        engine.beads.clear();engine.beads+=Bead("card",.5f,.99f,2.5f)
        engine.step(.03f,300f,700f,listOf(card),0f,1f)
        assertTrue(engine.beads.single().hanging>0f)
        assertTrue(engine.drops.isEmpty())
        repeat(10){engine.step(.03f,300f,700f,listOf(card),0f,1f)}
        assertTrue(engine.drops.any {it.runoff})
    }

    @Test fun cornerRunoffUsesRoundedEdgeNotBoundingBox() {
        val engine=RainEngine()
        engine.beads+=Bead("card",.02f,.94f,2.5f)
        repeat(20){if(engine.drops.isEmpty())engine.step(.02f,300f,700f,listOf(card),0f,1f)}
        assertEquals(1,engine.drops.size)
        assertTrue("Runoff at a corner must detach at the curved boundary",engine.drops.single().y<card.bottom)
    }

}
