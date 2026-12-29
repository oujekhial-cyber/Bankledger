package com.rahim.paperlauncher

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.*
import org.junit.Test

class HomeTouchMotionTest {
    @Test fun grabPointAndCardSizeArePreservedInBothAxes() {
        val d=DockDragController();d.homeCells["a"]=Rect(20f,30f,140f,90f)
        d.begin(DockDragItem("a",false,"A"),Offset(45f,40f));d.move(Offset(55f,80f))
        assertEquals(Rect(75f,110f,195f,170f),d.homePreview())
        assertEquals("a",d.hiddenHomeId)
        d.cancel()
        assertNull(d.item);assertNull(d.homeSource)
        assertEquals(Rect(75f,110f,195f,170f),d.homeFlight!!.from)
        assertEquals(Rect(20f,30f,140f,90f),d.homeFlight!!.original)
    }
    @Test fun canceledGestureNeverCallsCommitAndOldLandingCannotClearANewOne() {
        val d=DockDragController();var writes=0;d.onDrop={_,_->writes++}
        d.homeCells["a"]=Rect(0f,0f,100f,60f)
        d.begin(DockDragItem("a",false,"A"),Offset(10f,10f));d.cancel()
        val old=d.homeFlight!!.serial
        d.begin(DockDragItem("a",false,"A"),Offset(10f,10f));d.cancel()
        d.clearHomeFlight(old)
        assertNotNull(d.homeFlight);assertEquals(0,writes)
        d.clearHomeFlight(d.homeFlight!!.serial);assertNull(d.hiddenHomeId)
    }
    @Test fun dropCommitsExactlyOnceAndUnmeasuredSourceNeverInventsGeometry() {
        val d=DockDragController();var writes=0;d.onDrop={_,_->writes++}
        d.homeCells["a"]=Rect(0f,0f,100f,60f)
        d.begin(DockDragItem("a",false,"A"),Offset(10f,10f));d.finish();d.finish()
        assertEquals(1,writes)
        d.begin(DockDragItem("dock",true,"Dock"),Offset(10f,10f))
        assertNull(d.homeSource);assertNull(d.homeFlight);assertNull(d.hiddenHomeId)
    }
    @Test fun dockAndFolderCardsUseTheFullMeasuredGrabPoint() {
        for(id in listOf("dock-app","dock-folder:one")) {
            val d=DockDragController()
            d.cells[id]=Rect(25f,500f,125f,580f)
            d.begin(DockDragItem(id,true,"Dock"),Offset(95f,555f))
            d.move(Offset(-15f,-100f))
            assertEquals(Rect(10f,400f,110f,480f),d.homePreview())
            assertEquals(id,d.hiddenDockId)
            d.cancel()
            assertEquals(Rect(10f,400f,110f,480f),d.homeFlight!!.from)
            assertEquals(id,d.hiddenDockId)
        }
    }
    @Test fun gapsChooseNearestCellButWidgetsAndOutsideSpaceAreNotDropSlots() {
        val cells=mapOf("a" to Rect(0f,0f,100f,60f),"b" to Rect(120f,0f,220f,60f))
        assertEquals("b",HomeTouchTarget.nearest(Offset(118f,30f),cells))
        assertNull(HomeTouchTarget.nearest(Offset(20f,120f),cells))
        assertNull(HomeTouchTarget.nearest(Offset(Float.NaN,30f),cells))
    }
    @Test fun referenceReorderUsesGuardedPlanAndPreservesOtherData() {
        val s=LauncherSettings(pinned=listOf("a","b"),notes=HomeNotes(listOf(HomeNote("n",text="keep"))))
        val w=WorkspaceSnapshot(dock=listOf("dock"))
        val p=HomeEdits.plan(s,w,HomeEdit.Swap("a","b"))!!
        assertEquals(listOf("b","a"),p.settings.pinned);assertEquals(s.notes,p.settings.notes);assertEquals(w,p.workspace)
        assertNull(HomeEdits.plan(s.copy(homeLocked=true),w,HomeEdit.Swap("a","b")))
        assertNull(HomeEdits.plan(s,w.copy(assignments=mapOf("b" to 1)),HomeEdit.Swap("a","b")))
    }
}
