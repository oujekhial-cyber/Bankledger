package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test

class HomeGridTest {
    @Test fun oldSettingsKeepReferenceLayoutAndDock() {
        val s=LauncherSettingsStore.decode("{}")
        assertFalse(s.homeGrid.enabled)
        assertEquals(5,s.dock.visibleColumns)
    }
    @Test fun holesSurviveAndCollisionsResolveWithoutLoss() {
        val resolved=HomeGrid.resolve(listOf("a","b","c","a"),mapOf("a" to 8,"b" to 8))
        assertEquals(8,resolved["a"]);assertEquals(3,resolved.values.toSet().size)
        assertEquals(setOf("a","b","c"),resolved.keys)
    }
    @Test fun movingIntoHoleKeepsOtherPinsAndOtherPages() {
        val g=HomeGridSettings(positions=mapOf("a" to 0,"b" to 1,"otherPage" to 0))
        val moved=HomeGrid.move(g,listOf("a","b"),"a",7,false)!!
        assertEquals(7,moved.positions["a"]);assertEquals(1,moved.positions["b"])
        assertEquals(0,moved.positions["otherPage"])
        assertNull(HomeGrid.move(g,listOf("a"),"a",7,true))
        assertNull(HomeGrid.move(g,listOf("a"),"missing",7,false))
    }
    @Test fun occupiedTargetSwapsAndBoundsAreChecked() {
        val g=HomeGridSettings(positions=mapOf("a" to 0,"b" to 4))
        val moved=HomeGrid.move(g,listOf("a","b"),"a",4,false)!!
        assertEquals(0,moved.positions["b"]);assertEquals(4,moved.positions["a"])
        assertNull(HomeGrid.move(g,listOf("a"),"a",192,false))
    }
    @Test fun positionsRoundTripWithoutChangingNotesOrDock() {
        val s=LauncherSettings(homeGrid=HomeGridSettings(true,5,6,mapOf("x" to 29)))
        val decoded=LauncherSettingsStore.decode(LauncherSettingsStore.encode(s))
        assertEquals(s.homeGrid,decoded.homeGrid);assertEquals(s.dock,decoded.dock)
        assertEquals(s.notes,decoded.notes)
    }
}
