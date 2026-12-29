package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test

class DockTransfersTest {
    @Test fun appMovesBetweenContainersWithoutLosingOtherPinsOrAssignments() {
        val s=LauncherSettings(pinned=listOf("a","b"))
        val w=WorkspaceSnapshot(2,mapOf("widget:7" to 1),dock=listOf("c"))
        val toDock=DockTransfers.toDock(s,w,"a","c")!!
        assertEquals(listOf("b"),toDock.settings.pinned)
        assertEquals(listOf("a","c"),toDock.workspace.dock)
        assertEquals(w.assignments,toDock.workspace.assignments)
        val toHome=DockTransfers.toHome(toDock.settings,toDock.workspace,"a",1)!!
        assertEquals(setOf("a","b"),toHome.settings.pinned.toSet())
        assertEquals(listOf("c"),toHome.workspace.dock)
        assertEquals(1,toHome.workspace.assignments["a"])
    }
    @Test fun capacityAndLockRejectBeforeAnyMutation() {
        val s=LauncherSettings(pinned=listOf("a"))
        val full=WorkspaceSnapshot(dock=List(12){"d$it"})
        assertNull(DockTransfers.toDock(s,full,"a",null))
        assertEquals(listOf("a"),s.pinned)
        assertEquals(12,full.dock.size)
        assertNull(DockTransfers.toHome(s.copy(dock=DockSettings(locked=true)),full,"d0",0))
        assertNull(DockTransfers.toHome(s.copy(pinned=List(64){"p$it"}),full,"d0",0))
    }
    @Test fun homeFolderTransfersIntoNewDockFolderAndBackAsOnePlan() {
        val s=LauncherSettings(pinned=listOf("a","b","c"))
        val w=WorkspaceSnapshot(folders=listOf(HomeFolder("home","کار",0,listOf("a","b"))))
        val toDock=DockTransfers.toDock(s,w,"home-folder:home",null,"dock")!!
        assertTrue(toDock.workspace.folders.isEmpty())
        assertEquals(listOf("c"),toDock.settings.pinned)
        assertEquals(listOf("a","b"),toDock.workspace.dockFolders.single().members)
        val toHome=DockTransfers.toHome(toDock.settings,toDock.workspace,"dock-folder:dock",0,"restored")!!
        assertTrue(toHome.workspace.dock.isEmpty())
        assertEquals("کار",toHome.workspace.folders.single().name)
        assertEquals(setOf("a","b","c"),toHome.settings.pinned.toSet())
    }
    @Test fun transferIntoFullFolderDoesNotRemoveHomeSource() {
        val s=LauncherSettings(pinned=listOf("a"))
        val w=WorkspaceSnapshot(dock=listOf("dock-folder:f"),dockFolders=listOf(DockFolder("f","work",List(64){"p$it"})))
        assertNull(DockTransfers.toDock(s,w,"a","dock-folder:f"))
        assertEquals(listOf("a"),s.pinned)
    }
    @Test fun duplicateCopyCanMoveIntoFullDockWithoutAllocatingSlot() {
        val s=LauncherSettings(pinned=listOf("a"))
        val w=WorkspaceSnapshot(dock=listOf("a")+List(11){"p$it"})
        val plan=DockTransfers.toDock(s,w,"a",null)!!
        assertTrue(plan.settings.pinned.isEmpty())
        assertEquals(12,plan.workspace.dock.size)
        assertEquals(1,plan.workspace.dock.count {it=="a"})
    }
}
