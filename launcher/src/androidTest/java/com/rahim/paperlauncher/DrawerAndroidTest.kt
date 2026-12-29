package com.rahim.paperlauncher

import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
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
            compose.onNodeWithTag("drawer-layout").performClick()
            compose.runOnIdle {assertEquals("list",latest.drawer.layout);assertEquals(3,latest.columns)}
            compose.onNodeWithTag("drawer-new-folder").performScrollTo().performClick()
            compose.onNodeWithTag("drawer-new-folder-name").performTextInput("Work")
            compose.onNodeWithText("Create folder").performClick()
            compose.onNodeWithText("Close folder").performClick()
            compose.runOnIdle {assertEquals("Work",latest.drawer.folders.single().name)}
            compose.onNodeWithTag("drawer-folder:"+latest.drawer.folders.single().id).assertExists()
        } finally {scenario.close()}
    }
}
