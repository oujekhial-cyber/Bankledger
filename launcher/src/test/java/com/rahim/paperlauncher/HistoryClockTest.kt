package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class HistoryClockTest {
    private val s=LauncherSettings(pinned=listOf("a"),notes=HomeNotes(listOf(HomeNote("n",text="old",page=1))))
    private val w=WorkspaceSnapshot(pages=2,assignments=mapOf("a" to 1))
    @Test fun undoRedoPreservesNewerTextIconsAndDockContent() {
        val h=HomeHistory();val before=DockTransferPlan(s,w)
        val after=HomeEdits.plan(s,w,HomeEdit.RemoveLastPage)!!;h.record(before,after)
        val latest=after.settings.copy(notes=after.settings.notes.copy(items=after.settings.notes.items.map {it.copy(text="new")}),icons=IconSettings("circle"))
        var result:DockTransferPlan?=null
        assertTrue(h.apply(latest,after.workspace.copy(dock=listOf("dock")),true) {result=it;true})
        val restored=result!!
        assertEquals(2,restored.workspace.pages);assertEquals("new",restored.settings.notes.items.single().text)
        assertEquals(1,restored.settings.notes.items.single().page);assertEquals("circle",restored.settings.icons.shape)
        assertEquals(listOf("dock"),restored.workspace.dock)
        assertTrue(h.canRedo(restored.settings,restored.workspace))
    }
    @Test fun failedCommitDoesNotAdvanceStacksAndLockBlocksHistory() {
        val h=HomeHistory();val after=HomeEdits.plan(s,w,HomeEdit.Remove(listOf("a")))!!
        h.record(DockTransferPlan(s,w),after)
        assertFalse(h.apply(after.settings,after.workspace,true){false})
        assertTrue(h.canUndo(after.settings,after.workspace))
        assertFalse(h.canUndo(after.settings.copy(homeLocked=true),after.workspace))
    }
    @Test fun unrelatedStructuralChangesRefuseStaleHistory() {
        val h=HomeHistory();val after=HomeEdits.plan(s,w,HomeEdit.Remove(listOf("a")))!!;h.record(DockTransferPlan(s,w),after)
        assertFalse(h.canUndo(after.settings.copy(pinned=listOf("b")),after.workspace))
        assertFalse(h.canUndo(after.settings,after.workspace.copy(assignments=mapOf("widget:1" to 0))))
    }
    @Test fun oldDockPresetMigratesOnceAndNewChoicesRoundTrip() {
        val old=DockSettings.decode(JSONObject("""{"rows":3,"visibleColumns":2,"widthPercent":50,"blur":20}"""))
        assertEquals(1,old.rows);assertEquals(5,old.visibleColumns);assertEquals(100,old.widthPercent);assertEquals(20,old.blur)
        val chosen=old.copy(rows=2,visibleColumns=4)
        assertEquals(chosen,DockSettings.decode(chosen.encode()))
    }
    @Test fun dockFitsFiveTouchableSlotsWithoutClippingWhenAtLeast240Dp() {
        listOf(240f,280f,320f,360f,800f).forEach {width ->
            val v=DockViewport.resolve(width,5,64,8)
            assertTrue(v.cellWidth>=48f)
            assertTrue(5*v.cellWidth+4*v.gap+2*v.padding<=width+.01f)
        }
        assertEquals(48f,DockViewport.resolve(Float.NaN,5,64,8).cellWidth,0f)
    }
    @Test fun clockDefaultsValidationAndBackupRoundTrip() {
        assertEquals(ClockSettings(),LauncherSettingsStore.decode("{}").clock)
        val clock=ClockSettings("analog","Asia/Tehran","persian","fa").validated()
        assertEquals(clock,LauncherSettingsStore.decode(LauncherSettingsStore.encode(LauncherSettings(clock=clock))).clock)
        assertEquals(ClockSettings(),ClockSettings("bad","Invalid/Zone","bad","bad").validated())
    }
}
