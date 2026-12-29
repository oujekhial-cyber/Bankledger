package com.rahim.paperlauncher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class DockContentTest {
    @Test fun groupAndExtractPreserveShortcutsAndStableOrder() {
        val start=DockContent(listOf("a","b","c"))
        val grouped=start.createFolder("work","کار",listOf("a","b"))
        assertEquals(listOf("dock-folder:work","c"),grouped.items)
        assertEquals(listOf("a","b"),grouped.folders.single().members)
        val extracted=grouped.extractMember("dock-folder:work","a")
        assertEquals(listOf("dock-folder:work","c","a"),extracted.items)
        assertEquals(listOf("b"),extracted.folders.single().members)
    }
    @Test fun fullDockRejectsNewItemsAndExtractionWithoutDataLoss() {
        val content=DockContent(listOf("dock-folder:f")+List(11){"app$it"},listOf(DockFolder("f","folder",listOf("inside"))))
        assertEquals(content,content.insert("new"))
        assertEquals(content,content.extractMember("dock-folder:f","inside"))
        assertEquals(content,content.createFolder("new","new",emptyList()))
        assertEquals(content.items.toSet(),content.insert("app0",0).items.toSet())
    }
    @Test fun folderCannotNestOrExceedMemberLimit() {
        val content=DockContent(listOf("dock-folder:f"),listOf(DockFolder("f","folder",List(64){"app$it"})))
        assertEquals(content,content.addMember("dock-folder:f","overflow"))
        assertEquals(content,content.addMember("dock-folder:f","dock-folder:f"))
        assertEquals(content,content.addMember("dock-folder:f","widget:7"))
    }
    @Test fun hidingRemovesAllCopiesAndInvalidCover() {
        val content=DockContent(listOf("a","dock-folder:f"),listOf(DockFolder("f","folder",listOf("a","b"),"a")))
        val next=content.hideApp("a")
        assertEquals(listOf("dock-folder:f"),next.items)
        assertEquals(listOf("b"),next.folders.single().members)
        assertEquals("",next.folders.single().cover)
    }
    @Test fun normalizationRejectsDanglingFoldersAndRetainsUnavailableApps() {
        val content=DockContent(listOf("not.installed/.App","dock-folder:missing","dock-folder:f","dock-folder:f"),
            listOf(DockFolder("f","   ",listOf("a","a","widget:7","dock-folder:f")),DockFolder("f","duplicate",listOf("b"))))
            .normalized()
        assertEquals(listOf("not.installed/.App","dock-folder:f"),content.items)
        assertEquals("پوشه",content.folders.single().name)
        assertEquals(listOf("a"),content.folders.single().members)
    }
    @Test fun v1MigrationAndV2FolderRoundTrip() {
        assertEquals(listOf("a"),WorkspaceCodec.decode(JSONObject("""{"version":1,"dock":["a"]}""")).dock)
        val content=DockContent(listOf("a","b")).createFolder("work","کار",listOf("a","b"))
        val snapshot=WorkspaceSnapshot(dock=content.items,dockFolders=content.folders)
        val encoded=WorkspaceCodec.encode(snapshot,false)
        assertEquals(2,encoded.getInt("version"))
        assertEquals(snapshot,WorkspaceCodec.decode(encoded))
    }
    @Test fun malformedFolderIdCannotDiscardSelectedApps() {
        val content=DockContent(listOf("a","b"))
        assertEquals(content,content.createFolder("","name",listOf("a","b")))
        assertEquals(content,content.createFolder("x".repeat(81),"name",listOf("a","b")))
    }
    @Test fun addingToFolderRemovesOnlyDirectDockCopy() {
        val content=DockContent(listOf("a","b")).createFolder("f","name",emptyList())
        val next=content.addMember("dock-folder:f","a")
        assertEquals(listOf("b","dock-folder:f"),next.items)
        assertEquals(listOf("a"),next.folders.single().members)
        assertEquals(next,next.addMember("dock-folder:f","a"))
    }
}
