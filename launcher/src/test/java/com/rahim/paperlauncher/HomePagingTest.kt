package com.rahim.paperlauncher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/** Source only: no test/build runner has been invoked. */
class HomePagingTest {
    @Test fun oldMotionSettingsGainSlideWithoutChangingExistingChoices() {
        val old=MotionSettings.decode(JSONObject("""{"style":"fade","speedPercent":150,"press":false}"""))
        assertEquals("slide",old.homeTransition);assertEquals("fade",old.style)
        assertEquals(150,old.speedPercent);assertFalse(old.press)
    }
    @Test fun everyHomeTransitionSurvivesSettingsBackupRoundTrip() {
        HomePaging.transitions.forEach {effect ->
            val s=LauncherSettings(motion=MotionSettings(homeTransition=effect))
            assertEquals(s,LauncherSettingsStore.decode(LauncherSettingsStore.encode(s)))
        }
        assertEquals("slide",MotionSettings(homeTransition="unknown").validated().homeTransition)
    }
    @Test fun dotWeightMovesContinuouslyBetweenAdjacentPages() {
        assertEquals(1f,HomePaging.weight(0f,0),.0001f)
        assertEquals(.75f,HomePaging.weight(.25f,0),.0001f)
        assertEquals(.25f,HomePaging.weight(.25f,1),.0001f)
        assertEquals(0f,HomePaging.weight(.25f,2),.0001f)
        for(step in 0..100) {
            val position=step/100f
            val sum=(0..4).sumOf {HomePaging.weight(position,it).toDouble()}
            assertEquals(1.0,sum,.00001)
        }
        assertEquals(0f,HomePaging.weight(Float.NaN,1),0f)
    }
    @Test fun effectsKeepSettledContentFullSizeAndOpaqueAndAreSymmetric() {
        HomePaging.transitions.forEach {effect ->
            assertEquals(1f,HomePaging.scale(effect,0f),0f)
            assertEquals(1f,HomePaging.opacity(effect,0f),0f)
            assertEquals(HomePaging.scale(effect,.7f),HomePaging.scale(effect,-.7f),0f)
            assertEquals(HomePaging.opacity(effect,.7f),HomePaging.opacity(effect,-.7f),0f)
            assertTrue(HomePaging.scale(effect,2f) in .9f..1f)
            assertTrue(HomePaging.opacity(effect,2f) in .5f..1f)
        }
    }
    @Test fun reducedMotionDisablesPageEffectsAndProgrammaticSettlingDuration() {
        val enabled=LauncherMotion(systemEnabled=true)
        assertEquals(300,enabled.duration(300))
        assertEquals(0,enabled.copy(enabled=false).duration(300))
        assertEquals(0,enabled.copy(systemEnabled=false).duration(300))
        assertEquals(0,enabled.copy(active=false).duration(300))
        assertEquals(0,enabled.copy(savingPower=true).duration(300))
        assertEquals(0,enabled.copy(settings=MotionSettings(style="none")).duration(300))
    }
}
