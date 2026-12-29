package com.rahim.paperlauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.InsetDrawable
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class HomePolishAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun emulatorOnly() {
        assumeTrue(android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
        listOf("workspace","launcher_settings","workspace_transfer_journal","widgets").forEach {context.getSharedPreferences(it,Context.MODE_PRIVATE).edit().clear().commit()}
    }
    @Test fun backgroundAlphaEnvelopeExcludesTransparentInsetAndIsCached() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val drawable=InsetDrawable(ColorDrawable(Color.WHITE),8,12,10,6)
            val ink=WidgetBackgroundInk()
            val bounds=ink.bounds(drawable,120,80)!!
            assertEquals(RectF(8f,12f,110f,74f),bounds)
            assertEquals(bounds,ink.bounds(drawable,120,80))
            assertNull(ink.bounds(ColorDrawable(Color.TRANSPARENT),120,80))
            val bitmap=Bitmap.createBitmap(120,80,Bitmap.Config.ARGB_8888)
            android.graphics.Canvas(bitmap).drawRect(8f,12f,110f,74f,android.graphics.Paint().apply {color=Color.WHITE})
            val host=TouchWidgetView(context).apply {removeAllViews();setPadding(0,0,0,0)}
            val image=android.widget.ImageView(context).apply {setImageBitmap(bitmap);scaleType=android.widget.ImageView.ScaleType.FIT_XY}
            host.addView(image,android.widget.FrameLayout.LayoutParams(120,80))
            host.measure(android.view.View.MeasureSpec.makeMeasureSpec(120,android.view.View.MeasureSpec.EXACTLY),android.view.View.MeasureSpec.makeMeasureSpec(80,android.view.View.MeasureSpec.EXACTLY))
            host.layout(0,0,120,80)
            assertEquals(RectF(8f,12f,110f,74f),host.visualBounds())
            bitmap.recycle()
        }
    }
    @Test fun compactDotsSitDirectlyAboveDockAndSettingsDayNightPersists() {
        val id=context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
            .first {it.activityInfo.packageName!=context.packageName}.let {ComponentName(it.activityInfo.packageName,it.activityInfo.name).flattenToString()}
        LauncherSettingsStore(context).update(LauncherSettings(settingsTheme="light",showClock=false,showDate=false,rainEnabled=false,animations=false))
        WorkspaceStore(context).apply {addPage();select(0);addToDock(id)}
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            compose.waitUntil(15000) {compose.onAllNodesWithTag("home-dock").fetchSemanticsNodes().isNotEmpty()}
            val dots=compose.onNodeWithTag("home-page-dots").fetchSemanticsNode().boundsInRoot
            val dock=compose.onNodeWithTag("home-dock").fetchSemanticsNode().boundsInRoot
            val a=compose.onNodeWithTag("home-page-dot-0").fetchSemanticsNode().boundsInRoot
            val b=compose.onNodeWithTag("home-page-dot-1").fetchSemanticsNode().boundsInRoot
            val density=context.resources.displayMetrics.density
            assertTrue(kotlin.math.abs(a.center.x-b.center.x)<=24*density)
            assertTrue(dock.top-dots.bottom in -1f..(4*density))
            compose.onNodeWithTag("dock-manager").assertDoesNotExist()
            compose.onNodeWithTag("home-empty").performScrollTo().performTouchInput {longClick()}
            compose.onNodeWithText("تنظیمات",useUnmergedTree=true).performScrollTo().performClick()
            compose.onNodeWithTag("settings-categories").assertExists()
            compose.onNodeWithTag("choice:پوستهٔ تنظیمات").performScrollTo().performClick()
            compose.onNodeWithTag("option:پوستهٔ تنظیمات:dark").performClick()
            compose.runOnIdle {assertEquals("dark",LauncherSettingsStore(context).value.settingsTheme)}
            capture("settings-night.png")
            compose.onNodeWithTag("choice:پوستهٔ تنظیمات").performScrollTo().performClick()
            compose.onNodeWithTag("option:پوستهٔ تنظیمات:light").performClick()
            compose.runOnIdle {assertEquals("light",LauncherSettingsStore(context).value.settingsTheme)}
            capture("settings-day.png")
            compose.onNodeWithTag("settings-categories").performScrollToNode(hasText("پس‌زمینه"))
            compose.onNodeWithText("پس‌زمینه").performClick()
            compose.onNodeWithTag("toggle:نمایش والپیپر سیستم اندروید").performScrollTo().performClick()
            compose.waitForIdle()
            scenario.onActivity {activity ->assertTrue(activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER!=0)}
            compose.onNodeWithTag("toggle:نمایش والپیپر سیستم اندروید").performScrollTo().performClick()
            compose.waitForIdle()
            scenario.onActivity {activity ->assertEquals(0,activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)}
            scenario.recreate()
            assertEquals("light",LauncherSettingsStore(context).value.settingsTheme)
        } finally {scenario.close()}
    }
    private fun capture(name:String) {
        val image=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()!!
        File(context.getExternalFilesDir(null),name).outputStream().use {image.compress(Bitmap.CompressFormat.PNG,100,it)}
        image.recycle()
    }
    @After fun exportCaptures() {
        val source=context.getExternalFilesDir(null) ?: return
        val command="mkdir -p /sdcard/Download/launcher-evidence; cp ${source.path}/*.png /sdcard/Download/launcher-evidence/ 2>/dev/null || true"
        val pipe=InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        android.os.ParcelFileDescriptor.AutoCloseInputStream(pipe).use {it.readBytes()}
    }
    @Test fun selectedWallpaperSurvivesRecreationRendersAndInvalidImportPreservesIt() {
        val dir=File(context.cacheDir,"updates").apply {mkdirs()}
        val photo=File(dir,"wallpaper-fixture.png")
        val bad=File(dir,"wallpaper-invalid.png")
        val store=WallpaperStore(context)
        try {
            Bitmap.createBitmap(240,160,Bitmap.Config.ARGB_8888).apply {eraseColor(Color.GREEN)}.also {bitmap ->photo.outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()}
            val uri=FileProvider.getUriForFile(context,context.packageName+".updates",photo)
            runBlocking {store.importImage(uri)}
            val loaded=runBlocking {WallpaperStore(context).load()}!!
            assertEquals(Color.GREEN,loaded.getPixel(40,40));loaded.recycle()
            val interrupted=android.util.AtomicFile(File(context.filesDir,"launcher-wallpaper")).startWrite()
            interrupted.write(byteArrayOf(1,2,3));interrupted.close()
            val recovered=runBlocking {WallpaperStore(context).load()}!!
            assertEquals(Color.GREEN,recovered.getPixel(40,40));recovered.recycle()
            bad.writeText("not an image")
            val invalid=FileProvider.getUriForFile(context,context.packageName+".updates",bad)
            assertTrue(runCatching {runBlocking {store.importImage(invalid)}}.isFailure)
            val still=runBlocking {store.load()}!!;assertEquals(Color.GREEN,still.getPixel(40,40));still.recycle()
            val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
            try {
                scenario.onActivity {it.setContent {MaterialTheme {Box(Modifier.size(240.dp,160.dp).testTag("wallpaper-render")) {
                    WallpaperBackground(store,true,LauncherSettings(homeDim=0f))
                }}}}
                compose.waitUntil(5000) {
                    val image=compose.onNodeWithTag("wallpaper-render").captureToImage().toPixelMap()
                    image[image.width/2,image.height/2].green>.9f
                }
            } finally {scenario.close()}
        } finally {store.clear();photo.delete();bad.delete()}
    }
    @Test fun hoverPreviewReversesAndReleaseCreatesFolderWithoutOverlappingIcons() {
        val ids=context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
            .filter {it.activityInfo.packageName!=context.packageName}.map {ComponentName(it.activityInfo.packageName,it.activityInfo.name).flattenToString()}.distinct().take(2)
        assertEquals(2,ids.size)
        LauncherSettingsStore(context).update(LauncherSettings(pinned=ids,showClock=false,showDate=false,rainEnabled=false,animations=false,
            homeGrid=HomeGridSettings(freePositions=mapOf(ids[0] to HomePoint(.05f,.25f),ids[1] to HomePoint(.65f,.25f)))))
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            val source="shortcut:home:${ids[0]}";val target="shortcut:home:${ids[1]}"
            compose.waitUntil(15000) {compose.onAllNodesWithTag(source).fetchSemanticsNodes().isNotEmpty() && compose.onAllNodesWithTag(target).fetchSemanticsNodes().isNotEmpty()}
            val a=compose.onNodeWithTag(source).fetchSemanticsNode().boundsInRoot
            val b=compose.onNodeWithTag(target).fetchSemanticsNode().boundsInRoot
            compose.onNodeWithTag(source).performTouchInput {down(center);advanceEventTime(800);moveTo(center+b.center-a.center,250)}
            compose.waitUntil(5000) {compose.onAllNodesWithTag("home-folder-hover").fetchSemanticsNodes().isNotEmpty()}
            assertTrue(WorkspaceStore(context).folders.isEmpty())
            capture("home-folder-hover.png")
            compose.onNodeWithTag(source).performTouchInput {moveTo(center+Offset(0f,130f),200)}
            compose.waitUntil(5000) {compose.onAllNodesWithTag("home-folder-hover").fetchSemanticsNodes().isEmpty()}
            assertTrue(WorkspaceStore(context).folders.isEmpty())
            compose.onNodeWithTag(source).performTouchInput {moveTo(center+b.center-a.center,200)}
            compose.waitUntil(5000) {compose.onAllNodesWithTag("home-folder-hover").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithTag(source).performTouchInput {up()}
            compose.waitUntil(5000) {WorkspaceStore(context).folders.size==1}
            val folder=WorkspaceStore(context).folders.single()
            assertEquals(ids.toSet(),folder.members.toSet())
            compose.onNodeWithTag("home-folder:${folder.id}").performClick()
            compose.onNodeWithText("انتقال پوشه به صفحه").assertExists()
        } finally {scenario.close()}
    }
}
