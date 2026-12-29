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
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

@RunWith(AndroidJUnit4::class)
class HistoryClockAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun emulatorOnly() {
        assumeTrue(android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
        listOf("workspace","launcher_settings","workspace_transfer_journal","widgets").forEach {context.getSharedPreferences(it,Context.MODE_PRIVATE).edit().clear().commit()}
    }
    @Test fun calendarAndTimezoneUseActualPersianIcuCalendar() {
        val time=GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {clear();set(2024,Calendar.MARCH,20,12,34,56)}.timeInMillis
        val s=LauncherSettings(stackedClock=false,clockSeconds=true,clock=ClockSettings(zone="UTC",calendar="persian",language="en"))
        val face=clockFace(time,s)
        assertTrue(face.date.contains("1403"));assertEquals("12:34:56",face.time)
        assertEquals("16:04:56",clockFace(time,s.copy(clock=s.clock.copy(zone="Asia/Tehran"))).time)
        assertEquals(56f,face.second,0f)
    }
    @Test fun analogAndDigitalClockAreRealSelectablePresentations() {
        var s by mutableStateOf(LauncherSettings(clock=ClockSettings(style="analog")))
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {MaterialTheme {
                CompositionLocalProvider(LocalLauncherMotion provides LauncherMotion(active=false)) {ClockWidget(s)}
            }}}
            compose.onNodeWithTag("analog-clock").assertExists()
            compose.runOnIdle {s=s.copy(clock=s.clock.copy(style="digital"))}
            compose.onNodeWithTag("digital-clock").assertExists()
            compose.onNodeWithTag("analog-clock").assertDoesNotExist()
        } finally {scenario.close()}
    }
    private fun dockFixture(count:Int) {
        val ids=context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
            .filter {it.activityInfo.packageName!=context.packageName}.map {ComponentName(it.activityInfo.packageName,it.activityInfo.name).flattenToString()}.distinct().take(count)
        assertEquals(count,ids.size)
        LauncherSettingsStore(context).update(LauncherSettings(rainEnabled=false,animations=false,showClock=false))
        val workspace=WorkspaceStore(context);ids.forEach(workspace::addToDock)
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            val prefix="shortcut:home:dock:"
            compose.waitUntil(15000) {compose.onAllNodesWithTag(prefix+ids.last()).fetchSemanticsNodes().isNotEmpty()}
            val panel=compose.onNodeWithTag("home-dock").fetchSemanticsNode().boundsInRoot
            val first=compose.onNodeWithTag(prefix+ids.first()).fetchSemanticsNode().boundsInRoot
            val visible=ids.take(5).map {compose.onNodeWithTag(prefix+it).fetchSemanticsNode().boundsInRoot}
            visible.forEach {assertEquals(first.top,it.top,1f);assertTrue(it.left>=panel.left-1f && it.right<=panel.right+1f)}
            val center=(visible.minOf {it.left}+visible.maxOf {it.right})/2
            assertEquals(panel.center.x,center,2f)
            val root=compose.onRoot().fetchSemanticsNode().boundsInRoot
            assertTrue("Dock must stay at the bottom of the Home content",root.bottom-panel.bottom<12*context.resources.displayMetrics.density)
            if(count>5)compose.onNodeWithTag(prefix+ids.last()).performScrollTo().assertIsDisplayed()
            assertEquals(ids,WorkspaceStore(context).dock)
        } finally {scenario.close()}
    }
    @Test fun fiveSlotHorizontalDockIsCenteredAtBottomAndRetainsOverflow() {dockFixture(6)}
    @Test fun shortDockRowIsCenteredRatherThanEdgeAligned() {dockFixture(2)}
    @Test fun historyButtonsCommitUndoRedoWithoutOverwritingNewerNoteText() {
        val id=ComponentName("fixture.history","fixture.history.A").flattenToString()
        val icon=Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888)
        val store=LauncherSettingsStore(context);store.update(LauncherSettings(pinned=listOf(id),notes=HomeNotes(listOf(HomeNote("n",text="old")))))
        val workspace=WorkspaceStore(context);val history=HomeHistory()
        var revision by mutableIntStateOf(0)
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {MaterialTheme {
                fun commit(plan:DockTransferPlan)=WorkspaceTransferJournal.execute(context,store,workspace,plan)
                HomeManager(store.value,workspace.snapshot(),listOf(AppEntry("A",ComponentName.unflattenFromString(id)!!,icon)),{edit ->
                    val before=DockTransferPlan(store.value,workspace.snapshot())
                    val after=HomeEdits.plan(before.settings,before.workspace,edit)
                    if(after!=null && commit(after)) {history.record(before,DockTransferPlan(store.value,workspace.snapshot()));revision++;true} else false
                },{},revision>=0 && history.canUndo(store.value,workspace.snapshot()),revision>=0 && history.canRedo(store.value,workspace.snapshot()),
                    {history.apply(store.value,workspace.snapshot(),true,::commit).also {revision++}},
                    {history.apply(store.value,workspace.snapshot(),false,::commit).also {revision++}})
            }}}
            compose.onNodeWithTag("home-select:$id").performScrollTo().performClick()
            compose.onNodeWithTag("home-bulk-remove").performScrollTo().performClick()
            compose.onNodeWithTag("home-bulk-remove-confirm").performClick()
            compose.runOnIdle {store.update(store.value.copy(notes=HomeNotes(listOf(HomeNote("n",text="new")))))}
            compose.onNodeWithTag("home-undo").performScrollTo().performClick()
            compose.runOnIdle {assertEquals(listOf(id),LauncherSettingsStore(context).value.pinned);assertEquals("new",store.value.notes.items.single().text)}
            compose.onNodeWithTag("home-redo").performScrollTo().performClick()
            compose.runOnIdle {assertTrue(LauncherSettingsStore(context).value.pinned.isEmpty())}
        } finally {scenario.close()}
    }
}
