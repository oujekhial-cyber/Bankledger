package com.rahim.paperlauncher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class DrawerSettingsTest {
    @Test fun roundTripIncludesFoldersAndIndependentAppearance() {
        val d=DrawerSettings(columns=7,layout="list",language="en",folders=listOf(DrawerFolder("work","Work",listOf("a","b"))))
        assertEquals(d,DrawerSettings.decode(d.encode()))
        val s=LauncherSettings(columns=2,drawer=d)
        assertEquals(d,LauncherSettingsStore.decode(LauncherSettingsStore.encode(s)).drawer)
    }
    @Test fun legacyAppearanceMigratesWithoutChangingHome() {
        val s=LauncherSettingsStore.decode("""{"columns":5,"iconSize":42,"alphabetRail":false,"sort":"recent"}""")
        assertEquals(5,s.columns);assertEquals(5,s.drawer.columns)
        assertEquals(42,s.drawer.iconSize);assertFalse(s.drawer.rail);assertEquals("recent",s.drawer.sort)
        assertEquals(5,s.copy(columns=2).drawer.columns)
    }
    @Test fun validationBoundsAndDeduplicatesFolderMembership() {
        val d=DrawerSettings(columns=100,animationMs=-5,layout="bad",folders=listOf(
            DrawerFolder("a","  Work  ",listOf("x","x","y")),DrawerFolder("b","",listOf("y","z")),DrawerFolder("a","Duplicate",listOf("q")))).validated()
        assertEquals(8,d.columns);assertEquals(0,d.animationMs);assertEquals("grid",d.layout)
        assertEquals(2,d.folders.size);assertEquals("Work",d.folders[0].name)
        assertEquals(listOf("z"),d.folders[1].members)
    }
    @Test fun assigningMembersMovesThemFromOtherFolders() {
        val d=DrawerSettings(folders=listOf(DrawerFolder("a","A",listOf("x")),DrawerFolder("b","B",listOf("y"))))
            .withFolderMembers("b",listOf("x","y"))
        assertTrue(d.folders[0].members.isEmpty());assertEquals(listOf("x","y"),d.folders[1].members)
    }
    @Test fun missingDestinationNeverRemovesMembership() {
        val d=DrawerSettings(folders=listOf(DrawerFolder("a","A",listOf("x"))))
        assertEquals(d,d.withFolderMembers("missing",listOf("x")))
    }
    @Test fun malformedOptionalArraysAreSafe() {
        assertTrue(DrawerSettings.decode(JSONObject("""{"folders":[null,42,{"id":"ok","members":[null,7,"a"]}]}""")).folders.single().members==listOf("a"))
    }
}
