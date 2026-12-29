package com.rahim.paperlauncher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class DockLayoutTest {
    @Test fun normalizationIsBoundedUniqueAndRejectsWidgetTokens() {
        assertEquals(listOf("a","b"),DockLayout.normalize(listOf("a","","a","widget:12","b","x".repeat(301))))
        assertEquals(12,DockLayout.normalize(List(100){"app$it"}).size)
    }
    @Test fun addingToFullDockPreservesAllExistingItems() {
        val full=List(12){"app$it"}
        assertEquals(full,DockLayout.add(full,"new"))
        assertEquals(full,DockLayout.add(full,"app0"))
    }
    @Test fun reorderPreservesMembershipAndClampsWithoutOverflow() {
        val ids=listOf("a","b","c")
        assertEquals(listOf("b","a","c"),DockLayout.move(ids,"a",1))
        assertEquals(listOf("b","c","a"),DockLayout.move(ids,"a",Int.MAX_VALUE))
        assertEquals(listOf("c","a","b"),DockLayout.move(ids,"c",Int.MIN_VALUE))
        assertEquals(ids,DockLayout.move(ids,"missing",1))
        assertEquals(emptyList<String>(),DockLayout.move(emptyList(),"a",1))
    }
    @Test fun legacyBackupsHaveEmptyDock() {
        assertTrue(WorkspaceCodec.decode(JSONObject("""{"pages":2}""")).dock.isEmpty())
    }
    @Test fun dockSurvivesBothLocalAndPortableRoundTrip() {
        val snapshot=WorkspaceSnapshot(2,mapOf("widget:12" to 1),dock=listOf("pkg/.A","pkg/.B"))
        assertEquals(snapshot,WorkspaceCodec.decode(WorkspaceCodec.encode(snapshot)))
        val portable=WorkspaceCodec.decode(WorkspaceCodec.encode(snapshot,false))
        assertEquals(snapshot.dock,portable.dock)
        assertTrue(portable.assignments.isEmpty())
    }
    @Test fun importedDockIsValidated() {
        val snapshot=WorkspaceCodec.decode(JSONObject("""{"dock":["a",3,"a","widget:8","","b"]}"""))
        assertEquals(listOf("a","b"),snapshot.dock)
    }
}
