package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test

class IconMotionTest {
    @Test fun defaultsMigrateWithoutAffectingExistingDockAndDrawer() {
        val s=LauncherSettingsStore.decode("""{"columns":4,"animations":false}""")
        assertEquals(IconSettings(),s.icons);assertEquals(MotionSettings(),s.motion)
        assertEquals(4,s.drawer.columns);assertFalse(s.animations)
    }
    @Test fun settingsAndPortableImagesRoundTrip() {
        val icons=IconSettings("circle",listOf(AppIconOverride("app/.Main","نام من","YWJj")))
        val motion=MotionSettings(150,"slide",false,false,false,false)
        val s=LauncherSettings(icons=icons,motion=motion)
        val result=LauncherSettingsStore.decode(LauncherSettingsStore.encode(s))
        assertEquals(icons,result.icons);assertEquals(motion,result.motion)
    }
    @Test fun iconValidationBoundsNamesDuplicatesAndImageBudget() {
        val image="A".repeat(IconSettings.MAX_IMAGE_CHARS)
        val s=IconSettings("bad",(0..5).map {AppIconOverride("app$it","\n "+"x".repeat(100),image)}+AppIconOverride("app0","duplicate")) .validated()
        assertEquals("system",s.shape);assertEquals(60,s.overrides.first().label.length)
        assertEquals(6,s.overrides.size);assertEquals(IconSettings.MAX_TOTAL_CHARS,s.overrides.sumOf {it.image.length})
    }
    @Test fun changingOneOverrideNeverEvictsAnotherOnBudgetFailure() {
        val image="A".repeat(IconSettings.MAX_IMAGE_CHARS)
        val s=IconSettings(overrides=(0..3).map {AppIconOverride("app$it",image=image)})
        assertNull(s.replacing(AppIconOverride("new",image="AAAA")))
        assertEquals(4,s.overrides.size)
        assertNotNull(s.replacing(AppIconOverride("app0",image="AAAA")))
    }
    @Test fun resetRemovesOnlySelectedAppAndKeepsShape() {
        val s=IconSettings("rounded",listOf(AppIconOverride("a","A"),AppIconOverride("b","B")))
        val result=s.replacing(AppIconOverride("a"))!!
        assertEquals(listOf("b"),result.overrides.map {it.component});assertEquals("rounded",result.shape)
    }
    @Test fun searchFindsOriginalAndCustomizedLabels() {
        val item=DrawerItem("app/.Main","My Camera",alias="دوربین")
        assertTrue(DrawerCatalog.matches(item,"camera"));assertTrue(DrawerCatalog.matches(item,"دوربین"))
    }
    @Test fun globalSystemLifecyclePowerAndEffectGatesAlwaysWin() {
        val on=LauncherMotion(systemEnabled=true)
        assertEquals(180,on.duration(180))
        assertEquals(0,on.copy(enabled=false).duration(180))
        assertEquals(0,on.copy(systemEnabled=false).duration(180))
        assertEquals(0,on.copy(active=false).duration(180))
        assertEquals(0,on.copy(savingPower=true).duration(180))
        assertEquals(0,on.duration(180,false))
        assertEquals(0,on.copy(settings=MotionSettings(style="none")).duration(180))
        assertEquals(180,on.copy(settings=MotionSettings(reduceOnPowerSave=false),savingPower=true).duration(180))
    }
    @Test fun speedScalesExistingDurationsWithHardBounds() {
        assertEquals(90,LauncherMotion(MotionSettings(speedPercent=200),systemEnabled=true).duration(180))
        assertEquals(360,LauncherMotion(MotionSettings(speedPercent=50),systemEnabled=true).duration(180))
        assertEquals(1200,LauncherMotion(MotionSettings(speedPercent=-99),systemEnabled=true).duration(Int.MAX_VALUE))
        assertEquals(0,LauncherMotion(systemEnabled=true).duration(-100))
        assertEquals(200,MotionSettings(Int.MAX_VALUE).validated().speedPercent)
        assertEquals("fade",MotionSettings(style="bad").validated().style)
    }
}
