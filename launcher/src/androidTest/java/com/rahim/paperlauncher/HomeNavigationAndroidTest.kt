package com.rahim.paperlauncher

import android.content.Intent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Isolated UI sources only: does not enable accessibility, lock the device or open notification shade. */
class HomeNavigationAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private fun fixture(eligible:Boolean=true,block:(IntArray)->Unit) {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val counts=IntArray(4)
        val activity=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            activity.onActivity {it.setContent {
                MaterialTheme {
                    Box(Modifier.fillMaxSize().homeNavigation(true,{eligible},{true},
                        {up -> counts[if(up)0 else 1]++},{counts[2]++},{counts[3]++}).testTag("gesture-root")) {
                        LazyColumn(Modifier.fillMaxSize()) {
                            items(60) {Text("Noninteractive workspace $it",Modifier.fillMaxWidth().height(60.dp))}
                        }
                    }
                }
            }}
            compose.waitForIdle();block(counts)
        } finally {activity.close()}
    }
    @Test fun verticalNavigationWinsBeforeLazyColumnScrolling()=fixture {counts ->
        compose.onNodeWithTag("gesture-root").performTouchInput {swipeUp()}
        compose.runOnIdle {assertEquals(1,counts[0]);assertEquals(0,counts[2])}
        compose.onNodeWithTag("gesture-root").performTouchInput {swipeDown()}
        compose.runOnIdle {assertEquals(1,counts[1])}
    }
    @Test fun singleTapDoesNothingDoubleTapAndHoldRemainSeparate()=fixture {counts ->
        compose.onNodeWithTag("gesture-root").performTouchInput {click()}
        compose.runOnIdle {assertArrayEquals(intArrayOf(0,0,0,0),counts)}
        compose.onNodeWithTag("gesture-root").performTouchInput {advanceEventTime(600);doubleClick()}
        compose.runOnIdle {assertEquals(1,counts[3]);assertEquals(0,counts[2])}
        compose.onNodeWithTag("gesture-root").performTouchInput {advanceEventTime(600);longClick()}
        compose.runOnIdle {assertEquals(1,counts[2]);assertEquals(1,counts[3])}
    }
    @Test fun excludedWidgetSurfaceDoesNotTriggerNavigationOrMenu()=fixture(false) {counts ->
        compose.onNodeWithTag("gesture-root").performTouchInput {swipeUp()}
        compose.onNodeWithTag("gesture-root").performTouchInput {doubleClick()}
        compose.onNodeWithTag("gesture-root").performTouchInput {longClick()}
        compose.runOnIdle {assertArrayEquals(intArrayOf(0,0,0,0),counts)}
    }
}
