package com.rahim.paperlauncher

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class Android12Test {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun waterTextureHasVisibleHighlightOnThisAndroidVersion() {
        val sprite=WaterPainter.createSprite()
        val pixels=IntArray(sprite.width*sprite.height)
        sprite.getPixels(pixels,0,sprite.width,0,0,sprite.width,sprite.height)
        assertTrue("Water sprite needs visible body pixels",pixels.count {it ushr 24>60}>100)
        assertTrue("Specular highlight must be visible",pixels.any {it ushr 24>150 && (it and 255)>200})
        File(context.getExternalFilesDir(null),"water-sprite.png").outputStream().use {sprite.compress(Bitmap.CompressFormat.PNG,100,it)}
        sprite.recycle()
    }
    @Test fun pagesFoldersAndMigrationRemainConsistent() {
        context.getSharedPreferences("workspace",Context.MODE_PRIVATE).edit().clear().commit()
        val store=WorkspaceStore(context)
        store.addPage();assertEquals(1,store.page)
        val folder=store.createFolder("Games")
        store.addToFolder("pkg/.A",folder.id);store.moveWidget(10,1)
        store.addPage();store.moveApp("pkg/.B",2)
        store.removeLastPage();assertEquals(1,store.pageOf("pkg/.B"))
        val backup=store.exportJson()
        store.importJson(backup)
        assertEquals(listOf("pkg/.A"),store.folders.single().members)
        store.deleteFolder(folder.id)
        assertEquals(1,store.pageOf("pkg/.A"))
        assertEquals(1,store.pageOf("widget:10"))
        assertEquals(2,WorkspaceStore(context).pages)
    }
    @Test fun launcherNavigationAndRedesignedSettingsWork() {
        context.getSharedPreferences("workspace",Context.MODE_PRIVATE).edit().clear().commit()
        val query=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val pins=context.packageManager.queryIntentActivities(query,0).filter {it.activityInfo.packageName!=context.packageName}
            .map {android.content.ComponentName(it.activityInfo.packageName,it.activityInfo.name).flattenToString()}.distinct().take(12)
        val settings=LauncherSettings(rainEnabled=false,animations=false,pinned=pins)
        context.getSharedPreferences("launcher_settings",Context.MODE_PRIVATE).edit().putString("json",LauncherSettingsStore.encode(settings)).commit()
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        try {
            compose.onNodeWithText("تنظیمات",useUnmergedTree=true).performClick()
            compose.onNodeWithText("خانه، به سبک شما").assertIsDisplayed()
            screenshot("settings-dashboard.png")
            compose.onNodeWithText("ظاهر برنامه‌ها").performClick()
            compose.onNodeWithText("چیدمان و کارت‌ها").assertIsDisplayed()
            compose.onNodeWithText("دسته‌ها").performClick()
            compose.onNodeWithText("بستن").performClick()
            compose.onNodeWithText("برنامه‌ها",useUnmergedTree=true).performClick()
            compose.onNodeWithText("جستجوی برنامه‌ها").assertIsDisplayed()
            screenshot("apps-android12.png")
        } finally {scenario.close()}
        // Leave a real populated Home with rain for the CI screen recording after instrumentation.
        context.getSharedPreferences("launcher_settings",Context.MODE_PRIVATE).edit()
            .putString("json",LauncherSettingsStore.encode(settings.copy(rainEnabled=true))).commit()
    }
    private fun screenshot(name:String) {
        val image=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: error("No screenshot")
        File(context.getExternalFilesDir(null),name).outputStream().use {image.compress(Bitmap.CompressFormat.PNG,100,it)}
        image.recycle()
    }
}
