package com.rahim.paperlauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class DockAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun emulatorFixtureOnly() {
        assumeTrue(android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
        context.getSharedPreferences("workspace",Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("widgets",Context.MODE_PRIVATE).edit().clear().commit()
    }
    private fun apps():List<String> = context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
        .filter {it.activityInfo.packageName!=context.packageName}
        .map {ComponentName(it.activityInfo.packageName,it.activityInfo.name).flattenToString()}.distinct().take(4)
    private fun launch(s:LauncherSettings):ActivityScenario<MainActivity> {
        context.getSharedPreferences("launcher_settings",Context.MODE_PRIVATE).edit().putString("json",LauncherSettingsStore.encode(s)).commit()
        return ActivityScenario.launch(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    private fun await(tag:String) {compose.waitUntil(15_000) {compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()}}
    @Test fun foldersHistoryAndPortableBackupPersist() {
        val store=WorkspaceStore(context)
        store.addToDock("a");store.addToDock("b")
        val key=store.createDockFolder("کار",listOf("a","b"))!!
        assertEquals(listOf(key),store.dock)
        store.undoDock();assertEquals(listOf("a","b"),store.dock)
        store.redoDock();assertEquals(listOf(key),store.dock)
        store.editDockFolder(key,"پوشهٔ تازه","a")
        val restarted=WorkspaceStore(context)
        assertEquals("a",restarted.dockFolders.single().cover)
        val backup=store.exportJson(false)
        restarted.importJson(backup)
        assertEquals(store.dock,restarted.dock)
        assertEquals(store.dockFolders,restarted.dockFolders)
        assertFalse(restarted.canUndoDock)
        restarted.removeFromDock(key);assertTrue(restarted.dockFolders.isEmpty())
        restarted.undoDock();assertEquals(listOf("a","b"),restarted.dockFolders.single().members)
    }
    @Test fun interruptedTransferJournalReplaysIdempotently() {
        val ids=apps();assertTrue(ids.isNotEmpty())
        val settings=LauncherSettings(pinned=ids.take(1))
        val plan=DockTransfers.toDock(settings,WorkspaceSnapshot(),ids.first(),null)!!
        val journal=context.getSharedPreferences("workspace_transfer_journal",Context.MODE_PRIVATE)
        try {
            // Simulate process death after writing intent and only one of the destination stores.
            journal.edit().putString("settings",LauncherSettingsStore.encode(plan.settings))
                .putString("workspace",WorkspaceCodec.encode(plan.workspace).toString()).commit()
            context.getSharedPreferences("launcher_settings",Context.MODE_PRIVATE).edit()
                .putString("json",LauncherSettingsStore.encode(plan.settings)).commit()
            assertTrue(WorkspaceTransferJournal.recover(context))
            assertEquals(plan.settings,LauncherSettingsStore(context).value)
            assertEquals(plan.workspace,WorkspaceStore(context).snapshot())
            assertTrue(WorkspaceTransferJournal.recover(context))
            assertTrue(journal.all.isEmpty())
        } finally {journal.edit().clear().commit()}
    }
    @Test fun folderOpensRenamesAndUsesOriginalAppCover() {
        val ids=apps();assertTrue(ids.size>=2)
        val store=WorkspaceStore(context);ids.take(2).forEach(store::addToDock)
        val key=store.createDockFolder("کار",ids.take(2))!!
        val scenario=launch(LauncherSettings(rainEnabled=false,animations=false,dock=DockSettings(background="glass")))
        try {
            val tag="dock-folder:"+key.removePrefix(DOCK_FOLDER_PREFIX)
            await(tag);compose.onNodeWithTag(tag).performClick()
            compose.onNodeWithTag("dock-folder-name").performTextReplacement("ابزارها")
            compose.onNodeWithText("ذخیرهٔ نام پوشه").performScrollTo().performClick()
            assertEquals("ابزارها",WorkspaceStore(context).dockFolders.single().name)
            compose.onAllNodesWithText("جلد",substring=false)[0].performScrollTo().performClick()
            assertTrue(WorkspaceStore(context).dockFolders.single().cover.isNotEmpty())
            compose.onNodeWithText("بستن پوشه").performClick()
            scenario.recreate();await(tag)
            val image=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()!!
            File(context.getExternalFilesDir(null),"fasa-dock-folder-glass.png").outputStream().use {image.compress(Bitmap.CompressFormat.PNG,100,it)}
            image.recycle()
        } finally {scenario.close()}
    }
    @Test fun realLongPressDragTransfersHomeToDockAndBack() {
        val ids=apps();assertTrue(ids.size>=3)
        val store=WorkspaceStore(context);store.addToDock(ids[1]);store.addToDock(ids[2])
        val scenario=launch(LauncherSettings(pinned=listOf(ids[0]),rainEnabled=false,animations=false))
        try {
            val homeTag="shortcut:home:"+ids[0]
            val dockTag="shortcut:home:dock:"+ids[0]
            await(homeTag)
            openDockManagerFromSettings()
            compose.onNodeWithText("جابه‌جایی لمسی خانه و داک").performScrollTo().performClick()
            compose.waitForIdle()
            val source=compose.onNodeWithTag(homeTag).fetchSemanticsNode().boundsInRoot
            val target=compose.onNodeWithTag("home-dock").fetchSemanticsNode().boundsInRoot.center
            val delta=target-source.center
            compose.onNodeWithTag(homeTag).performTouchInput {
                down(center);advanceEventTime(800);moveTo(center+delta,600);up()
            }
            compose.waitUntil(5000) {ids[0] in WorkspaceStore(context).dock}
            assertFalse(ids[0] in LauncherSettingsStore(context).value.pinned)
            await(dockTag)
            val dockBounds=compose.onNodeWithTag(dockTag).fetchSemanticsNode().boundsInRoot
            val destination=compose.onNodeWithTag("home-surface").fetchSemanticsNode().boundsInRoot.center
            compose.onNodeWithTag(dockTag).performTouchInput {
                down(center);advanceEventTime(800);moveTo(center+destination-dockBounds.center,600);up()
            }
            compose.waitUntil(5000) {ids[0] !in WorkspaceStore(context).dock}
            assertTrue(ids[0] in LauncherSettingsStore(context).value.pinned)
        } finally {scenario.close()}
    }
    private fun openDockManagerFromSettings() {
        compose.onNodeWithTag("home-empty").performScrollTo().performTouchInput {longClick()}
        compose.onNodeWithText("تنظیمات",useUnmergedTree=true).performScrollTo().performClick()
        compose.onNodeWithTag("settings-categories").performScrollToNode(hasText("داک"))
        compose.onNodeWithText("داک").performClick()
        compose.onNodeWithTag("dock-manager").performScrollTo().performClick()
    }
    @Test fun englishDockUsesLtrAndTranslatedManagerWithoutChangingAppLocale() {
        val ids=apps();assertTrue(ids.size>=2)
        val store=WorkspaceStore(context);ids.take(2).forEach(store::addToDock)
        val scenario=launch(LauncherSettings(rainEnabled=false,animations=false,dock=DockSettings(language="en")))
        try {
            await("home-dock")
            val first=compose.onNodeWithTag("shortcut:home:dock:"+ids[0]).fetchSemanticsNode().boundsInRoot
            val second=compose.onNodeWithTag("shortcut:home:dock:"+ids[1]).fetchSemanticsNode().boundsInRoot
            assertTrue(first.left<second.left)
            openDockManagerFromSettings()
            compose.onNodeWithText("Manage dock").assertIsDisplayed()
            compose.onNodeWithText("Create dock folder").performScrollTo().assertIsDisplayed()
            assertEquals("en",LauncherSettingsStore(context).value.dock.language)
        } finally {scenario.close()}
    }
    @Test fun autoHideHasAccessibleRevealAndLockDisablesMutation() {
        val ids=apps();assertTrue(ids.isNotEmpty())
        WorkspaceStore(context).addToDock(ids.first())
        val scenario=launch(LauncherSettings(rainEnabled=false,animations=false,dock=DockSettings(autoHide=true,hideSeconds=3,locked=true)))
        try {
            await("home-dock")
            compose.waitUntil(9000) {compose.onAllNodesWithText("نمایش داک").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithTag("home-dock").assertDoesNotExist()
            compose.onNodeWithTag("dock-visibility").performClick();await("home-dock")
            openDockManagerFromSettings()
            compose.onNodeWithText("چیدمان داک قفل است؛ برای تغییر، قفل را در تنظیمات داک بردارید.").assertIsDisplayed()
            assertTrue(compose.onAllNodesWithText("افزودن برنامه به داک").fetchSemanticsNodes().isEmpty())
            assertEquals(ids.take(1),WorkspaceStore(context).dock)
        } finally {scenario.close()}
    }
}
