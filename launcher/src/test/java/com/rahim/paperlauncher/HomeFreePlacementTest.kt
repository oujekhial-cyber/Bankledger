package com.rahim.paperlauncher

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

/** Source-only until compiler/test execution is separately reported. */
class HomeFreePlacementTest {
    @Test fun arbitraryCoordinatesRoundTripWithoutCellQuantization() {
        val viewport=Rect(15f,45f,415f,745f);val card=Size(100f,60f)
        val release=Offset(138.25f,287.75f)
        val normalized=HomeFreePlacement.point(release,viewport,card)!!
        val restored=HomeFreePlacement.offset(normalized,viewport.size,card)+viewport.topLeft
        assertEquals(release.x,restored.x,.001f);assertEquals(release.y,restored.y,.001f)
    }
    @Test fun screenEdgesClampButInvalidGeometryCannotPersist() {
        val rect=Rect(10f,20f,310f,520f);val card=Size(100f,60f)
        assertEquals(HomePoint(0f,1f),HomeFreePlacement.point(Offset(-100f,1000f),rect,card))
        assertNull(HomeFreePlacement.point(Offset(Float.NaN,1f),rect,card))
        assertNull(HomeFreePlacement.point(Offset.Zero,Rect.Zero,card))
        assertNull(HomeFreePlacement.point(Offset.Zero,rect,Size(Float.NaN,60f)))
    }
    @Test fun legacySettingsRetainGridAndFreeCoordinatesSurviveBackup() {
        assertTrue(HomeGridSettings.decode(JSONObject("""{"enabled":true,"positions":{"a":4}}""")).freePositions.isEmpty())
        val s=LauncherSettings(pinned=listOf("a"),homeGrid=HomeGridSettings(true,positions=mapOf("a" to 4),freePositions=mapOf("a" to HomePoint(.2137f,.6249f))))
        assertEquals(s,LauncherSettingsStore.decode(LauncherSettingsStore.encode(s)))
        val invalid=HomeGridSettings(freePositions=mapOf("a" to HomePoint(Float.NaN,.5f),"b" to HomePoint(2f,-1f))).validated()
        assertFalse("a" in invalid.freePositions);assertEquals(HomePoint(1f,0f),invalid.freePositions["b"])
    }
    @Test fun drawerAdditionIsOneGuardedPlanAndPreservesDockAndUnrelatedData() {
        val s=LauncherSettings(pinned=listOf("old"));val w=WorkspaceSnapshot(pages=2,dock=listOf("dock"))
        val edit=HomeEdit.AddFree("new",1,HomePoint(.223f,.781f))
        val result=HomeEdits.plan(s,w,edit)!!
        assertEquals(listOf("old","new"),result.settings.pinned)
        assertEquals(edit.position,result.settings.homeGrid.freePositions["new"])
        assertEquals(1,result.workspace.assignments["new"]);assertEquals(w.dock,result.workspace.dock)
        assertNull(HomeEdits.plan(s.copy(homeLocked=true),w,edit))
        assertNull(HomeEdits.plan(s.copy(hidden=setOf("new")),w,edit))
        assertNull(HomeEdits.plan(s,w,edit.copy(page=2)))
        assertNull(HomeEdits.plan(s.copy(pinned=List(64){"pin$it"}),w,edit))
    }
    @Test fun freeMoveIsReversibleAndManualGridSelectionExplicitlyClearsIt() {
        val before=DockTransferPlan(LauncherSettings(pinned=listOf("a"),homeGrid=HomeGridSettings(enabled=true)),WorkspaceSnapshot())
        val after=HomeEdits.plan(before.settings,before.workspace,HomeEdit.FreePlace("a",HomePoint(.187f,.419f)))!!
        val history=HomeHistory();history.record(before,after)
        var state=after
        assertTrue(history.apply(state.settings,state.workspace,true) {state=it;true})
        assertTrue(state.settings.homeGrid.freePositions.isEmpty())
        assertTrue(history.apply(state.settings,state.workspace,false) {state=it;true})
        assertEquals(after,state)
        val grid=HomeEdits.plan(state.settings,state.workspace,HomeEdit.Place("a",2,listOf("a")))!!
        assertFalse("a" in grid.settings.homeGrid.freePositions)
    }
    @Test fun handoffKeepsFullCardAndGrabPointAcrossSourceDisposalAndCommitsOnlyOnRelease() {
        val drag=DrawerDragController();val target=DrawerTarget(DrawerTargetKind.APP,"a")
        drag.targets[target]=Rect(20f,30f,140f,90f)
        var reveals=0;var writes=0
        drag.onEnterHome={reveals++}
        drag.begin(DrawerDragItem(target,"A"),Offset(45f,40f));drag.moveTo(Offset(100f,120f))
        drag.enterHome();drag.enterHome();drag.targets.clear()
        assertEquals(1,reveals);assertEquals(0,writes)
        assertEquals(Rect(75f,110f,195f,170f),drag.preview())
        drag.onWorkspaceDrop={item,_,rect ->assertEquals("a",item.target.id);assertEquals(drag.preview(),rect);writes++}
        drag.finish();drag.finish()
        assertEquals(1,writes);assertNull(drag.item);assertFalse(drag.transferring)
    }
    @Test fun cancellationAndUnreadyHomeCannotCommit() {
        val d=DrawerDragController();var writes=0;var rejected=0
        d.onEnterHome={};d.onRejected={rejected++}
        val item=DrawerDragItem(DrawerTarget(DrawerTargetKind.APP,"a"),"A")
        d.begin(item,Offset.Zero);d.enterHome();d.onWorkspaceDrop={_,_,_->writes++};d.cancel();d.finish()
        assertEquals(0,writes)
        d.begin(item,Offset.Zero);d.enterHome();d.finish()
        assertEquals(1,rejected);assertEquals(0,writes)
    }
}
