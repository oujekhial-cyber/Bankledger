package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test

class DrawerEditsTest {
    private val available=setOf("a","b","c","d")
    private val initial=DrawerSettings(folders=listOf(DrawerFolder("one","One",listOf("a","b")),DrawerFolder("two","Two",listOf("c"))))
    private fun apply(edit:DrawerEdit,s:DrawerSettings=initial,hidden:Set<String> = emptySet())=DrawerEdits.apply(s,edit,available,hidden)
    @Test fun assignMovesRatherThanDuplicatesAndPreservesUnrelatedSettings() {
        val result=apply(DrawerEdit.Assign("a","two"),initial.copy(language="en",columns=7))
        assertNull(result.error);assertEquals(listOf("b"),result.settings.folders[0].members)
        assertEquals(listOf("c","a"),result.settings.folders[1].members)
        assertEquals("en",result.settings.language);assertEquals(7,result.settings.columns)
    }
    @Test fun fullDestinationDoesNotRemoveSourceOrEvictRetainedMembers() {
        val full=initial.copy(folders=initial.folders.map {if(it.id=="two")it.copy(members=(0 until 64).map {n->"missing$n"}) else it})
        val result=apply(DrawerEdit.Assign("a","two"),full)
        assertNotNull(result.error);assertEquals(full,result.settings)
    }
    @Test fun duplicateAssignmentIsNoOp() {
        assertEquals(initial,apply(DrawerEdit.Assign("a","one")).settings)
    }
    @Test fun hiddenAndUninstalledAppsCannotBeIntroduced() {
        assertNotNull(apply(DrawerEdit.Assign("d","one"),hidden=setOf("d")).error)
        assertNotNull(apply(DrawerEdit.Assign("missing","one")).error)
        assertEquals(initial,apply(DrawerEdit.Assign("a","two"),hidden=setOf("a")).settings)
    }
    @Test fun staleDestinationAndMemberAreNonDestructive() {
        assertEquals(initial,apply(DrawerEdit.Assign("a","deleted")).settings)
        assertEquals(initial,apply(DrawerEdit.Extract("d","one")).settings)
        assertEquals(initial,apply(DrawerEdit.ReorderMember("one","a","d")).settings)
    }
    @Test fun extractionKeepsEmptyFolderAndOtherMembers() {
        val result=apply(DrawerEdit.Extract("c","two"))
        assertNull(result.error);assertTrue(result.settings.folders[1].members.isEmpty())
        assertEquals(initial.folders[0],result.settings.folders[0])
    }
    @Test fun memberOrderWorksBothDirectionsAndSelfDropIsStable() {
        val moved=apply(DrawerEdit.ReorderMember("one","a","b")).settings
        assertEquals(listOf("b","a"),moved.folders[0].members)
        assertEquals(initial,apply(DrawerEdit.ReorderMember("one","a","b"),moved).settings)
        assertEquals(initial,apply(DrawerEdit.ReorderMember("one","a","a")).settings)
    }
    @Test fun folderOrderIsPersistedWithMembersIntact() {
        val moved=apply(DrawerEdit.ReorderFolder("one","two")).settings
        assertEquals(listOf("two","one"),moved.folders.map {it.id})
        assertEquals(moved,DrawerSettings.decode(moved.encode()))
        assertEquals(initial,apply(DrawerEdit.ReorderFolder("one","one")).settings)
    }
    @Test fun groupTwoTopLevelAppsCreatesOneOrderedFolder() {
        val result=apply(DrawerEdit.Group("a","b","new","Work"),DrawerSettings())
        assertNull(result.error);assertEquals(listOf("b","a"),result.settings.folders.single().members)
    }
    @Test fun groupRefusesStaleMembershipDuplicateIdOrFolderCapacity() {
        assertEquals(initial,apply(DrawerEdit.Group("a","d","new","Work")).settings)
        assertEquals(initial,apply(DrawerEdit.Group("d","d","new","Work")).settings)
        val full=DrawerSettings(folders=(0 until 20).map {DrawerFolder("f$it","Work",emptyList())})
        assertEquals(full,apply(DrawerEdit.Group("a","b","new","Work"),full).settings)
        assertNotNull(apply(DrawerEdit.Group("a","b","f0","Work"),full.copy(folders=full.folders.take(1))).error)
    }
}
