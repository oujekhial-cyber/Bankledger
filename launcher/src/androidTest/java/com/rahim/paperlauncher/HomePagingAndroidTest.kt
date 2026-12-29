package com.rahim.paperlauncher

import android.content.Context
import android.content.Intent
import android.view.View
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/** Emulator fixture sources only. Do not execute/build test APKs without owner permission. */
class HomePagingAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private fun fixture(pages:Int=3,block:()->Unit) {
        assumeTrue("Never overwrite physical-device settings",
            android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
        listOf("workspace","launcher_settings","workspace_transfer_journal","widgets","online_weather").forEach {
            context.getSharedPreferences(it,Context.MODE_PRIVATE).edit().clear().commit()
        }
        context.getSharedPreferences("workspace",Context.MODE_PRIVATE).edit().putInt("pages",pages).commit()
        LauncherSettingsStore(context).update(LauncherSettings(rainEnabled=false,animations=false))
        val activity=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            compose.waitUntil(15000) {compose.onAllNodesWithTag("home-pager").fetchSemanticsNodes().isNotEmpty()}
            block()
        } finally {activity.close()}
    }
    @Test fun horizontalSwipeChangesTheWholeHomePageAndSelectedDot()=fixture {
        compose.onNodeWithTag("home-page-dot-0").assertIsSelected()
        val rtl=context.resources.configuration.layoutDirection==View.LAYOUT_DIRECTION_RTL
        compose.onNodeWithTag("home-pager").performTouchInput {if(rtl)swipeRight() else swipeLeft()}
        compose.waitForIdle()
        compose.onNodeWithTag("home-page-dot-1").assertIsSelected()
        compose.onNodeWithTag("home-pager").performTouchInput {if(rtl)swipeLeft() else swipeRight()}
        compose.waitForIdle()
        compose.onNodeWithTag("home-page-dot-0").assertIsSelected()
    }
    @Test fun accessibleDotSelectionSynchronizesThePagerAndCanReturn()=fixture {
        compose.onNodeWithTag("home-page-dot-2").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("home-page-dot-2").assertIsSelected()
        compose.onNodeWithTag("home-page-dot-0").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("home-page-dot-0").assertIsSelected()
        compose.onAllNodesWithTag("home-surface").assertCountEquals(1)
    }
    @Test fun singlePageHasNoMisleadingNumberChipsOrIndicators()=fixture(1) {
        compose.onNodeWithTag("home-page-dots").assertDoesNotExist()
        compose.onNodeWithTag("home-pager").performTouchInput {swipeLeft()}
        compose.waitForIdle()
        compose.onNodeWithTag("home-pager").assertExists()
        compose.onNodeWithTag("home-page-dots").assertDoesNotExist()
    }
}
