package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test

class WeatherEngineTest {
    private val card=RainSurface("card",0f,100f,150f,160f,0f)
    @Test fun snowSettlesOnRealIconEdgeAndRemovedIconsReleaseIt() {
        val scene=WeatherEngine("snow")
        scene.snow+=SnowCrystal(70f,99f,1f,0f,0f)
        scene.step(.03f,300f,700f,listOf(card),0f)
        assertEquals(1,scene.snowHits)
        assertTrue(scene.snow.isEmpty())
        assertTrue(scene.snowBanks.getValue("card").any {it>0})
        scene.step(.03f,300f,700f,emptyList(),0f)
        assertTrue(scene.snowBanks.isEmpty())
    }
    @Test fun snowAndAccumulationAreBoundedAndResettable() {
        val scene=WeatherEngine("snow",42)
        repeat(18000){scene.step(1f/60,300f,700f,listOf(card),1f)}
        assertTrue(scene.snow.size<=180)
        assertTrue(scene.snowBanks.size<=80)
        assertTrue(scene.snowBanks.values.all {bank->bank.size==20 && bank.all {it in 0f..4f}})
        assertTrue(scene.snowHits>0)
        scene.clear()
        assertTrue(scene.snow.isEmpty() && scene.snowBanks.isEmpty() && scene.bolt.isEmpty())
        assertEquals(0f,scene.time,.001f)
    }
    @Test fun lightningIsInfrequentBoundedAndGustsChange() {
        val scene=WeatherEngine("storm",42)
        var pulses=0;var lit=false
        val gusts=mutableListOf<Float>()
        repeat(3600) {
            scene.step(1f/60,300f,700f,emptyList(),1f)
            if(scene.flash>0 && !lit)pulses++
            lit=scene.flash>0
            assertTrue(scene.flash in 0f..1f)
            assertTrue(scene.bolt.size<=65 && scene.branches.size<=19)
            gusts+=scene.gust()
        }
        assertTrue(pulses in 2..6)
        assertTrue(gusts.max()-gusts.min()>.2f)
        assertTrue(gusts.all {it in .04f.. .40f})
    }
    @Test fun nonPrecipitationModesDoNotSpawnRainOrSnowAndZeroAmountIsQuiet() {
        for(mode in listOf("sunny","fog","rain")) {
            val scene=WeatherEngine(mode)
            repeat(100){scene.step(.03f,300f,700f,listOf(card),1f)}
            assertTrue(scene.snow.isEmpty() && scene.snowBanks.isEmpty() && scene.bolt.isEmpty())
            assertEquals(0f,scene.flash,.001f)
        }
        val snow=WeatherEngine("snow")
        repeat(100){snow.step(.03f,300f,700f,listOf(card),0f)}
        assertTrue(snow.snow.isEmpty())
    }
    @Test fun seededSnowIsRepeatable() {
        val first=WeatherEngine("snow",5);val second=WeatherEngine("snow",5)
        repeat(80){first.step(.03f,300f,700f,listOf(card),.7f);second.step(.03f,300f,700f,listOf(card),.7f)}
        assertEquals(first.snow,second.snow)
        assertEquals(first.snowHits,second.snowHits)
    }
    @Test fun lightningHasConnectedMultipleBranchLevels() {
        val branches=lightningGeometry(kotlin.random.Random(42))
        assertEquals(19,branches.size)
        assertEquals(65,branches.first().points.size)
        assertTrue(branches.drop(1).all {branch->branches.any {parent->parent!==branch && branch.points.first() in parent.points}})
        assertTrue(branches.sumOf {it.points.size}<=240)
        assertTrue(branches.all {it.strength>0f && it.strength<=1f})
    }

}
