package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test

class TouchTransfersTest {
    private val s=LauncherSettings(pinned=listOf("home"))
    private val w=WorkspaceSnapshot(pages=2,dock=listOf("d0","d1","d2","d3","d4"))
    @Test fun fiveSlotFullDockRejectsDrawerAndHomeAdditionsWithoutChangingSource() {
        assertEquals(5,DockAdmission.limit(s.dock))
        assertNull(DrawerDrops.plan(s,w,"new",DrawerDestination.DOCK,0,setOf("new")))
        assertNull(DockTransfers.toDock(s,w,"home",null))
        assertEquals(listOf("home"),s.pinned);assertEquals(5,w.dock.size)
        val overflow=w.copy(dock=w.dock+"old-overflow")
        assertNull(DrawerDrops.plan(s,overflow,"new",DrawerDestination.DOCK,0,setOf("new")))
        assertEquals(6,overflow.dock.size)
    }
    @Test fun drawerCopiesToDockWithoutRemovingHomeOrExceedingCapacity() {
        val plan=DrawerDrops.plan(s,w.copy(dock=w.dock.take(4)),"home",DrawerDestination.DOCK,0,setOf("home"))!!
        assertEquals(s.pinned,plan.settings.pinned);assertEquals(5,plan.workspace.dock.size)
        assertEquals("home",plan.workspace.dock.last())
    }
    @Test fun duplicateDockDropDoesNotReorderOrDuplicateAFullContainer() {
        val plan=DrawerDrops.plan(s,w,"d2",DrawerDestination.DOCK,0,setOf("d2"))!!
        assertEquals(5,plan.workspace.dock.size);assertEquals(1,plan.workspace.dock.count {it=="d2"})
    }
    @Test fun homeCopyUsesSelectedPageAndKeepsDockContent() {
        val plan=DrawerDrops.plan(s,w,"d0",DrawerDestination.HOME,1,setOf("d0"))!!
        assertEquals(1,plan.workspace.assignments["d0"]);assertEquals(w.dock,plan.workspace.dock)
        assertTrue("d0" in plan.settings.pinned)
        assertNull(DrawerDrops.plan(s.copy(homeLocked=true),w,"d0",DrawerDestination.HOME,1,setOf("d0")))
        assertNull(DrawerDrops.plan(s,w,"d0",DrawerDestination.HOME,9,setOf("d0")))
    }
    @Test fun locksHiddenMissingAppsAndDisabledDockRejectDrops() {
        val space=w.copy(dock=emptyList())
        assertNull(DrawerDrops.plan(s.copy(dock=s.dock.copy(locked=true)),space,"a",DrawerDestination.DOCK,0,setOf("a")))
        assertNull(DrawerDrops.plan(s.copy(dock=s.dock.copy(enabled=false)),space,"a",DrawerDestination.DOCK,0,setOf("a")))
        assertNull(DrawerDrops.plan(s.copy(hidden=setOf("a")),space,"a",DrawerDestination.HOME,0,setOf("a")))
        assertNull(DrawerDrops.plan(s,space,"a",DrawerDestination.HOME,0,emptySet()))
    }
    @Test fun edgeSpeedIsRefreshIndependentAndStallsAreBounded() {
        fun distance(hz:Int)=(0 until hz).sumOf {TouchScroll.delta(100f,0f,100f,20f,600f,1f/hz).toDouble()}
        assertEquals(distance(60),distance(90),.01);assertEquals(distance(60),distance(120),.01)
        assertEquals(0f,TouchScroll.delta(50f,0f,100f,20f,600f,.016f),0f)
        assertTrue(TouchScroll.delta(100f,0f,100f,20f,600f,10f)<=19.21f)
        assertEquals(0f,TouchScroll.delta(Float.NaN,0f,100f,20f,600f,.016f),0f)
    }
}
