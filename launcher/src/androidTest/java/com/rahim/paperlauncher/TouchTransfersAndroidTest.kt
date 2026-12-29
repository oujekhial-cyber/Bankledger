package com.rahim.paperlauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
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

@RunWith(AndroidJUnit4::class)
class TouchTransfersAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun emulatorOnly() {
        assumeTrue(android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
        listOf("workspace","launcher_settings","workspace_transfer_journal","widgets","online_weather").forEach {context.getSharedPreferences(it,Context.MODE_PRIVATE).edit().clear().commit()}
    }
    private fun fixture()=(0..2).map {AppEntry("Touch $it",ComponentName("fixture.touch","fixture.touch.A$it"),Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888))}
    private fun drag(sourceTag:String,targetTag:String) {
        val source=compose.onNodeWithTag(sourceTag).fetchSemanticsNode().boundsInRoot
        val target=compose.onNodeWithTag(targetTag).fetchSemanticsNode().boundsInRoot.center
        compose.onNodeWithTag(sourceTag).performTouchInput {down(center);advanceEventTime(800);moveTo(center+target-source.center,600);up()}
        compose.waitForIdle()
    }
    private fun drawer(full:Boolean=false,exercise:(List<AppEntry>,WorkspaceStore,LauncherSettingsStore,()->Int,()->Int)->Unit) {
        val apps=fixture();val store=LauncherSettingsStore(context)
        store.update(LauncherSettings(rainEnabled=false,animations=false,drawer=DrawerSettings(language="en",alphabet=false,rail=false)))
        val workspace=WorkspaceStore(context);if(full)repeat(5) {workspace.addToDock("old$it")}
        var launches=0;var menus=0
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {it.setContent {MaterialTheme {
                AppsScreen(apps,store.value,remember {mutableStateMapOf()},"",{},0,{launches++},{menus++},onExternalDrop={id,destination ->
                    val plan=DrawerDrops.plan(store.value,workspace.snapshot(),id,destination,workspace.page,apps.map {it.component.flattenToString()}.toSet())
                    plan!=null && WorkspaceTransferJournal.execute(context,store,workspace,plan)
                },dockCount=workspace.dock.size)
            }}}
            exercise(apps,workspace,store,{launches},{menus})
        } finally {scenario.close()}
    }
    @Test fun ordinaryLongDragCopiesToHomeAndDockThroughJournalWithoutLaunchingOrOpeningMenu()=drawer {apps,w,s,launches,menus ->
        val a=apps[0].component.flattenToString();val b=apps[1].component.flattenToString()
        drag("shortcut:$a","drawer-drop-home")
        compose.runOnIdle {assertTrue(a in s.value.pinned);assertEquals(0,WorkspaceStore(context).pageOf(a))}
        drag("shortcut:$b","drawer-drop-dock")
        compose.runOnIdle {assertEquals(listOf(b),WorkspaceStore(context).dock);assertTrue(a in s.value.pinned);assertEquals(0,launches());assertEquals(0,menus())}
    }
    @Test fun fullFiveSlotDockRejectsActualDropAndPreservesBothStores()=drawer(true) {apps,w,s,launches,menus ->
        val before=w.snapshot();val settings=s.value
        drag("shortcut:"+apps[0].component.flattenToString(),"drawer-drop-dock")
        compose.runOnIdle {assertEquals(before,WorkspaceStore(context).snapshot());assertEquals(settings,s.value);assertEquals(0,launches());assertEquals(0,menus())}
    }
    @Test fun normalTapLaunchesAndStationaryHoldRetainsMenuWithoutAdding()=drawer {apps,w,s,launches,menus ->
        val tag="shortcut:"+apps[0].component.flattenToString()
        compose.onNodeWithTag(tag).performTouchInput {click()}
        compose.onNodeWithTag(tag).performTouchInput {down(center);advanceEventTime(800);up()}
        compose.runOnIdle {assertEquals(1,launches());assertEquals(1,menus());assertTrue(w.dock.isEmpty());assertTrue(s.value.pinned.isEmpty())}
    }
    @Test fun outsideAndMultitouchCancelWithoutWriting()=drawer {apps,w,s,launches,menus ->
        val tag="shortcut:"+apps[0].component.flattenToString()
        compose.onNodeWithTag(tag).performTouchInput {down(center);advanceEventTime(800);moveTo(Offset(-1000f,-1000f),400);up()}
        compose.runOnIdle {assertEquals("outside drop must not launch",0,launches());assertEquals("outside drop must not open a menu",0,menus())}
        compose.onNodeWithTag(tag).performTouchInput {down(0,center);advanceEventTime(800);down(1,center+Offset(5f,5f));advanceEventTime(50);up(1);up(0)}
        compose.runOnIdle {assertTrue(w.dock.isEmpty());assertTrue(s.value.pinned.isEmpty());assertEquals("multitouch must not launch",0,launches());assertEquals("multitouch must not open a menu",0,menus())}
    }
    @Test fun secondFingerBeforeHoldTimeoutNeverActivatesMenuOrTransfer()=drawer {apps,w,s,launches,menus ->
        compose.onNodeWithTag("shortcut:"+apps[0].component.flattenToString()).performTouchInput {
            down(0,center);advanceEventTime(100);down(1,center+Offset(5f,5f));advanceEventTime(800);up(1);up(0)
        }
        compose.runOnIdle {assertTrue(w.dock.isEmpty());assertTrue(s.value.pinned.isEmpty());assertEquals(0,launches());assertEquals(0,menus())}
    }
    private fun dock(language:String) {
        val ids=context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
            .filter {it.activityInfo.packageName!=context.packageName}.map {ComponentName(it.activityInfo.packageName,it.activityInfo.name).flattenToString()}.distinct().take(3)
        assertEquals(3,ids.size)
        LauncherSettingsStore(context).update(LauncherSettings(rainEnabled=false,animations=false,showClock=false,dock=DockSettings(language=language)))
        val w=WorkspaceStore(context);ids.forEach(w::addToDock)
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            val source="shortcut:home:dock:"+ids.first();val target="shortcut:home:dock:"+ids.last()
            compose.waitUntil(15000) {compose.onAllNodesWithTag(source).fetchSemanticsNodes().isNotEmpty()}
            drag(source,target)
            compose.runOnIdle {assertEquals(listOf(ids[1],ids[2],ids[0]),WorkspaceStore(context).dock)}
            compose.onNodeWithTag(source).performTouchInput {down(center);advanceEventTime(800);moveTo(Offset(-1000f,-1000f),400);up()}
            compose.runOnIdle {assertEquals(listOf(ids[1],ids[2],ids[0]),WorkspaceStore(context).dock)}
            compose.onNodeWithTag(source).performTouchInput {
                down(0,center);advanceEventTime(800);down(1,center+Offset(5f,5f));advanceEventTime(50);up(1);up(0)
            }
            compose.runOnIdle {assertEquals(listOf(ids[1],ids[2],ids[0]),WorkspaceStore(context).dock)}
            compose.onNodeWithText("اطلاعات و مدیریت برنامه در سیستم").assertDoesNotExist()
        } finally {scenario.close()}
    }
    @Test fun dockReordersDirectlyWithoutEditModeLtr() {dock("en")}
    @Test fun dockReordersDirectlyWithoutEditModeRtl() {dock("fa")}
}
