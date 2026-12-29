package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class PhaseFoundationTest {
    @Test fun typographyDefaultsAndValidationRoundTrip() {
        assertEquals(LauncherTypography(),LauncherTypography.decode(null))
        assertEquals(LauncherTypography("system",125),LauncherTypography.decode(JSONObject("""{"family":"external-font","scalePercent":9999}""")))
        val chosen=LauncherTypography("mono",110)
        val s=LauncherSettings(typography=chosen,weatherFps=30)
        val decoded=LauncherSettingsStore.decode(LauncherSettingsStore.encode(s))
        assertEquals(chosen,decoded.typography);assertEquals(30,decoded.weatherFps)
    }
    @Test fun highRefreshIsCappedWithoutSlowingTime() {
        val budget=WeatherFrameBudget(60);budget.advance(0)
        var simulated=0f;var frames=0
        repeat(120) {index -> val steps=budget.advance((index+1)*8_333_334L)
            if(steps.isNotEmpty())frames++
            assertTrue(steps.all {it>0f && it<=1f/60f+.00001f})
            simulated+=steps.sum()
        }
        assertEquals(60,frames);assertEquals(1f,simulated,.01f)
    }
    @Test fun lowPowerRateAndResumeAreBounded() {
        val budget=WeatherFrameBudget(30);budget.advance(0)
        assertTrue(budget.advance(16_666_667).isEmpty())
        assertEquals(1f/30f,budget.advance(33_333_334).sum(),.0001f)
        assertTrue(budget.advance(9_000_000_000).isEmpty())
        assertTrue(budget.advance(9_010_000_000).isEmpty())
        assertTrue(budget.advance(9_034_000_000).size<=4)
        assertTrue(budget.advance(1).isEmpty())
    }
    @Test fun stalledFrameNeverProducesAnUnboundedCatchupBurst() {
        val b=WeatherFrameBudget(60);b.advance(0)
        val steps=b.advance(140_000_000)
        assertTrue(steps.size<=4);assertTrue(steps.sum()<=4f/60f+.00001f)
    }
    @Test fun placementUsesSameAccessibilityAndLifecycleGatesAsFolders() {
        val p=LauncherMotion(systemEnabled=true)
        assertTrue(p.duration(120,p.settings.placement)>0)
        assertEquals(0,p.copy(active=false).duration(120,true))
        assertEquals(0,p.copy(systemEnabled=false).duration(120,true))
        assertEquals(0,p.copy(savingPower=true).duration(120,true))
        assertEquals(0,p.copy(settings=p.settings.copy(placement=false)).let {it.duration(120,it.settings.placement)})
    }
}
