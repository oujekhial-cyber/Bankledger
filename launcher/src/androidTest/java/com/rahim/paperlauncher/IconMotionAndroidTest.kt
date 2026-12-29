package com.rahim.paperlauncher

import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.core.content.FileProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(AndroidJUnit4::class)
class IconMotionAndroidTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun emulatorOnly() {
        assumeTrue(android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
        LauncherIcons.clearCache()
    }
    private fun solid(color:Int)=Bitmap.createBitmap(120,120,Bitmap.Config.ARGB_8888).apply {eraseColor(color)}
    @Test fun rendererUsesPortableImageMasksAndBoundedCacheWithFallback() {
        val blue=solid(Color.BLUE)
        val bytes=ByteArrayOutputStream().also {blue.compress(Bitmap.CompressFormat.PNG,100,it)}.toByteArray()
        val s=IconSettings("circle",listOf(AppIconOverride("a","",Base64.encodeToString(bytes,Base64.NO_WRAP))))
        val rendered=LauncherIcons.render("a","",s) {error("Custom image should replace original")}
        assertEquals(Color.BLUE,rendered.getPixel(60,60));assertEquals(0,Color.alpha(rendered.getPixel(0,0)))
        assertSame(rendered,LauncherIcons.render("a","",s) {error("Expected cache hit")})
        assertTrue(LauncherIcons.cachedBytes()<=4*1024*1024)
        val fallback=LauncherIcons.render("b","",IconSettings(overrides=listOf(AppIconOverride("b",image="AAAA")))) {solid(Color.RED)}
        assertEquals(Color.RED,fallback.getPixel(60,60))
        LauncherIcons.clearCache();assertEquals(0,LauncherIcons.cachedBytes())
        assertEquals(Color.BLUE,rendered.getPixel(60,60)) // Eviction must not recycle visible bitmaps.
    }
    @Test fun catalogSnapshotIsBoundedConfigurationAwareAndPackageRevisionInvalidatesBitmap() {
        val icon=solid(Color.BLUE)
        val entries=(0 until 160).map {i ->AppEntry("App $i",ComponentName("fixture.catalog","fixture.catalog.A$i"),icon)}
        val priority=entries.last().component.flattenToString()
        AppCatalogSnapshot.store("",IconSettings(),entries,setOf(priority))
        assertEquals(128,AppCatalogSnapshot.peek("",IconSettings()).size)
        assertEquals(priority,AppCatalogSnapshot.peek("",IconSettings()).first().component.flattenToString())
        assertTrue(AppCatalogSnapshot.peek("other.pack",IconSettings()).isEmpty())
        assertTrue(AppCatalogSnapshot.peek("",IconSettings(shape="circle")).isEmpty())
        val old=LauncherIcons.render("revision-fixture","",IconSettings(),"old") {solid(Color.BLUE)}
        assertSame(old,LauncherIcons.render("revision-fixture","",IconSettings(),"old") {error("Must reuse")})
        val updated=LauncherIcons.render("revision-fixture","",IconSettings(),"new") {solid(Color.RED)}
        assertNotSame(old,updated);assertEquals(Color.RED,updated.getPixel(60,60))
        AppCatalogSnapshot.clear();assertTrue(AppCatalogSnapshot.peek("",IconSettings()).isEmpty())
        assertFalse(old.isRecycled)
    }
    @Test fun pickerImportUsesProviderStreamNormalizesAndRejectsOversizedInput() {
        val dir=File(context.cacheDir,"updates").apply {mkdirs()}
        val file=File(dir,"fixture-icon.png")
        try {
            file.outputStream().use {solid(Color.GREEN).compress(Bitmap.CompressFormat.PNG,100,it)}
            val uri=FileProvider.getUriForFile(context,context.packageName+".updates",file)
            val image=LauncherIcons.importImage(context,uri)
            assertTrue(image.length<=IconSettings.MAX_IMAGE_CHARS)
            val stored=LauncherSettings(icons=IconSettings(overrides=listOf(AppIconOverride("a",image=image))))
            val restored=LauncherSettingsStore.decode(LauncherSettingsStore.encode(stored))
            val bitmap=LauncherIcons.render("a","",restored.icons) {error("Expected restored image")}
            assertEquals(Color.GREEN,bitmap.getPixel(60,60))
            file.outputStream().use {it.write(ByteArray(2*1024*1024+1))}
            assertTrue(runCatching {LauncherIcons.importImage(context,uri)}.isFailure)
        } finally {file.delete()}
    }
    @Test fun editorSavesAndResetsOnlySelectedApp() {
        val app=AppEntry("Camera",ComponentName("fixture.app","fixture.app.Main"),solid(Color.BLUE))
        val id=app.component.flattenToString()
        var latest=LauncherSettings(icons=IconSettings("circle",listOf(AppIconOverride("other","Keep"))))
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {
                var s by remember {mutableStateOf(latest)}
                MaterialTheme {IconEditor(app,s,{s=it;latest=it},{},{})}
            }}
            compose.onNodeWithTag("custom-icon-label").performTextInput("دوربین من")
            compose.onNodeWithTag("custom-icon-save").performScrollTo().performClick()
            compose.runOnIdle {assertEquals("دوربین من",latest.icons.overrides.first {it.component==id}.label)}
            compose.onNodeWithTag("custom-icon-reset").performScrollTo().performClick()
            compose.runOnIdle {assertEquals(listOf("other"),latest.icons.overrides.map {it.component});assertEquals("circle",latest.icons.shape)}
        } finally {scenario.close()}
    }
    @Test fun sharedMotionDisabledSceneAndSettingsPreviewRemainFunctional() {
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java))
        try {
            scenario.onActivity {activity -> activity.setContent {
                var page by remember {mutableIntStateOf(0)}
                MaterialTheme {CompositionLocalProvider(LocalLauncherMotion provides LauncherMotion(enabled=false,systemEnabled=true)) {
                    Column {
                        TextButton(onClick={page++}){Text("Next page fixture")}
                        LauncherScene(page) {Text("Fixture page $it")}
                    }
                }}
            }}
            compose.onNodeWithText("Next page fixture").performClick()
            compose.onNodeWithText("Fixture page 1").assertExists()
            compose.onNodeWithText("Fixture page 0").assertDoesNotExist()
        } finally {scenario.close()}
    }
}
