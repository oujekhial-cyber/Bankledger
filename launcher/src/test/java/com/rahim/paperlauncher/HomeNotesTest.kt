package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test

class HomeNotesTest {
    private val s=LauncherSettings(pinned=listOf("a","b","c"))
    private val w=WorkspaceSnapshot(3,mapOf("a" to 0,"b" to 1,"widget:7" to 2),listOf(HomeFolder("work","Work",1,listOf("b"))),listOf("a"))
    @Test fun legacyDefaultsAndNotesRoundTrip() {
        assertFalse(LauncherSettingsStore.decode("{}").homeLocked)
        val settings=s.copy(homeLocked=true,notes=HomeNotes(listOf(HomeNote("n","عنوان","متن\nدو خط",2,60,240))))
        val restored=LauncherSettingsStore.decode(LauncherSettingsStore.encode(settings))
        assertEquals(settings,restored)
    }
    @Test fun bulkPageMoveDetachesAndPreservesDockWidgetsAndOtherPins() {
        val plan=HomeEdits.plan(s,w,HomeEdit.Page(listOf("a","b"),2))!!
        assertEquals(s,plan.settings);assertEquals(2,plan.workspace.assignments["a"])
        assertEquals(2,plan.workspace.assignments["b"]);assertEquals(2,plan.workspace.assignments["widget:7"])
        assertTrue(plan.workspace.folders.single().members.isEmpty());assertEquals(w.dock,plan.workspace.dock)
    }
    @Test fun lockAndInvalidSelectionsRefuseEveryBulkMutation() {
        assertNull(HomeEdits.plan(s.copy(homeLocked=true),w,HomeEdit.Page(listOf("a"),1)))
        assertNull(HomeEdits.plan(s,w,HomeEdit.Page(listOf("a","missing"),1)))
        assertNull(HomeEdits.plan(s.copy(hidden=setOf("a")),w,HomeEdit.Page(listOf("a"),1)))
        assertNull(HomeEdits.plan(s,w,HomeEdit.Page(emptyList(),1)))
        assertNull(HomeEdits.plan(s,w,HomeEdit.Page(listOf("a"),99)))
    }
    @Test fun fullOrMissingFolderNeverStripsSourceMembership() {
        val full=w.copy(folders=w.folders+HomeFolder("full","Full",0,(0 until 64).map {"x$it"}))
        assertNull(HomeEdits.plan(s,full,HomeEdit.Folder(listOf("b"),"full")))
        assertNull(HomeEdits.plan(s,w,HomeEdit.Folder(listOf("b"),"deleted")))
        assertEquals(listOf("b"),w.folders.single().members)
    }
    @Test fun groupingAndMoveToExistingFolderAreOrderedAndUnique() {
        val grouped=HomeEdits.plan(s,w,HomeEdit.Group(listOf("b","a","b"),"new","Together"))!!
        assertEquals(listOf("b","a"),grouped.workspace.folders.last().members)
        assertEquals(1,grouped.workspace.folders.last().page)
        val moved=HomeEdits.plan(s,w,HomeEdit.Folder(listOf("a","b"),"work"))!!
        assertEquals(listOf("b","a"),moved.workspace.folders.single().members)
    }
    @Test fun removalOnlyChangesHomeShortcutsNotInstalledAppsOrDock() {
        val plan=HomeEdits.plan(s,w,HomeEdit.Remove(listOf("a","b")))!!
        assertEquals(listOf("c"),plan.settings.pinned)
        assertEquals(listOf("a"),plan.workspace.dock)
        assertTrue(plan.workspace.folders.single().members.isEmpty())
        assertEquals(mapOf("widget:7" to 2),plan.workspace.assignments)
    }
    @Test fun deletingPageRemapsWidgetsFoldersAndNotesInOnePlan() {
        val settings=s.copy(notes=HomeNotes(listOf(HomeNote("n",page=2))))
        val plan=HomeEdits.plan(settings,w,HomeEdit.RemoveLastPage)!!
        assertEquals(2,plan.workspace.pages);assertEquals(1,plan.workspace.assignments["widget:7"])
        assertEquals(1,plan.settings.notes.items.single().page)
        assertNull(HomeEdits.plan(settings.copy(homeLocked=true),w,HomeEdit.RemoveLastPage))
    }
    @Test fun homeLockRejectsTransfersEvenWhenDockIsUnlocked() {
        assertNull(DockTransfers.toHome(s.copy(homeLocked=true),w,"a",0))
        assertNull(DockTransfers.toDock(s.copy(homeLocked=true),w,"b",null))
    }
    @Test fun noteValidationBoundsIdsSizesTextAndCount() {
        val notes=HomeNotes(listOf(HomeNote("a","x".repeat(100),"y".repeat(4000),99,0,999),HomeNote("a","duplicate"))+ (0 until 30).map {HomeNote("n$it")}).validated()
        assertEquals(19,notes.items.size)
        val first=notes.items.first();assertEquals(60,first.title.length);assertEquals(2000,first.text.length)
        assertEquals(4,first.page);assertEquals(35,first.widthPercent);assertEquals(360,first.height)
    }
    @Test fun lockedNotesAllowTextButNeverGeometryDeleteOrCreation() {
        val notes=HomeNotes(listOf(HomeNote("n","old","text",1,50,160)))
        val edited=notes.save(HomeNote("n","new","body",4,100,360),true)!!
        assertEquals(HomeNote("n","new","body",1,50,160),edited.items.single())
        assertNull(notes.save(HomeNote("new"),true));assertEquals(notes,notes.remove("n",true));assertEquals(notes,notes.move("n",1,true))
    }
    @Test fun capacityAndReorderPreserveOtherNotes() {
        val full=HomeNotes((0 until 20).map {HomeNote("n$it")})
        assertNull(full.save(HomeNote("new"),false))
        assertNotNull(full.save(HomeNote("n0","edited"),false))
        assertEquals("n0",full.move("n0",1,false).items[1].id)
        assertEquals(19,full.remove("n0",false).items.size)
    }
}
