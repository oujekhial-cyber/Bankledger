package com.rahim.paperlauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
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

/** Source only: do not execute until the owner authorizes building test/app APKs. */
@RunWith(AndroidJUnit4::class)
class HomeTouchMotionAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun emulatorOnly() {
        assumeTrue(android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
        listOf("workspace","launcher_settings","workspace_transfer_journal","widgets","online_weather").forEach {context.getSharedPreferences(it,Context.MODE_PRIVATE).edit().clear().commit()}
    }
    private fun fixture(aligned:Boolean=false,block:(String)->Unit) {
        val ids=context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
            .filter {it.activityInfo.packageName!=context.packageName}
            .map {ComponentName(it.activityInfo.packageName,it.activityInfo.name).flattenToString()}.distinct().take(2)
        assertEquals(2,ids.size)
        LauncherSettingsStore(context).update(LauncherSettings(pinned=ids,showClock=false,rainEnabled=false,
            homeGrid=HomeGridSettings(true,3,3,alignCards=aligned),motion=MotionSettings(),animations=true))
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            compose.waitUntil(15000) {compose.onAllNodesWithTag("shortcut:home:"+ids[0]).fetchSemanticsNodes().isNotEmpty()}
            block(ids[0])
        } finally {compose.mainClock.autoAdvance=true;scenario.close()}
    }
    @Test fun freeDiagonalMotionKeepsCardAndGrabOffsetThenPersistsOnlyOnRelease()=fixture {id ->
        val source=compose.onNodeWithTag("shortcut:home:$id").fetchSemanticsNode().boundsInRoot
        val target=compose.onNodeWithTag("home-grid-slot-4").fetchSemanticsNode().boundsInRoot
        val movement=target.center-source.center
        compose.onNodeWithTag("shortcut:home:$id").performTouchInput {
            down(center);advanceEventTime(800);moveTo(center+movement,300)
        }
        val preview=compose.onNodeWithTag("home-drag-preview").fetchSemanticsNode().boundsInRoot
        assertEquals(source.width,preview.width,1f);assertEquals(source.height,preview.height,1f)
        assertEquals(target.center.x,preview.center.x,2f);assertEquals(target.center.y,preview.center.y,2f)
        compose.runOnIdle {assertTrue(LauncherSettingsStore(context).value.homeGrid.freePositions.isEmpty())}
        compose.onNodeWithTag("shortcut:home:$id").performTouchInput {up()}
        compose.waitUntil(5000) {compose.onAllNodesWithTag("home-drag-preview").fetchSemanticsNodes().isEmpty()}
        compose.runOnIdle {assertNotNull(LauncherSettingsStore(context).value.homeGrid.freePositions[id]);assertTrue(LauncherSettingsStore(context).value.homeGrid.positions.isEmpty())}
        val placed=compose.onNodeWithTag("home-free:$id").fetchSemanticsNode().boundsInRoot
        assertEquals(preview.left,placed.left,2f);assertEquals(preview.top,placed.top,2f)
    }
    @Test fun alignedReleaseUsesFullCardFrameButFingerMotionRemainsContinuous()=fixture(true) {id ->
        val bounds=compose.onNodeWithTag("home-pager").fetchSemanticsNode().boundsInRoot
        val config=LauncherSettingsStore(context).value
        val density=context.resources.displayMetrics.density
        val card=HomeFreePlacement.cardSize(bounds.size,config,density)
        compose.onNodeWithTag("shortcut:home:$id").performTouchInput {
            down(center);advanceEventTime(800);moveBy(Offset(31f,97f),200)
        }
        compose.onNodeWithTag("home-alignment-guide").assertExists()
        val preview=compose.onNodeWithTag("home-drag-preview").fetchSemanticsNode().boundsInRoot
        val point=HomeFreePlacement.alignedPoint(preview.topLeft,bounds,card,config.gap*density,true)!!
        val expected=HomeFreePlacement.offset(point,bounds.size,card)+bounds.topLeft
        assertTrue("Release must stay in the measured Home viewport: $preview / $bounds",bounds.contains(preview.center))
        compose.onNodeWithTag("shortcut:home:$id").performTouchInput {up()}
        compose.waitUntil(15000) {compose.onAllNodesWithTag("home-free:$id").fetchSemanticsNodes().isNotEmpty()}
        compose.runOnIdle {assertEquals(point,LauncherSettingsStore(context).value.homeGrid.freePositions[id])}
        compose.waitUntil(5000) {compose.onAllNodesWithTag("home-drag-preview").fetchSemanticsNodes().isEmpty()}
        val placed=compose.onNodeWithTag("home-free:$id").fetchSemanticsNode().boundsInRoot
        assertEquals(expected.x,placed.left,2f);assertEquals(expected.y,placed.top,2f)
        compose.onNodeWithTag("home-alignment-guide").assertDoesNotExist()
    }
    @Test fun secondFingerOnFloatingHomeCardCancelsWithoutChangingLayout()=fixture {id ->
        val before=LauncherSettingsStore(context).value
        compose.onNodeWithTag("shortcut:home:$id").performTouchInput {
            down(0,center);advanceEventTime(800);moveTo(center+Offset(15f,15f),100)
        }
        compose.onNodeWithTag("home-drag-preview").assertExists()
        compose.onNodeWithTag("shortcut:home:$id").performTouchInput {
            down(1,center+Offset(20f,20f));advanceEventTime(50);up(1);up(0)
        }
        compose.waitUntil(5000) {compose.onAllNodesWithTag("home-drag-preview").fetchSemanticsNodes().isEmpty()}
        compose.runOnIdle {assertEquals(before,LauncherSettingsStore(context).value)}
    }
}
