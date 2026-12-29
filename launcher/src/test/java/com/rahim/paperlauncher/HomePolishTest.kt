package com.rahim.paperlauncher

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.*
import org.junit.Test

class HomePolishTest {
    @Test fun occupiedCellNeverReceivesAnotherIconEvenWithoutAlignment() {
        val viewport=Rect(0f,0f,400f,500f);val card=Size(100f,60f)
        val occupied=Rect(10f,10f,110f,70f)
        for(align in listOf(true,false)) {
            val p=HomeDropPlacement.free(Offset(10f,10f),viewport,card,10f,align,listOf(occupied))!!
            val landed=Rect(HomeFreePlacement.offset(p,viewport.size,card),card)
            assertFalse(landed.overlaps(occupied))
        }
        assertNull(HomeDropPlacement.free(Offset.Zero,Rect(0f,0f,100f,60f),card,0f,true,listOf(Rect(0f,0f,100f,60f))))
    }
    @Test fun hoverRequiresDwellAndLeavingOrMovingRestartsItWithoutEdits() {
        val h=HomeFolderHover(550)
        h.update("a",Offset.Zero,1000,10f);assertFalse(h.armed)
        h.update("a",Offset(2f,2f),1549,10f);assertFalse(h.armed)
        h.update("a",Offset(2f,2f),1550,10f);assertTrue(h.armed)
        h.update(null,Offset.Zero,1551,10f);assertFalse(h.armed);assertNull(h.target)
        h.update("b",Offset.Zero,1600,10f);h.update("b",Offset(25f,0f),2200,10f);assertFalse(h.armed)
        h.update("b",Offset(25f,0f),2750,10f);assertTrue(h.armed)
        h.clear();assertNull(h.target);assertFalse(h.armed)
    }
    @Test fun positionedGroupIsAtomicLockedGuardedBackupSafeAndUndoable() {
        val s=LauncherSettings(pinned=listOf("a","b"),homeGrid=HomeGridSettings(freePositions=mapOf("a" to HomePoint(.1f,.2f),"b" to HomePoint(.7f,.2f))))
        val w=WorkspaceSnapshot()
        val edit=HomeEdit.Group(listOf("b","a"),"new","پوشه",HomePoint(.7f,.2f))
        val plan=HomeEdits.plan(s,w,edit)!!
        assertEquals(listOf("b","a"),plan.workspace.folders.single().members)
        assertEquals(HomePoint(.7f,.2f),plan.settings.homeGrid.freePositions["home-folder:new"])
        assertFalse("a" in plan.settings.homeGrid.freePositions);assertFalse("b" in plan.settings.homeGrid.freePositions)
        assertEquals(plan.settings,LauncherSettingsStore.decode(LauncherSettingsStore.encode(plan.settings)))
        assertNull(HomeEdits.plan(s.copy(homeLocked=true),w,edit))
        val h=HomeHistory();h.record(DockTransferPlan(s,w),plan)
        var restored:DockTransferPlan?=null
        assertTrue(h.apply(plan.settings,plan.workspace,true) {restored=it;true})
        assertEquals(DockTransferPlan(s,w),restored)
    }
    @Test fun settingsThemeIsIndependentValidatedAndPersistent() {
        for(theme in listOf("system","light","dark")) {
            val s=LauncherSettings(settingsTheme=theme,useSystemWallpaper=true)
            assertEquals(s,LauncherSettingsStore.decode(LauncherSettingsStore.encode(s)))
        }
        assertEquals("system",LauncherSettings(settingsTheme="unknown").validated().settingsTheme)
    }
}
