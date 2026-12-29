package com.rahim.paperlauncher

import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Regression checks for unnecessary composition work, not a physical-device FPS benchmark. */
class DrawerScrollAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private fun activity(block:(ActivityScenario<MainActivity>)->Unit) {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {block(scenario)} finally {scenario.close()}
    }
    @Test fun movingCollisionBoundsRestartsOnlyTheSurfaceConsumerNotTheParent()=activity {scenario ->
        val registry=mutableStateMapOf("app" to RainSurface("app",0f,10f,100f,50f,8f),
            "home:app" to RainSurface("home:app",0f,0f,100f,50f,8f))
        var parentCompositions=0
        scenario.onActivity {it.setContent {
            SideEffect {parentCompositions++}
            WithVisibleSurfaces(registry,false) {surfaces ->Text("${surfaces.size}:${surfaces.single().top}")}
        }}
        compose.waitForIdle()
        var baseline=0
        compose.runOnIdle {baseline=parentCompositions;registry["app"]=RainSurface("app",0f,30f,100f,70f,8f)}
        compose.onNodeWithText("1:30.0").assertExists()
        compose.runOnIdle {assertEquals(baseline,parentCompositions)}
    }
    @Test fun largeDrawerSwipesKeepTheHostOutOfTheGeometryUpdateLoop()=activity {scenario ->
        val registry=mutableStateMapOf<String,RainSurface>()
        val icon=Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888)
        val apps=List(240) {index ->AppEntry("App ${index.toString().padStart(3,'0')}",ComponentName("fixture","fixture.App$index"),icon)}
        val settings=LauncherSettings(animations=false,rainEnabled=false,drawer=DrawerSettings(language="en",alphabet=false,rail=false))
        var hostCompositions=0
        scenario.onActivity {it.setContent {
            SideEffect {hostCompositions++}
            MaterialTheme {Box {
                AppsScreen(apps,settings,registry,"",{},0,{},{})
                // Also exercises live collision updates while the consumer is present.
                WithVisibleSurfaces(registry,false) { }
            }}
        }}
        compose.waitForIdle()
        var baseline=0
        compose.runOnIdle {baseline=hostCompositions}
        compose.onNodeWithTag("apps-list").performTouchInput {swipeUp(durationMillis=250)}
        compose.waitForIdle()
        compose.onNodeWithTag("apps-list").performTouchInput {swipeUp(durationMillis=250)}
        compose.waitForIdle()
        compose.runOnIdle {assertEquals(baseline,hostCompositions);assertTrue(registry.isNotEmpty())}
        compose.onNodeWithTag("apps-list").performScrollToIndex(0)
        compose.onNodeWithTag("shortcut:"+apps.first().component.flattenToString()).assertIsDisplayed()
    }
}
