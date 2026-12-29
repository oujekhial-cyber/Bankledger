package com.rahim.paperlauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

@RunWith(AndroidJUnit4::class)
class HomeNotesAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun emulatorOnly() {
        assumeTrue(android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
        listOf("workspace","workspace_transfer_journal","launcher_settings","widgets").forEach {context.getSharedPreferences(it,Context.MODE_PRIVATE).edit().clear().commit()}
    }
    @Test fun selectedGroupCommitsThroughJournalAndSurvivesStoreReload() {
        val icon=Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888)
        val apps=listOf("A","B").map {AppEntry(it,ComponentName("fixture.home","fixture.home.$it"),icon)}
        val ids=apps.map {it.component.flattenToString()}
        val store=LauncherSettingsStore(context);store.update(LauncherSettings(pinned=ids))
        val workspace=WorkspaceStore(context)
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {MaterialTheme {
                HomeManager(store.value,workspace.snapshot(),apps,{edit ->
                    HomeEdits.plan(store.value,workspace.snapshot(),edit)?.let {WorkspaceTransferJournal.execute(context,store,workspace,it)} ?: false
                },{})
            }}}
            ids.forEach {compose.onNodeWithTag("home-select:$it").performScrollTo().performClick()}
            compose.onNodeWithTag("home-bulk-folder-name").performScrollTo().performTextInput("کار")
            compose.onNodeWithTag("home-bulk-create").performScrollTo().performClick()
            compose.runOnIdle {
                val reloaded=WorkspaceStore(context)
                assertEquals(ids,reloaded.folders.single().members)
                assertEquals("کار",reloaded.folders.single().name)
                assertEquals(ids,LauncherSettingsStore(context).value.pinned)
                assertFalse(context.getSharedPreferences("workspace_transfer_journal",Context.MODE_PRIVATE).contains("settings"))
            }
        } finally {scenario.close()}
    }
    @Test fun noteEditorCancelPreservesTextAndLockedSavePreservesGeometry() {
        val original=HomeNote("n","Title","Original",1,55,180)
        val store=LauncherSettingsStore(context);store.update(LauncherSettings(notes=HomeNotes(listOf(original))))
        var visible by mutableStateOf(true)
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {MaterialTheme {
                if(visible)NoteEditor("n",store.value,3,0,store::update,{visible=false})
            }}}
            compose.onNodeWithTag("note-text").performTextReplacement("Discard me")
            compose.onNodeWithTag("note-cancel").performClick()
            compose.runOnIdle {assertEquals(original,store.value.notes.items.single());store.update(store.value.copy(homeLocked=true));visible=true}
            compose.onNodeWithTag("note-width").assertDoesNotExist()
            compose.onNodeWithTag("note-delete").assertDoesNotExist()
            compose.onNodeWithTag("note-text").performTextReplacement("Saved while locked")
            compose.onNodeWithTag("note-save").performClick()
            compose.runOnIdle {assertEquals(original.copy(text="Saved while locked"),LauncherSettingsStore(context).value.notes.items.single())}
        } finally {scenario.close()}
    }
    @Test fun noteCreationPageChoiceAndConfirmedDeletionAreRealPersistentEdits() {
        val store=LauncherSettingsStore(context)
        var visible by mutableStateOf(true)
        var id by mutableStateOf<String?>(null)
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {MaterialTheme {
                if(visible)NoteEditor(id,store.value,3,0,store::update,{visible=false})
            }}}
            compose.onNodeWithTag("note-title").performTextInput("خرید")
            compose.onNodeWithTag("note-text").performTextInput("نان و شیر")
            compose.onNodeWithTag("note-page:2").performScrollTo().performClick()
            compose.onNodeWithTag("note-save").performClick()
            compose.runOnIdle {val note=LauncherSettingsStore(context).value.notes.items.single();assertEquals(2,note.page);assertEquals("نان و شیر",note.text);id=note.id;visible=true}
            compose.onNodeWithTag("note-delete").performScrollTo().performClick()
            compose.runOnIdle {assertEquals(1,store.value.notes.items.size)}
            compose.onNodeWithTag("note-delete-confirm").performClick()
            compose.runOnIdle {assertTrue(LauncherSettingsStore(context).value.notes.items.isEmpty())}
        } finally {scenario.close()}
    }
    @Test fun noteWeatherBoundsFollowRealWidgetAndAreRemovedOnDispose() {
        val surfaces=mutableStateMapOf<String,RainSurface>()
        var visible by mutableStateOf(true)
        var edits=0
        val note=HomeNote("n","Note","Body",widthPercent=60,height=180)
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {MaterialTheme {
                if(visible)NoteWidget(note,LauncherSettings(),surfaces,{edits++})
            }}}
            compose.onNodeWithTag("home-note:n").assertIsDisplayed().performClick()
            compose.runOnIdle {assertEquals(1,edits);val bounds=surfaces["home:note:n"]!!;assertTrue(bounds.right>bounds.left);assertEquals(180f,bounds.bottom-bounds.top,1f);visible=false}
            compose.runOnIdle {assertFalse(surfaces.containsKey("home:note:n"))}
        } finally {scenario.close()}
    }
    @Test fun layoutLockDisablesHomeRemovalButNotIndependentDockCopy() {
        val app=AppEntry("A",ComponentName("fixture.home","fixture.home.A"),Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888))
        val settings=LauncherSettings(homeLocked=true,pinned=listOf(app.component.flattenToString()))
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {MaterialTheme {
                AppActions(app,settings,WorkspaceStore(context),{}, {},onInfo={})
            }}}
            compose.onNodeWithText("حذف میان‌بر خانه").performScrollTo().assertIsNotEnabled()
            compose.onNodeWithText("افزودن به پوشه / ساخت پوشه").performScrollTo().assertIsNotEnabled()
            compose.onNodeWithText("افزودن میان‌بر به داک").performScrollTo().assertIsEnabled()
        } finally {scenario.close()}
    }
    @Test fun settingsResetPreservesNoteContentAndGeometry() {
        val note=HomeNote("n","Private title","Keep my writing",2,55,240)
        val store=LauncherSettingsStore(context)
        compose.runOnIdle {
            store.update(LauncherSettings(homeLocked=true,pinned=listOf("a"),notes=HomeNotes(listOf(note))))
            store.reset()
            assertEquals(listOf(note),store.value.notes.items)
            assertTrue(store.value.pinned.isEmpty());assertFalse(store.value.homeLocked)
            assertEquals(listOf(note),LauncherSettingsStore(context).value.notes.items)
        }
    }

}
