package com.rahim.paperlauncher

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Before
import org.junit.After
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class Android12Test {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun emulatorOnly() {
        Assume.assumeTrue("Fixture tests must not overwrite a physical user's launcher settings",
            android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
    }
    @After fun exportEvidenceBeforeTestApkCleanup() {
        val source=context.getExternalFilesDir(null) ?: return
        val command="mkdir -p /sdcard/Download/launcher-evidence; cp ${source.path}/*.png /sdcard/Download/launcher-evidence/ 2>/dev/null || true"
        val pipe=InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        android.os.ParcelFileDescriptor.AutoCloseInputStream(pipe).use {it.readBytes()}
    }
    @Test fun waterTextureHasVisibleHighlightOnThisAndroidVersion() {
        val sprite=WaterPainter.createSprite()
        val pixels=IntArray(sprite.width*sprite.height)
        sprite.getPixels(pixels,0,sprite.width,0,0,sprite.width,sprite.height)
        assertTrue("Water sprite needs visible body pixels",pixels.count {it ushr 24>60}>100)
        assertTrue("Specular highlight must be visible",pixels.any {it ushr 24>150 && (it and 255)>200})
        File(context.getExternalFilesDir(null),"water-sprite.png").outputStream().use {sprite.compress(Bitmap.CompressFormat.PNG,100,it)}
        sprite.recycle()
        val rendered=Bitmap.createBitmap(180,180,Bitmap.Config.ARGB_8888)
        val base=0xffb85068.toInt()
        rendered.eraseColor(base)
        CanvasDrawScope().draw(Density(3f),LayoutDirection.Ltr,ComposeCanvas(rendered.asImageBitmap()),Size(180f,180f)) {
            scale(3f,3f,pivot=androidx.compose.ui.geometry.Offset.Zero) {WaterPainter().paint(this,30f,30f,1.2f,1.4f,.8f)}
        }
        val actual=IntArray(180*180)
        rendered.getPixels(actual,0,180,0,0,180,180)
        assertTrue("Small falling water bead must visibly composite on a real card color",actual.count {it!=base}>=5)
        File(context.getExternalFilesDir(null),"water-render-android12.png").outputStream().use {rendered.compress(Bitmap.CompressFormat.PNG,100,it)}
        rendered.recycle()
    }
    @Test fun waterImpactAndRunoffFramesUseProductionRenderer() {
        val engine=RainEngine(42)
        val card=RainSurface("card",24f,90f,230f,156f,14f)
        engine.drops+=RainDrop(105f,89f,0f,430f,1.8f)
        engine.beads+=Bead("card",.75f,.985f,3f)
        engine.beads+=Bead("card",.4f,.5f,2.6f)
        val water=WaterPainter()
        var highlightsAboveCard=0
        for(frame in 0..24) {
            engine.step(1f/60,360f,400f,listOf(card),0f,1f)
            if(frame !in listOf(4,9,16,24))continue
            val bitmap=Bitmap.createBitmap(1080,1200,Bitmap.Config.ARGB_8888)
            CanvasDrawScope().draw(Density(3f),LayoutDirection.Ltr,ComposeCanvas(bitmap.asImageBitmap()),Size(1080f,1200f)) {
                drawRect(androidx.compose.ui.graphics.Color(0xFF100D16))
                scale(3f,3f,pivot=androidx.compose.ui.geometry.Offset.Zero) {
                    drawRoundRect(androidx.compose.ui.graphics.Color(0xFFB85068),androidx.compose.ui.geometry.Offset(card.left,card.top),
                        Size(card.right-card.left,card.bottom-card.top),androidx.compose.ui.geometry.CornerRadius(14f,14f))
                    renderWater(engine,listOf(card),water,1.25f)
                }
            }
            val pixels=IntArray(1080*1200);bitmap.getPixels(pixels,0,1080,0,0,1080,1200)
            highlightsAboveCard+=pixels.slice(70*3*1080 until 90*3*1080).count {(it and 255)>80}
            File(context.getExternalFilesDir(null),"water-production-frame-$frame.png").outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
            bitmap.recycle()
        }
        assertTrue("Collision needs a visible contact splash above the actual card",highlightsAboveCard>20)
        assertTrue("Edge bead must detach into real runoff",engine.drops.any {it.runoff})
        assertTrue("Sliding surface water must leave a fading wet trail",engine.trails.isNotEmpty())
    }
    @Test fun diagonalSideSplashesRenderOutwardInBothDirections() {
        val card=RainSurface("side",100f,90f,200f,220f,15f)
        for(wind in listOf(-.35f,.35f)) {
            val engine=RainEngine(42)
            engine.drops+=RainDrop(if(wind>0)98f else 202f,145f,0f,430f,1.8f)
            repeat(3) {engine.step(1f/60,300f,300f,listOf(card),0f,1f,wind)}
            assertEquals(1,engine.impacts)
            val image=Bitmap.createBitmap(900,900,Bitmap.Config.ARGB_8888)
            val background=0xff100d16.toInt()
            image.eraseColor(background)
            CanvasDrawScope().draw(Density(3f),LayoutDirection.Ltr,ComposeCanvas(image.asImageBitmap()),Size(900f,900f)) {
                scale(3f,3f,pivot=androidx.compose.ui.geometry.Offset.Zero) {
                    drawRoundRect(androidx.compose.ui.graphics.Color(0xFFB85068),androidx.compose.ui.geometry.Offset(card.left,card.top),
                        Size(card.right-card.left,card.bottom-card.top),androidx.compose.ui.geometry.CornerRadius(15f,15f))
                    renderWater(engine,listOf(card),WaterPainter(),1.25f)
                }
            }
            val outside=IntArray(45*180)
            image.getPixels(outside,0,45,if(wind>0)255 else 601,360,45,180)
            assertTrue("Side impact must visibly splash OUTSIDE the icon",outside.count {it!=background}>20)
            val direction=if(wind>0)"from-left" else "from-right"
            File(context.getExternalFilesDir(null),"water-diagonal-$direction.png").outputStream().use {image.compress(Bitmap.CompressFormat.PNG,100,it)}
            image.recycle()
        }
    }
    @Test fun unavailableIconPackFallsBack() {assertNull(IconPacks.load(context,"not.installed.package"))}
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
            openHomeAction("تنظیمات")
            compose.onNodeWithText("خانه، به سبک شما").assertIsDisplayed()
            screenshot("settings-dashboard.png")
            compose.onNodeWithText("ظاهر برنامه‌ها").performClick()
            compose.onNodeWithText("چیدمان و کارت‌ها").assertIsDisplayed()
            compose.onNodeWithText("دسته‌ها").performClick()
            compose.onNodeWithText("بستن").performClick()
            openHomeAction("برنامه‌ها")
            compose.onNodeWithText("جستجوی برنامه‌ها").assertIsDisplayed()
            screenshot("apps-android12.png")
        } finally {scenario.close()}
        // Leave a real populated Home with rain for the CI screen recording after instrumentation.
        context.getSharedPreferences("launcher_settings",Context.MODE_PRIVATE).edit()
            .putString("json",LauncherSettingsStore.encode(settings.copy(rainEnabled=true))).commit()
    }
    @Test fun referenceReplacesCapsulesAndClassicSwitchSurvivesRestart() {
        context.getSharedPreferences("workspace",Context.MODE_PRIVATE).edit().clear().commit()
        val query=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val pins=context.packageManager.queryIntentActivities(query,0).filter {it.activityInfo.packageName!=context.packageName}
            .map {android.content.ComponentName(it.activityInfo.packageName,it.activityInfo.name).flattenToString()}.distinct().take(4)
        assertTrue(pins.isNotEmpty())
        val prefs=context.getSharedPreferences("launcher_settings",Context.MODE_PRIVATE)
        prefs.edit().putString("json",LauncherSettingsStore.encode(LauncherSettings(pinned=pins,rainEnabled=false,showClock=false))).commit()
        val intent=Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val scenario=ActivityScenario.launch<MainActivity>(intent)
        try {
            compose.waitUntil(15_000) {compose.onAllNodesWithTag("shortcut:home:"+pins.first()).fetchSemanticsNodes().isNotEmpty()}
            val node=compose.onNodeWithTag("shortcut:home:"+pins.first())
            node.assertIsDisplayed()
            val bounds=node.fetchSemanticsNode().boundsInRoot
            val density=context.resources.displayMetrics.density
            assertEquals(60f,bounds.height/density,1f)
            assertTrue("Reference grid must leave space for three columns",bounds.width/density<150f)
            assertEquals("reference",LauncherSettingsStore(context).value.visualStyle)
            if(pins.size==4) {
                val last=compose.onNodeWithTag("shortcut:home:"+pins.last()).fetchSemanticsNode().boundsInRoot
                assertTrue("Incomplete reference row must be centered",last.left>bounds.left+bounds.width*.8f)
            }
            screenshot("reference-home.png")
            openHomeAction("تنظیمات")
            compose.onNodeWithText("ظاهر برنامه‌ها").performClick()
            compose.onNodeWithTag("slider:میزان شیشه‌ای‌بودن آیکون و کارت (%)").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) {it(85f)}
            compose.waitForIdle()
            assertEquals(.85f,LauncherSettingsStore.decode(prefs.getString("json","{}")!!).iconGlass,.01f)
            chooseSetting("سبک نمایش","classic")
            compose.waitForIdle()
            assertEquals("classic",LauncherSettingsStore.decode(prefs.getString("json","{}")!!).visualStyle)
            compose.onNodeWithText("دسته‌ها").performClick()
            compose.onNodeWithText("بستن").performClick()
            compose.waitUntil(15_000) {compose.onAllNodesWithTag("shortcut:home:"+pins.first()).fetchSemanticsNodes().isNotEmpty()}
            screenshot("classic-home.png")
            openHomeAction("تنظیمات")
            compose.onNodeWithTag("settings-categories").performScrollToNode(hasText("باران و سازگاری"))
            compose.onNodeWithText("باران و سازگاری").performClick()
            for((mode,label) in listOf("rain" to "بارانی","snow" to "برفی","sunny" to "آفتابی","lightning" to "رعد و برق","storm" to "طوفانی","fog" to "مه‌آلود")) {
                chooseSetting("حالت",mode)
                compose.waitForIdle()
                assertEquals(mode,LauncherSettingsStore.decode(prefs.getString("json","{}")!!).weather)
            }

        } finally {scenario.close()}
        val restarted=ActivityScenario.launch<MainActivity>(intent)
        try {
            compose.waitForIdle()
            assertEquals("classic",LauncherSettingsStore(context).value.visualStyle)
            assertEquals("fog",LauncherSettingsStore(context).value.weather)
            compose.waitUntil(15_000) {compose.onAllNodesWithTag("shortcut:home:"+pins.first()).fetchSemanticsNodes().isNotEmpty()}
            val bounds=compose.onNodeWithTag("shortcut:home:"+pins.first()).fetchSemanticsNode().boundsInRoot
            assertEquals(60f,bounds.height/context.resources.displayMetrics.density,1f)
        } finally {restarted.close()}
    }
    @Test fun allWeatherMaterialsRenderUsingProductionPainters() {
        val card=RainSurface("weather-card",40f,130f,220f,190f,14f)
        for(mode in weatherModes) {
            val scene=WeatherEngine(mode,42)
            val rain=RainEngine(42)
            // Include the first slow lightning pulse, not an invented test-only flash.
            var sampled=false
            for(frame in 0..1000) {
                scene.step(1f/60,280f,360f,listOf(card),.8f)
                if(mode in listOf("rain","storm","lightning"))rain.step(1f/60,280f,360f,listOf(card),.8f,1f,if(mode=="storm")scene.gust() else 0f)
                val capture=if(mode in listOf("storm","lightning"))scene.flash>.5f else frame==180
                if(!capture)continue
                val image=Bitmap.createBitmap(840,1080,Bitmap.Config.ARGB_8888)
                val base=0xff170e19.toInt();image.eraseColor(base)
                CanvasDrawScope().draw(Density(3f),LayoutDirection.Ltr,ComposeCanvas(image.asImageBitmap()),Size(840f,1080f)) {
                    scale(3f,3f,pivot=androidx.compose.ui.geometry.Offset.Zero) {
                        drawRoundRect(androidx.compose.ui.graphics.Brush.linearGradient(referenceCardColors("weather-card")),androidx.compose.ui.geometry.Offset(card.left,card.top),Size(180f,60f),androidx.compose.ui.geometry.CornerRadius(14f,14f))
                        if(mode in listOf("rain","storm","lightning"))renderWater(rain,listOf(card),WaterPainter(),1.25f)
                        renderAtmosphere(scene,listOf(card),280f,360f,.8f,true)
                    }
                }
                val above=IntArray(840*360);image.getPixels(above,0,840,0,0,840,360)
                assertTrue("$mode must be visibly rendered, not an empty control",above.count {it!=base}>20)
                File(context.getExternalFilesDir(null),"weather-$mode-production.png").outputStream().use {image.compress(Bitmap.CompressFormat.PNG,100,it)}
                image.recycle();sampled=true;break
            }
            assertTrue("$mode needs a production sample",sampled)
        }
    }
    @Test fun blankLongPressAndAlphabetMagnifierWork() {
        context.getSharedPreferences("workspace",Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("launcher_settings",Context.MODE_PRIVATE).edit().putString("json",LauncherSettingsStore.encode(LauncherSettings(rainEnabled=false,homeTouchMenu=false,showClock=false))).commit()
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        try {
            compose.onNodeWithTag("home-empty").performScrollTo().performTouchInput {longClick()}
            compose.onNodeWithText("FasaLauncher").assertIsDisplayed()
            screenshot("fasa-home-context-menu.png")
            compose.onNodeWithText("برنامه‌ها",useUnmergedTree=true).performScrollTo().performClick()
            compose.waitUntil(15_000) {compose.onAllNodesWithTag("alphabet-rail").fetchSemanticsNodes().isNotEmpty()}
            val rail=compose.onNodeWithTag("alphabet-rail")
            rail.performTouchInput {down(androidx.compose.ui.geometry.Offset(width/2f,height*.35f));moveTo(androidx.compose.ui.geometry.Offset(width/2f,height*.7f))}
            compose.onNodeWithTag("alphabet-bubble").assertIsDisplayed()
            screenshot("fasa-alphabet-magnifier.png")
            rail.performTouchInput {up()}
            compose.onNodeWithTag("alphabet-bubble").assertDoesNotExist()
        } finally {scenario.close()}
    }
    @Test fun realRemoteWidgetLongPressResizeAndDragPersist() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val grant=instrumentation.uiAutomation.executeShellCommand("appwidget grantbind --package ${context.packageName} --user 0")
        android.os.ParcelFileDescriptor.AutoCloseInputStream(grant).use {it.readBytes()}
        context.getSharedPreferences("workspace",Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("launcher_settings",Context.MODE_PRIVATE).edit().putString("json",LauncherSettingsStore.encode(LauncherSettings(rainEnabled=false,showClock=false,showDate=false))).commit()
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        var controller:WidgetController?=null
        var ids=emptyList<Int>()
        try {
            scenario.onActivity {activity->
                val field=MainActivity::class.java.getDeclaredField("widgets");field.isAccessible=true
                val host=field.get(activity) as WidgetController;controller=host
                val provider=host.providers().first {it.provider.className==TestWidgetProvider::class.java.name}
                val before=host.ids.toSet();host.add(provider);host.add(provider)
                ids=host.ids.filter {it !in before}
            }
            assertEquals("Bind two real test-APK RemoteViews widgets",2,ids.size)
            val id=ids.first()
            compose.waitUntil(15_000) {compose.onAllNodesWithTag("widget-editor:$id").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithTag("widget-editor:$id").performTouchInput {down(center)}
            compose.waitUntil(5000) {compose.onAllNodesWithTag("widget-resize:$id").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithTag("widget-editor:$id").performTouchInput {up()}
            screenshot("fasa-real-widget-edit.png")
            val density=context.resources.displayMetrics.density
            val beforeHeight=controller!!.height(id)
            compose.onNodeWithTag("widget-resize:$id").performTouchInput {swipe(center,center+androidx.compose.ui.geometry.Offset(-24*density,48*density),600)}
            compose.waitForIdle()
            assertTrue(controller!!.height(id)>beforeHeight)
            assertTrue(controller!!.width(id)<1f)
            val savedHeight=controller!!.height(id)
            compose.onNodeWithTag("widget-move:$id").performTouchInput {swipe(center,center+androidx.compose.ui.geometry.Offset(0f,(savedHeight+60)*density),600)}
            compose.waitForIdle()
            assertEquals(ids.last(),controller!!.ids.first())
            assertEquals(savedHeight,context.getSharedPreferences("widgets",Context.MODE_PRIVATE).getInt("height:$id",0))
            screenshot("fasa-real-widget-resized.png")
        } finally {
            scenario.onActivity {ids.forEach {controller?.remove(it)}}
            scenario.close()
            val revoke=instrumentation.uiAutomation.executeShellCommand("appwidget revokebind --package ${context.packageName} --user 0")
            android.os.ParcelFileDescriptor.AutoCloseInputStream(revoke).use {it.readBytes()}
        }
    }
    @Test fun branchedLightningActuallyIlluminatesTheScreen() {
        val scene=WeatherEngine("lightning",7)
        repeat(1000) {if(scene.flash<.5f)scene.step(1f/60,240f,360f,emptyList(),.9f)}
        assertTrue(scene.flash>=.5f)
        assertTrue(scene.branches.size>6)
        fun capture(light:Boolean):Bitmap {
            val bitmap=Bitmap.createBitmap(480,720,Bitmap.Config.ARGB_8888);bitmap.eraseColor(0xff111421.toInt())
            CanvasDrawScope().draw(Density(2f),LayoutDirection.Ltr,ComposeCanvas(bitmap.asImageBitmap()),Size(480f,720f)) {
                scale(2f,2f,pivot=androidx.compose.ui.geometry.Offset.Zero) {renderAtmosphere(scene,emptyList(),240f,360f,.9f,light)}
            }
            return bitmap
        }
        val off=capture(false);val on=capture(true)
        val a=IntArray(480*720);val b=IntArray(a.size)
        off.getPixels(a,0,480,0,0,480,720);on.getPixels(b,0,480,0,0,480,720)
        assertTrue("Lightning must brighten the scene beyond its narrow bolt",a.indices.count {i->((b[i] ushr 16) and 255)>((a[i] ushr 16) and 255)}>a.size*.85f)
        File(context.getExternalFilesDir(null),"fasa-lightning-screen-illumination.png").outputStream().use {on.compress(Bitmap.CompressFormat.PNG,100,it)}
        off.recycle();on.recycle()
    }
    @Test fun dockPersistsReordersAndCanBeRemovedWithoutDeletingHomeShortcut() {
        context.getSharedPreferences("workspace",Context.MODE_PRIVATE).edit().clear().commit()
        val query=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val ids=context.packageManager.queryIntentActivities(query,0)
            .filter {it.activityInfo.packageName!=context.packageName}
            .map {android.content.ComponentName(it.activityInfo.packageName,it.activityInfo.name).flattenToString()}.distinct().take(2)
        assertTrue(ids.isNotEmpty())
        val store=WorkspaceStore(context)
        ids.forEach(store::addToDock)
        if(ids.size>1) store.moveInDock(ids.last(),-1)
        val expected=store.dock
        assertEquals(expected,WorkspaceStore(context).dock)
        assertEquals(expected,WorkspaceCodec.decode(store.exportJson(false)).dock)
        val settings=LauncherSettings(pinned=listOf(ids.first()),rainEnabled=false,animations=false)
        context.getSharedPreferences("launcher_settings",Context.MODE_PRIVATE).edit()
            .putString("json",LauncherSettingsStore.encode(settings)).commit()
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        val tag="shortcut:home:dock:"+ids.first()
        try {
            compose.waitUntil(15_000) {compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithTag("home-dock").assertIsDisplayed()
            scenario.recreate()
            compose.waitUntil(15_000) {compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithTag(tag).performTouchInput {longClick()}
            compose.onNodeWithText("برداشتن از داک").performScrollTo().performClick()
            compose.waitUntil(5000) {compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()}
            assertFalse(ids.first() in WorkspaceStore(context).dock)
            assertTrue(ids.first() in LauncherSettingsStore(context).value.pinned)
            screenshot("fasa-dock-base.png")
        } finally {
            scenario.close()
            context.getSharedPreferences("workspace",Context.MODE_PRIVATE).edit().remove("dock").commit()
        }
    }
    @Test fun dockSettingsPreviewAndRowsSurviveRecreation() {
        context.getSharedPreferences("workspace",Context.MODE_PRIVATE).edit().clear().commit()
        val query=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val ids=context.packageManager.queryIntentActivities(query,0).filter {it.activityInfo.packageName!=context.packageName}
            .map {android.content.ComponentName(it.activityInfo.packageName,it.activityInfo.name).flattenToString()}.distinct().take(2)
        assertEquals(2,ids.size)
        val store=WorkspaceStore(context);ids.forEach(store::addToDock)
        context.getSharedPreferences("launcher_settings",Context.MODE_PRIVATE).edit()
            .putString("json",LauncherSettingsStore.encode(LauncherSettings(rainEnabled=false,animations=false))).commit()
        val scenario=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        try {
            compose.waitUntil(15_000) {compose.onAllNodesWithTag("home-dock").fetchSemanticsNodes().isNotEmpty()}
            val height=compose.onNodeWithTag("home-dock").fetchSemanticsNode().boundsInRoot.height
            openHomeAction("تنظیمات")
            compose.onNodeWithTag("settings-categories").performScrollToNode(hasText("داک"))
            compose.onNodeWithText("داک").performClick()
            compose.onNodeWithTag("slider:ردیف‌های داک").performScrollTo()
                .performSemanticsAction(SemanticsActions.SetProgress) {it(2f)}
            compose.waitForIdle()
            assertEquals(2,LauncherSettingsStore(context).value.dock.rows)
            compose.onNodeWithTag("dock-preview").performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("toggle:نمایش داک").performScrollTo().performClick()
            compose.waitForIdle()
            assertFalse(LauncherSettingsStore(context).value.dock.enabled)
            assertEquals(ids,WorkspaceStore(context).dock)
            compose.onNodeWithTag("dock-preview-empty").performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("toggle:نمایش داک").performScrollTo().performClick()
            compose.onNodeWithText("دسته‌ها").performClick()
            compose.onNodeWithText("بستن").performClick()
            scenario.recreate()
            compose.waitUntil(15_000) {compose.onAllNodesWithTag("home-dock").fetchSemanticsNodes().isNotEmpty()}
            assertTrue(compose.onNodeWithTag("home-dock").fetchSemanticsNode().boundsInRoot.height>height*1.5f)
            assertEquals(34,LauncherSettingsStore(context).value.iconSize)
            screenshot("fasa-dock-settings-two-rows.png")
        } finally {
            scenario.close()
            context.getSharedPreferences("workspace",Context.MODE_PRIVATE).edit().remove("dock").commit()
        }
    }
    private fun chooseSetting(title:String,id:String) {
        compose.onNodeWithTag("choice:$title").performScrollTo().performClick()
        compose.onNodeWithTag("option:$title:$id").performScrollTo().performClick()
    }
    private fun openHomeAction(title:String) {
        compose.onNodeWithTag("home-empty").performScrollTo().performTouchInput {longClick()}
        compose.waitUntil(5000) {compose.onAllNodesWithText(title,useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText(title,useUnmergedTree=true).performScrollTo().performClick()
    }
    private fun screenshot(name:String) {
        val image=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: error("No screenshot")
        File(context.getExternalFilesDir(null),name).outputStream().use {image.compress(Bitmap.CompressFormat.PNG,100,it)}
        image.recycle()
    }
}
