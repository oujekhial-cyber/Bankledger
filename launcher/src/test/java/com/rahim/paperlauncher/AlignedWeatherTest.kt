package com.rahim.paperlauncher

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.*
import org.junit.Test

class AlignedWeatherTest {
    @Test fun completeCardStrideNeverUsesHalfCardAnchors() {
        val viewport=Rect(13f,29f,413f,729f);val card=Size(100f,60f)
        val (xs,ys)=HomeFreePlacement.anchors(viewport.size,card,10f)
        assertEquals(listOf(10f,120f,230f),xs)
        assertTrue(ys.zipWithNext().all {(a,b)->b-a==70f})
        val p=HomeFreePlacement.alignedPoint(Offset(168f,237f),viewport,card,10f,true)!!
        val actual=HomeFreePlacement.offset(p,viewport.size,card)
        assertTrue(actual.x in xs);assertTrue(actual.y in ys)
        val free=HomeFreePlacement.alignedPoint(Offset(168f,237f),viewport,card,10f,false)!!
        assertEquals(Offset(168f,237f),HomeFreePlacement.offset(free,viewport.size,card)+viewport.topLeft)
    }
    @Test fun alignmentAndClockAndTiltSurviveSettingsBackup() {
        val s=LauncherSettings(tiltRunoff=true,homeGrid=HomeGridSettings(alignCards=false),clock=ClockSettings(style="analog",theme="dial",position=HomePoint(.21f,.72f),page=2,widthPercent=70,heightDp=220,showWeekday=false))
        assertEquals(s,LauncherSettingsStore.decode(LauncherSettingsStore.encode(s)))
        assertTrue(LauncherSettingsStore.decode("{}").homeGrid.alignCards)
        assertFalse(LauncherSettingsStore.decode("{}").tiltRunoff)
        assertEquals("classic",ClockSettings(style="analog").validated().theme)
    }
    @Test fun gravityMappingRemapsAllDisplayRotationsAndRejectsNoise() {
        val earth=android.hardware.SensorManager.GRAVITY_EARTH
        assertEquals(Offset(0f,1f),screenGravity(0f,-earth,android.view.Surface.ROTATION_0))
        assertEquals(Offset(-1f,0f),screenGravity(0f,-earth,android.view.Surface.ROTATION_90))
        assertEquals(Offset(0f,-1f),screenGravity(0f,-earth,android.view.Surface.ROTATION_180))
        assertEquals(Offset(1f,0f),screenGravity(0f,-earth,android.view.Surface.ROTATION_270))
        assertEquals(Offset.Zero,screenGravity(.01f,Float.NaN,0))
    }
    @Test fun rootToCanvasTranslationPreservesExactContact() {
        val root=RainSurface("widget",31f,111f,181f,171f,12f)
        val local=root.localTo(11f,61f)
        assertEquals(20f,local.left,0f);assertEquals(50f,local.top,0f)
        assertEquals(root.intersect(80f,80f,80f,130f)!!.y-61f,local.intersect(69f,19f,69f,69f)!!.y,0f)
    }
    @Test fun tiltSignMovesDepositedWaterWithoutChangingIncomingWind() {
        val surface=RainSurface("w",0f,100f,150f,200f,12f)
        fun simulate(sign:Float):RainEngine {
            val e=RainEngine(19);e.beads+=Bead("w",.5f,.5f,2.5f)
            e.drops+=RainDrop(230f,0f,0f,20f,1f)
            repeat(30) {e.step(1f/60,400f,800f,listOf(surface),0f,1f,flowX=sign,flowY=0f)}
            return e
        }
        val left=simulate(-1f);val right=simulate(1f)
        assertTrue(left.beads.single().x<.5f);assertTrue(right.beads.single().x>.5f)
        assertEquals(left.drops.single().x,right.drops.single().x,0f)
    }
    @Test fun runoffDetachesFromLeftAndRightAndTopAndFlatPhonePinsWater() {
        val surface=RainSurface("w",10f,100f,160f,200f,12f)
        for(direction in listOf(Offset(-1f,0f),Offset(1f,0f),Offset(0f,-1f))) {
            val e=RainEngine();e.beads+=Bead("w",.5f,.5f,3.4f,life=15f)
            repeat(300) {e.step(1f/60,400f,800f,listOf(surface),0f,1f,flowX=direction.x,flowY=direction.y)}
            assertTrue("Water must leave the corresponding edge: $direction",e.beads.isEmpty())
        }
        val flat=RainEngine();flat.beads+=Bead("w",.5f,.5f,3f)
        repeat(60) {flat.step(1f/60,400f,800f,listOf(surface),0f,1f,flowX=0f,flowY=0f)}
        assertEquals(.5f,flat.beads.single().x,0f);assertEquals(.5f,flat.beads.single().y,0f)
    }
}
