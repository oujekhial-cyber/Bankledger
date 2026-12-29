package com.rahim.paperlauncher

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.RectF
import android.view.View
import android.widget.FrameLayout
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.dp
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
class AlignedClockWeatherAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun emulatorOnly() {
        assumeTrue(android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
        listOf("workspace","launcher_settings","workspace_transfer_journal","widgets").forEach {context.getSharedPreferences(it,Context.MODE_PRIVATE).edit().clear().commit()}
    }
    @Test fun clockMovesContinuouslyAndDedicatedMenuOpensWithoutMovingLockedLayout() {
        var s by mutableStateOf(LauncherSettings(rainEnabled=false))
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity ->activity.setContent {MaterialTheme {
                val exclusions=remember {mutableStateMapOf<String,Rect>()}
                val surfaces=remember {mutableStateMapOf<String,RainSurface>()}
                Box(Modifier.size(320.dp,600.dp)) {
                    ClockHomeWidget(s,0,2,{s=it},exclusions,surfaces)
                }
            }}}
            compose.onNodeWithTag("home-clock").assertExists()
            compose.onNodeWithTag("home-clock").performTouchInput {
                down(center);advanceEventTime(800);moveBy(Offset(15f,100f),200);up()
            }
            compose.runOnIdle {assertTrue(s.clock.position.y>0f);s=s.copy(homeLocked=true)}
            val locked=s.clock.position
            compose.onNodeWithTag("home-clock").performTouchInput {
                down(center);advanceEventTime(800);moveBy(Offset(20f,100f),200);up()
            }
            compose.runOnIdle {assertEquals(locked,s.clock.position)}
            compose.onNodeWithTag("home-clock").performClick()
            compose.onNodeWithText("ویجت ساعت").assertExists()
            compose.onNodeWithText("روز هفته").assertExists()
        } finally {scenario.close()}
    }
    @Test fun nativeCollisionBoundsExcludeHostPaddingAndInvisibleProviderViews() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val host=TouchWidgetView(context)
            host.removeAllViews();host.setPadding(20,12,20,12)
            val content=FrameLayout(context).apply {setBackgroundColor(Color.WHITE)}
            host.addView(content,FrameLayout.LayoutParams(100,60))
            val hidden=View(context).apply {setBackgroundColor(Color.WHITE);visibility=View.INVISIBLE}
            host.addView(hidden,FrameLayout.LayoutParams(180,110))
            host.measure(View.MeasureSpec.makeMeasureSpec(240,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(160,View.MeasureSpec.EXACTLY))
            host.layout(0,0,240,160)
            val expected=android.graphics.Rect(0,0,100,60)
            host.offsetDescendantRectToMyCoords(content,expected)
            assertEquals(RectF(expected),host.visualBounds())
            assertTrue(host.visualBounds()!!.left>=host.paddingLeft)
            content.visibility=View.INVISIBLE
            assertNull(host.visualBounds())
        }
    }
}
