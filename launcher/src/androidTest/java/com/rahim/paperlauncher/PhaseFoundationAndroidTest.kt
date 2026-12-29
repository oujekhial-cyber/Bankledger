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
class PhaseFoundationAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun emulatorOnly() {
        assumeTrue(android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
        listOf("workspace","launcher_settings","workspace_transfer_journal","widgets").forEach {context.getSharedPreferences(it,Context.MODE_PRIVATE).edit().clear().commit()}
    }
    @Test fun emptySlotPickerMovesAndPersistsShortcutWhileLockPreventsEditing() {
        val id=ComponentName("fixture.grid","fixture.grid.A").flattenToString()
        val app=AppEntry("Grid fixture",ComponentName.unflattenFromString(id)!!,Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888))
        val store=LauncherSettingsStore(context)
        store.update(LauncherSettings(pinned=listOf(id),rainEnabled=false,homeGrid=HomeGridSettings(true,3,2)))
        var s by mutableStateOf(store.value)
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {it.setContent {MaterialTheme {
                HomeShortcutGrid(listOf(id),mapOf(id to app),s,true,remember {mutableStateMapOf()},null,{next ->store.update(next);s=next},{},{})
            }}}
            compose.onNodeWithTag("home-grid-pick-4").performClick()
            compose.onNodeWithTag("home-grid-choice-0").performClick()
            compose.runOnIdle {assertEquals(4,LauncherSettingsStore(context).value.homeGrid.positions[id]);s=s.copy(homeLocked=true)}
            compose.onNodeWithTag("home-grid-pick-0").assertDoesNotExist()
        } finally {scenario.close()}
    }
    @Test fun studioDismissDoesNotChangeSettingsAndApplyPreservesOtherFields() {
        val initial=LauncherSettings(pinned=listOf("unchanged"))
        var live by mutableStateOf(initial);var showing by mutableStateOf(true)
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {it.setContent {MaterialTheme {if(showing)TypographyStudio(live,{live=it}) {showing=false}}}}
            compose.onNodeWithTag("choice:قلم داخلی").performClick()
            compose.onNodeWithTag("option:قلم داخلی:mono").performClick()
            compose.onNodeWithTag("typography-cancel").performClick()
            compose.runOnIdle {assertEquals(initial,live);showing=true}
            compose.onNodeWithTag("choice:قلم داخلی").performClick()
            compose.onNodeWithTag("option:قلم داخلی:mono").performClick()
            compose.onNodeWithTag("typography-apply").performClick()
            compose.runOnIdle {assertEquals("mono",live.typography.family);assertEquals(initial.pinned,live.pinned)}
        } finally {scenario.close()}
    }
}
