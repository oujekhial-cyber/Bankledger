package com.rahim.paperlauncher

import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.geometry.Offset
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
class DrawerAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    @Before fun emulatorOnly() {
        assumeTrue(android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
    }
    private fun fixture()=listOf("ديجی‌كالا ۱۲","Camera","Hidden").mapIndexed {index,label ->
        AppEntry(label,ComponentName("fixture.app","fixture.app.A$index"),Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888),index.toLong(),if(index==0)4 else 0)
    }
    @Test fun normalizedSearchFindsFolderMembersButNeverHiddenApps() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val apps=fixture();val id=apps[0].component.flattenToString()
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {
                var settings by remember {mutableStateOf(LauncherSettings(hidden=setOf(apps[2].component.flattenToString()),drawer=DrawerSettings(language="en",folders=listOf(DrawerFolder("work","Work",listOf(id))))))}
                var query by remember {mutableStateOf("")}
                MaterialTheme {AppsScreen(apps,settings,remember {mutableStateMapOf()},query,{query=it},0,{}, {},onChange={settings=it})}
            }}
            compose.onNodeWithTag("drawer-folder:work").assertExists()
            compose.onNodeWithTag("drawer-search").performTextInput("دیجیکالا ١٢")
            compose.onNodeWithText("ديجی‌كالا ۱۲").assertExists()
            compose.onNodeWithTag("drawer-folder:work").assertDoesNotExist()
            compose.onNodeWithTag("drawer-search").performTextClearance()
            compose.onNodeWithTag("drawer-search").performTextInput("Hidden")
            compose.onNodeWithText("No apps found").assertExists()
        } finally {scenario.close()}
    }
    @Test fun layoutAndFolderCreationFlowChangesIndependentSettings() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        var latest=LauncherSettings(drawer=DrawerSettings(language="en"))
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {
                var settings by remember {mutableStateOf(latest)}
                MaterialTheme {AppsScreen(fixture(),settings,remember {mutableStateMapOf()},"",{},0,{}, {},onChange={settings=it;latest=it})}
            }}
            compose.onNodeWithTag("drawer-layout").performScrollTo().performClick()
            compose.runOnIdle {assertEquals("list",latest.drawer.layout);assertEquals(3,latest.columns)}
            compose.onNodeWithTag("drawer-new-folder").performScrollTo().performClick()
            compose.onNodeWithTag("drawer-new-folder-name").performTextInput("Work")
            compose.onNodeWithText("Create folder").performClick()
            compose.onNodeWithText("Close folder").performClick()
            compose.runOnIdle {assertEquals("Work",latest.drawer.folders.single().name)}
            compose.onNodeWithTag("drawer-folder:"+latest.drawer.folders.single().id).assertExists()
        } finally {scenario.close()}
    }
    private fun drag(sourceTag:String,targetTag:String) {
        compose.onNodeWithTag(sourceTag).performScrollTo()
        val source=compose.onNodeWithTag(sourceTag).fetchSemanticsNode().boundsInRoot
        val target=compose.onNodeWithTag(targetTag).fetchSemanticsNode().boundsInRoot.center
        compose.onNodeWithTag(sourceTag).performTouchInput {
            down(center);advanceEventTime(800);moveTo(center+target-source.center,600);up()
        }
        compose.waitForIdle()
    }
    private fun exerciseFolderDrag(language:String) {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val apps=fixture();val ids=apps.map {it.component.flattenToString()}
        var latest=LauncherSettings(drawer=DrawerSettings(language=language,alphabet=false,rail=false,
            folders=listOf(DrawerFolder("one","One",listOf(ids[0])),DrawerFolder("two","Two",emptyList()))))
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {
                var settings by remember {mutableStateOf(latest)}
                MaterialTheme {AppsScreen(apps,settings,remember {mutableStateMapOf()},"",{},0,{}, {},onChange={settings=it;latest=it})}
            }}
            compose.onNodeWithTag("drawer-organize").performClick()
            drag("shortcut:"+ids[1],"drawer-folder:one")
            compose.runOnIdle {assertEquals(listOf(ids[0],ids[1]),latest.drawer.folders[0].members)}
            drag("drawer-folder:one","drawer-folder:two")
            compose.runOnIdle {assertEquals(listOf("two","one"),latest.drawer.folders.map {it.id})}
            compose.onNodeWithTag("drawer-folder:one").performClick()
            drag("shortcut:drawer:member:"+ids[0],"shortcut:drawer:member:"+ids[1])
            compose.runOnIdle {assertEquals(listOf(ids[1],ids[0]),latest.drawer.folders.last().members)}
            drag("shortcut:drawer:member:"+ids[0],"drawer-extract-target")
            compose.runOnIdle {assertEquals(listOf(ids[1]),latest.drawer.folders.last().members)}
            compose.onNodeWithTag("drawer-folder-close").performClick()
            compose.onNodeWithTag("shortcut:"+ids[0]).assertExists()
            compose.runOnIdle {assertEquals(latest.drawer,LauncherSettingsStore.decode(LauncherSettingsStore.encode(latest)).drawer)}
        } finally {scenario.close()}
    }
    @Test fun realFolderDragLtrAddsReordersAndExtracts() {exerciseFolderDrag("en")}
    @Test fun realFolderDragRtlAddsReordersAndExtracts() {exerciseFolderDrag("fa")}
    @Test fun accessibleButtonsCanReorderExtractAndMoveMembersWithoutDragging() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val apps=fixture();val ids=apps.map {it.component.flattenToString()}
        var latest=LauncherSettings(drawer=DrawerSettings(language="en",alphabet=false,rail=false,
            folders=listOf(DrawerFolder("one","One",ids.take(2)),DrawerFolder("two","Two",emptyList()))))
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {
                var settings by remember {mutableStateOf(latest)}
                MaterialTheme {AppsScreen(apps,settings,remember {mutableStateMapOf()},"",{},0,{}, {},onChange={settings=it;latest=it})}
            }}
            compose.onNodeWithTag("drawer-folder:one").performClick()
            compose.onNodeWithTag("drawer-member-options:"+ids[0]).performScrollTo().performClick()
            compose.onNodeWithTag("drawer-member-next").performClick()
            compose.runOnIdle {assertEquals(listOf(ids[1],ids[0]),latest.drawer.folders.first().members)}
            compose.onNodeWithTag("drawer-member-options:"+ids[0]).performScrollTo().performClick()
            compose.onNodeWithTag("drawer-assign:two").performClick()
            compose.runOnIdle {assertEquals(listOf(ids[0]),latest.drawer.folders.last().members)}
            compose.onNodeWithTag("drawer-member-options:"+ids[1]).performScrollTo().performClick()
            compose.onNodeWithTag("drawer-member-extract").performClick()
            compose.runOnIdle {assertTrue(latest.drawer.folders.first().members.isEmpty())}
        } finally {scenario.close()}
    }

    @Test fun rootOwnedDragSurvivesLazySourceDisposalDuringEdgeScroll() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val icon=Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888)
        val apps=(0 until 40).map {AppEntry("App $it",ComponentName("fixture.many","fixture.many.A$it"),icon)}
        val ids=apps.map {it.component.flattenToString()}
        var latest=LauncherSettings(drawer=DrawerSettings(language="en",folders=listOf(DrawerFolder("one","Many",ids))))
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {
                var settings by remember {mutableStateOf(latest)}
                MaterialTheme {AppsScreen(apps,settings,remember {mutableStateMapOf()},"",{},0,{}, {},onChange={settings=it;latest=it})}
            }}
            compose.onNodeWithTag("drawer-folder:one").performClick()
            val list=compose.onNodeWithTag("drawer-members").fetchSemanticsNode().boundsInRoot
            val sourceTag="shortcut:drawer:member:"+ids[0]
            val start=compose.onNodeWithTag(sourceTag).fetchSemanticsNode().boundsInRoot.center-list.topLeft
            compose.onNodeWithTag("drawer-members").performTouchInput {
                down(start);advanceEventTime(800);moveTo(Offset(width/2f,height-8f),600)
            }
            compose.waitUntil(5000) {compose.onAllNodesWithTag(sourceTag).fetchSemanticsNodes().isEmpty()}
            compose.onNodeWithTag("drawer-members").performTouchInput {moveTo(center,100)}
            compose.waitForIdle()
            compose.onNodeWithTag("drawer-drag-ghost").assertExists()
            val target=ids.drop(1).mapNotNull {id ->
                val node=compose.onAllNodesWithTag("shortcut:drawer:member:"+id).fetchSemanticsNodes().firstOrNull()
                node?.boundsInRoot?.takeIf {it.height>30 && list.contains(it.center)}?.let {id to it.center}
            }.last()
            compose.onNodeWithTag("drawer-members").performTouchInput {moveTo(target.second-list.topLeft,200);up()}
            compose.runOnIdle {
                val members=latest.drawer.folders.single().members
                assertEquals(ids.indexOf(target.first),members.indexOf(ids[0]))
                assertEquals(ids.toSet(),members.toSet())
            }
        } finally {scenario.close()}
    }
    @Test fun droppingOutsideCancelsAndAppOnAppCreatesFolder() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val apps=fixture();val ids=apps.map {it.component.flattenToString()}
        var latest=LauncherSettings(drawer=DrawerSettings(language="en",alphabet=false,rail=false))
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {
                var settings by remember {mutableStateOf(latest)}
                MaterialTheme {AppsScreen(apps,settings,remember {mutableStateMapOf()},"",{},0,{}, {},onChange={settings=it;latest=it})}
            }}
            compose.onNodeWithTag("drawer-organize").performClick()
            compose.onNodeWithTag("shortcut:"+ids[0]).performTouchInput {
                down(center);advanceEventTime(800);moveTo(Offset(-1000f,-1000f),500);up()
            }
            compose.runOnIdle {assertTrue(latest.drawer.folders.isEmpty())}
            drag("shortcut:"+ids[0],"shortcut:"+ids[1])
            compose.runOnIdle {assertEquals(listOf(ids[1],ids[0]),latest.drawer.folders.single().members)}
        } finally {scenario.close()}
    }

}
