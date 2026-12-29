package com.rahim.paperlauncher

import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlinx.coroutines.ensureActive
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private val Ink = androidx.compose.ui.graphics.Color(0xFF101216)
internal data class AppEntry(val label: String, val component: ComponentName, val icon: Bitmap, val installedAt:Long=0, val category:Int=-1, val originalLabel:String=label,val updatedAt:Long=0L)

class MainActivity : ComponentActivity() {
    private lateinit var updates:UpdateInstaller
    private lateinit var workspace:WorkspaceStore
    private var pendingWorkspace:org.json.JSONObject? = null
    private lateinit var settingsStore: LauncherSettingsStore
    private lateinit var wallpaperStore: WallpaperStore
    private var wallpaperBusy by mutableStateOf(false)
    private var pendingImport by mutableStateOf<LauncherSettings?>(null)
    private fun acceptWallpaper(uri:android.net.Uri?) {
        if(uri==null)return
        lifecycleScope.launch {
            wallpaperBusy=true
            try {
                wallpaperStore.importImage(uri)
                settingsStore.update(settingsStore.value.copy(useSystemWallpaper=false))
                homeSignal++
                Toast.makeText(this@MainActivity,"پس‌زمینه اعمال شد",Toast.LENGTH_SHORT).show()
            } catch(e:kotlinx.coroutines.CancellationException) {throw e}
              catch(_:Exception) {Toast.makeText(this@MainActivity,"عکس خوانده نشد؛ تصویر قبلی حفظ شد. از انتخابگر فایل‌ها یک تصویر تا ۲۰ مگابایت انتخاب کنید.",Toast.LENGTH_LONG).show()}
            finally {wallpaperBusy=false}
        }
    }
    private val wallpaperPicker=registerForActivityResult(ActivityResultContracts.OpenDocument(),::acceptWallpaper)
    private val photoPicker=registerForActivityResult(ActivityResultContracts.PickVisualMedia(),::acceptWallpaper)
    private fun chooseWallpaper() {
        try {photoPicker.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))}
        catch(_:android.content.ActivityNotFoundException) {
            try {wallpaperPicker.launch(arrayOf("image/*"))}
            catch(_:Exception) {Toast.makeText(this,"انتخابگر عکس روی دستگاه موجود نیست",Toast.LENGTH_LONG).show()}
        }
    }
    private var passwordRequest by mutableStateOf<BackupPasswordRequest?>(null)
    private var backupBusy by mutableStateOf(false)
    private var encryptedExport:ByteArray?=null
    private val exportPrivate=registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {uri ->
        val bytes=encryptedExport;encryptedExport=null
        if(uri!=null && bytes!=null)lifecycleScope.launch {
            val success=withContext(Dispatchers.IO) {runCatching {
                require(bytes.size<=PrivateBackup.MAX_BYTES)
                requireNotNull(contentResolver.openOutputStream(uri,"wt")).use {it.write(bytes)}
            }.isSuccess}
            bytes.fill(0)
            Toast.makeText(this@MainActivity,if(success)"پشتیبان رمزگذاری‌شده ذخیره شد" else "ذخیره انجام نشد",Toast.LENGTH_LONG).show()
        } else bytes?.fill(0)
    }
    private fun requestPrivateExport() {
        if(Build.VERSION.SDK_INT<26) {Toast.makeText(this,"پشتیبان رمزگذاری‌شده به Android 8 یا بالاتر نیاز دارد",Toast.LENGTH_LONG).show();return}
        val text=org.json.JSONObject(LauncherSettingsStore.encode(settingsStore.value)).put("workspace",workspace.exportJson(includeWidgets=false)).toString()
        passwordRequest=BackupPasswordRequest(text,false)
    }
    private suspend fun stageImport(text:String) {
        val result=withContext(Dispatchers.IO) {runCatching {
            require(text.toByteArray(Charsets.UTF_8).size<=LauncherBackupIo.MAX_BYTES)
            val root=org.json.JSONObject(text);require(!root.has("format"))
            val workspaceJson=root.optJSONObject("workspace")
            workspaceJson?.let {WorkspaceCodec.decode(it)}
            LauncherSettingsStore.decode(text) to workspaceJson
        }}
        result.onSuccess {pendingImport=it.first;pendingWorkspace=it.second}.onFailure {Toast.makeText(this@MainActivity,"فایل تنظیمات معتبر نیست؛ تغییری اعمال نشد",Toast.LENGTH_LONG).show()}
    }
    private fun submitBackupPassword(password:CharArray) {
        val request=passwordRequest ?: run {password.fill('\u0000');return}
        if(backupBusy) {password.fill('\u0000');return}
        backupBusy=true
        lifecycleScope.launch {
            try {
                val text=withContext(Dispatchers.IO) {
                    if(request.decrypt)PrivateBackup.decrypt(request.text,password) else PrivateBackup.encrypt(request.text,password)
                }
                passwordRequest=null
                if(request.decrypt)stageImport(text) else {
                    encryptedExport=text.toByteArray(Charsets.UTF_8);exportPrivate.launch("FasaLauncher-private-backup.json")
                }
            } catch(e:kotlinx.coroutines.CancellationException) {throw e}
            catch(_:Exception) {Toast.makeText(this@MainActivity,"رمز یا فایل معتبر نیست، یا عملیات انجام نشد؛ هیچ داده‌ای بازیابی نشد",Toast.LENGTH_LONG).show()}
            finally {password.fill('\u0000');backupBusy=false}
        }
    }
    private val exportSettings=registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {uri ->
        if(uri!=null) lifecycleScope.launch {
            val text=org.json.JSONObject(LauncherSettingsStore.encode(settingsStore.value)).put("workspace",workspace.exportJson(includeWidgets=false)).toString(2)
            val success=withContext(Dispatchers.IO) {runCatching {
                // Reject before opening a potentially existing document in truncate mode.
                require(text.toByteArray(Charsets.UTF_8).size<=LauncherBackupIo.MAX_BYTES)
                requireNotNull(contentResolver.openOutputStream(uri,"wt")).use {LauncherBackupIo.write(text,it)}
            }.isSuccess}
            Toast.makeText(this@MainActivity,if(success)"تنظیمات ذخیره شد" else "ذخیره انجام نشد",Toast.LENGTH_LONG).show()
        }
    }
    private val importSettings=registerForActivityResult(ActivityResultContracts.OpenDocument()) {uri ->
        if(uri!=null) lifecycleScope.launch {
            try {
                val text=withContext(Dispatchers.IO) {requireNotNull(contentResolver.openInputStream(uri)).use(PrivateBackup::read)}
                if(PrivateBackup.protected(text)) {
                    require(Build.VERSION.SDK_INT>=26)
                    passwordRequest=BackupPasswordRequest(text,true)
                } else stageImport(text)
            } catch(e:kotlinx.coroutines.CancellationException) {throw e}
            catch(_:Exception) {Toast.makeText(this@MainActivity,"فایل تنظیمات معتبر نیست یا بیش از حد بزرگ است",Toast.LENGTH_LONG).show()}
        }
    }
    private var iconTarget:String?=null
    private var iconBusy by mutableStateOf(false)
    private var iconRevision by mutableIntStateOf(0)
    private val iconPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()) {uri ->
        val id=iconTarget;iconTarget=null
        if(uri!=null && id!=null)lifecycleScope.launch {
            iconBusy=true
            try {
                val image=withContext(Dispatchers.IO) {LauncherIcons.importImage(this@MainActivity,uri)}
                val current=settingsStore.value
                val previous=current.icons.overrides.firstOrNull {it.component==id} ?: AppIconOverride(id)
                val next=current.icons.replacing(previous.copy(image=image))
                requireNotNull(next)
                settingsStore.update(current.copy(icons=next))
            } catch(e:kotlinx.coroutines.CancellationException) {throw e}
            catch(_:Exception) {Toast.makeText(this@MainActivity,"عکس معتبر نیست، بیش از ۲ مگابایت است یا فضای آیکون‌ها پر است",Toast.LENGTH_LONG).show()}
            finally {iconBusy=false}
        }
    }
    private fun pickIcon(id:String) {iconTarget=id;iconPicker.launch(arrayOf("image/*"))}
    override fun onSaveInstanceState(outState:Bundle) {outState.putString("icon-target",iconTarget);super.onSaveInstanceState(outState)}
    private lateinit var widgets: WidgetController
    override fun onStart() { super.onStart(); widgets.start() }
    override fun onStop() { widgets.stop(); super.onStop() }
    private var homeSignal by mutableIntStateOf(0)
    private var isDefaultHome by mutableStateOf(false)
    private val homeRoleRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshDefaultHome()
        if (!isDefaultHome) openHomeSettings()
    }

    override fun onResume() {
        super.onResume()
        refreshDefaultHome()
    }

    private fun refreshDefaultHome() {
        val resolved = packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY
        )
        isDefaultHome = resolved?.activityInfo?.packageName == packageName
    }

    private fun openHomeSettings() {
        val destinations = listOf(
            Intent(Settings.ACTION_HOME_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (destination in destinations) {
            try {
                startActivity(destination)
                Toast.makeText(this, "در بخش برنامهٔ صفحهٔ اصلی، FasaLauncher را انتخاب کنید", Toast.LENGTH_LONG).show()
                return
            } catch (_: android.content.ActivityNotFoundException) {
                // Some manufacturers omit the dedicated Home settings screen.
            } catch (_: SecurityException) {
                // Try the next supported system settings screen.
            }
        }
        Toast.makeText(this, "تنظیمات گوشی ← برنامه‌های پیش‌فرض ← برنامهٔ صفحهٔ اصلی", Toast.LENGTH_LONG).show()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        iconTarget=savedInstanceState?.getString("icon-target")
        if(!WorkspaceTransferJournal.recover(this))Toast.makeText(this,"بازیابی انتقال قبلی کامل نشد؛ پشتیبان را نگه دارید",Toast.LENGTH_LONG).show()
        updates = UpdateInstaller(this)
        workspace = WorkspaceStore(this)
        widgets = WidgetController(this)
        widgets.onAdded={workspace.moveWidget(it,workspace.page)}
        settingsStore = LauncherSettingsStore(this)
        wallpaperStore = WallpaperStore(this)
        window.statusBarColor = android.graphics.Color.rgb(32, 15, 27)
        window.navigationBarColor = android.graphics.Color.rgb(16, 13, 22)
        setContent {
            MaterialTheme(typography = settingsStore.value.typography.styles(), colorScheme = darkColorScheme(primary = accentColor(settingsStore.value.palette), background = Ink, surface = Ink)) {
                val dockWallpaper=remember {DockWallpaperFrame()}
                LaunchedEffect(wallpaperStore.revision) {dockWallpaper.original=wallpaperStore.load()}
                CompositionLocalProvider(LocalDockWallpaper provides dockWallpaper) {Launcher(homeSignal)}
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        homeSignal++
    }
    private fun chooseHome() {
        refreshDefaultHome()
        if (isDefaultHome) {
            openHomeSettings()
            return
        }
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                val roles = getSystemService(RoleManager::class.java)
                if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME) &&
                    !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
                    homeRoleRequest.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    return
                }
            } catch (_: Exception) {
                // Fall back to settings when the device does not support the role dialog.
            }
        }
        openHomeSettings()
    }
    private fun safelyStart(intent: Intent) {
        try { startActivity(intent) }
        catch (_: Exception) { Toast.makeText(this, "امکان باز کردن این برنامه نیست", Toast.LENGTH_SHORT).show() }
    }
    private suspend fun loadApps(iconPack:String,icons:IconSettings,priority:Set<String>,warm:List<AppEntry>,publish:suspend (List<AppEntry>)->Unit):List<AppEntry> {
        val pack=IconPacks.load(this,iconPack)
        val query=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val candidates=packageManager.queryIntentActivities(query,PackageManager.MATCH_ALL)
            .filter {it.activityInfo.packageName!=packageName}
            .distinctBy {ComponentName(it.activityInfo.packageName,it.activityInfo.name)}
            .sortedBy {if(ComponentName(it.activityInfo.packageName,it.activityInfo.name).flattenToString() in priority)0 else 1}
        val installed=mutableMapOf<String,android.content.pm.PackageInfo>()
        val reusable=warm.associateBy {it.component}
        val packRevision=if(iconPack.isBlank())0L else runCatching {packageManager.getPackageInfo(iconPack,0).lastUpdateTime}.getOrDefault(0L)
        val result=mutableListOf<AppEntry>()
        var published=0
        val order=compareBy<AppEntry> {it.label.lowercase(Locale.getDefault())}
        for((index,info) in candidates.withIndex()) {
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            try {
                val component=ComponentName(info.activityInfo.packageName,info.activityInfo.name)
                val pkg=installed.getOrPut(info.activityInfo.packageName) {packageManager.getPackageInfo(info.activityInfo.packageName,0)}
                val previous=reusable[component]?.takeIf {iconPack.isBlank() && it.updatedAt==pkg.lastUpdateTime}
                val bitmap=previous?.icon ?: LauncherIcons.render(component.flattenToString(),iconPack,icons,"${pkg.lastUpdateTime}:$packRevision") {
                    val drawable=pack?.icon(component) ?: info.loadIcon(packageManager)
                    Bitmap.createBitmap(120,120,Bitmap.Config.ARGB_8888).also {drawable.setBounds(0,0,120,120);drawable.draw(AndroidCanvas(it))}
                }
                val original=info.loadLabel(packageManager).toString()
                val label=icons.overrides.firstOrNull {it.component==component.flattenToString()}?.label?.takeIf {it.isNotBlank()} ?: original
                result+=AppEntry(label,component,bitmap,pkg.firstInstallTime,if(Build.VERSION.SDK_INT>=26)info.activityInfo.applicationInfo.category else -1,original,pkg.lastUpdateTime)
            } catch(cancel:kotlinx.coroutines.CancellationException) {throw cancel}
              catch(_:Exception) { /* A package can disappear while queried. */ }
            val priorityComplete=index==candidates.lastIndex || ComponentName(candidates[index+1].activityInfo.packageName,candidates[index+1].activityInfo.name).flattenToString() !in priority
            if((published==0 && result.isNotEmpty() && (priorityComplete || result.size>=16)) || result.size-published>=24) {
                publish(result.sortedWith(order));published=result.size
            }
        }
        return result.sortedWith(order)
    }
    @Composable
    private fun Launcher(signal: Int) {
        val s = settingsStore.value
        val onlineWeather=remember {WeatherController(this)}
        var weatherNow by remember {mutableLongStateOf(System.currentTimeMillis())}
        var apps by remember { mutableStateOf(AppCatalogSnapshot.peek(s.iconPack,s.icons)) }
        var refresh by remember { mutableIntStateOf(0) }
        var loadedFor by remember {mutableStateOf<Triple<String,IconSettings,Int>?>(null)}
        var query by rememberSaveable { mutableStateOf("") }
        var home by rememberSaveable { mutableStateOf(true) }
        val handoff=remember {DrawerDragController()}
        var handoffOrigin by remember {mutableStateOf(androidx.compose.ui.geometry.Offset.Zero)}
        var settings by rememberSaveable { mutableStateOf(false) }
        var manageDock by remember {mutableStateOf(false)}
        var settingsDockFolder by remember {mutableStateOf<String?>(null)}
        var editHomeSignal by remember {mutableIntStateOf(0)}
        var settingsSection by remember {mutableIntStateOf(-1)}
        var smartSearch by remember {mutableStateOf(false)}
        var searchRequest by rememberSaveable { mutableIntStateOf(0) }
        var selected by remember { mutableStateOf<AppEntry?>(null) }
        val homeHistory=remember {HomeHistory()}
        var historyRevision by remember {mutableIntStateOf(0)}
        fun editHome(edit:HomeEdit):Boolean {
            val before=DockTransferPlan(settingsStore.value,workspace.snapshot())
            val plan=HomeEdits.plan(before.settings,before.workspace,edit) ?: return false
            if(!WorkspaceTransferJournal.execute(this@MainActivity,settingsStore,workspace,plan))return false
            homeHistory.record(before,DockTransferPlan(settingsStore.value,workspace.snapshot()));historyRevision++
            return true
        }
        fun replayHome(backwards:Boolean):Boolean {
            val success=homeHistory.apply(settingsStore.value,workspace.snapshot(),backwards) {plan ->WorkspaceTransferJournal.execute(this@MainActivity,settingsStore,workspace,plan)}
            historyRevision++;return success
        }
        var homeManager by remember {mutableStateOf(false)}
        var noteEditor by rememberSaveable {mutableStateOf(false)}
        var noteId by rememberSaveable {mutableStateOf<String?>(null)}
        var customizing by rememberSaveable {mutableStateOf<String?>(null)}
        var active by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
        LaunchedEffect(active,onlineWeather.reading) {
            if(active)while(true) {weatherNow=System.currentTimeMillis();kotlinx.coroutines.delay(60_000)}
        }
        val power = remember { getSystemService(android.os.PowerManager::class.java) }
        var savingPower by remember { mutableStateOf(power.isPowerSaveMode) }
        val surfaces = remember { mutableStateMapOf<String, RainSurface>() }
        val recent = remember { getSharedPreferences("recent_launches", MODE_PRIVATE) }
        var recentRevision by remember { mutableIntStateOf(0) }
        fun haptic() { if(s.haptics) window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP) }
        fun action(name:String) {
            if(name=="none") return
            haptic()
            when(name) {
                "lock" -> LauncherSystemActions.request(this@MainActivity,true)
                "notifications" -> LauncherSystemActions.request(this@MainActivity,false)
                "apps" -> { home=false;query="" }
                "search" -> { home=false;searchRequest++ }
                "settings" -> {settingsSection=-1;settings=true}
                "dockSettings" -> {settingsSection=7;settings=true}
                "manageHome" -> {homeManager=true}
                "drawerSettings" -> {settingsSection=8;settings=true}
                "default" -> chooseHome()
                "wallpaper" -> chooseWallpaper()
            }
        }
        SideEffect {
            handoff.onEnterHome={home=true}
            handoff.canHandoff={!settingsStore.value.homeLocked}
            handoff.onRejected={Toast.makeText(this@MainActivity,if(settingsStore.value.homeLocked)"چیدمان خانه قفل است؛ برای انتقال، قفل چیدمان را باز کنید." else "خانه هنوز آماده نیست؛ آیکون را دوباره نگه دارید و جابه‌جا کنید.",Toast.LENGTH_LONG).show()}
        }
        LaunchedEffect(active,settings) {if(!active || settings)handoff.cancel()}
        DisposableEffect(handoff) {onDispose {handoff.cancel()}}
        val open:(AppEntry)->Unit = { app ->
            haptic()
            if(openApp(app)) {
                val id=app.component.flattenToString()
                val count=recent.getLong("count:$id",0L).coerceAtLeast(0)
                recent.edit().putLong(id,System.currentTimeMillis()).putLong("count:$id",if(count==Long.MAX_VALUE)count else count+1).apply()
                recentRevision++
            }
        }
        val menu:(AppEntry)->Unit = { haptic();selected=it }
        DisposableEffect(Unit) {
            val observer=LifecycleEventObserver { _,event ->
                if(event==Lifecycle.Event.ON_RESUME) {refresh++;active=true;savingPower=power.isPowerSaveMode}
                if(event==Lifecycle.Event.ON_PAUSE) active=false
            }
            val receiver=object:BroadcastReceiver() { override fun onReceive(context:Context?,intent:Intent?) {savingPower=power.isPowerSaveMode} }
            androidx.core.content.ContextCompat.registerReceiver(this@MainActivity,receiver,
                IntentFilter(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
            lifecycle.addObserver(observer)
            onDispose {lifecycle.removeObserver(observer);unregisterReceiver(receiver)}
        }
        DisposableEffect(s.useSystemWallpaper) {
            if(s.useSystemWallpaper) {
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            } else {
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.rgb(16,18,22)))
            }
            onDispose { }
        }
        SideEffect {
            val bars=androidx.core.view.WindowCompat.getInsetsController(window,window.decorView)
            if(s.showStatusBar) bars.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            else bars.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            val orientation=if(s.portrait) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if(requestedOrientation!=orientation) requestedOrientation=orientation
        }
        // Resume revalidates packages, but must not evict real rendered icons every time.
        LaunchedEffect(refresh,s.iconPack,s.icons,iconRevision) {
            val priority=(s.pinned+workspace.snapshot().dock).toSet()
            val key=Triple(s.iconPack,s.icons,iconRevision)
            val snapshot=AppCatalogSnapshot.peek(s.iconPack,s.icons)
            val warm=apps.ifEmpty {snapshot}
            val reusable=if(loadedFor==key)warm else snapshot
            loadedFor=key
            apps=warm
            apps=withContext(Dispatchers.IO) {
                loadApps(s.iconPack,s.icons,priority,reusable) {batch -> withContext(Dispatchers.Main) {
                    val loaded=batch.mapTo(mutableSetOf()) {it.component}
                    apps=(batch+warm.filter {it.component !in loaded}).sortedBy {it.label.lowercase(Locale.getDefault())}
                }}
            }
            AppCatalogSnapshot.store(s.iconPack,s.icons,apps,priority)
        }
        DisposableEffect(Unit) {
            val receiver=object:BroadcastReceiver() {override fun onReceive(context:Context?,intent:Intent?) {
                LauncherIcons.clearCache();AppCatalogSnapshot.clear();iconRevision++;refresh++
            }}
            androidx.core.content.ContextCompat.registerReceiver(this@MainActivity,receiver,IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED);addAction(Intent.ACTION_PACKAGE_REMOVED);addAction(Intent.ACTION_PACKAGE_CHANGED);addAction(Intent.ACTION_PACKAGE_REPLACED)
                addDataScheme("package")
            },androidx.core.content.ContextCompat.RECEIVER_EXPORTED)
            onDispose {unregisterReceiver(receiver)}
        }
        LaunchedEffect(signal) {handoff.cancel();settings=false;query="";home=true;selected=null;searchRequest=0;workspace.select(0)}
        BackHandler {
            when { handoff.item!=null -> {handoff.cancel();home=false}; selected!=null -> selected=null; settings -> settings=false; query.isNotEmpty() -> query=""; else -> {home=true;searchRequest=0} }
        }
        LaunchedEffect(s.pinned) {workspace.prunePinned(s.pinned)}
        val drawerUsage=remember(apps,recentRevision) {apps.associate {app ->
            val id=app.component.flattenToString()
            id to DrawerUsage(recent.getLong(id,0L),recent.getLong("count:$id",0L))
        }}
        val motion=rememberDockEnvironment()
        val policy=LauncherMotion(s.motion,s.animations,motion.motion,active,savingPower)
        CompositionLocalProvider(LocalLauncherMotion provides policy) {
        if(settings) {
            Surface(Modifier.fillMaxSize(),color=Ink) {
                SettingsScreen(s,settingsStore::update,apps.associate {it.component.flattenToString() to it.label},
                    iconPacks=remember(refresh){IconPacks.installed(this)},onClose={settings=false},onWallpaper={chooseWallpaper()},
                    onClearWallpaper={wallpaperStore.clear();settingsStore.update(settingsStore.value.copy(useSystemWallpaper=false))},onSystemWallpaper={settingsStore.update(settingsStore.value.copy(useSystemWallpaper=true));safelyStart(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER),"والپیپر سیستم"))},
                    onDefaultHome=::chooseHome,onExport={exportSettings.launch("FasaLauncher-settings.json")},
                    onInstallUpdate=updates::pick,onDownloadUpdates={safelyStart(Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/oujekhial-cyber/Bankledger/actions/workflows/build-launcher.yml")))},onPreviewRain={settings=false;home=false;query=""},
                    onImport={importSettings.launch(arrayOf("application/json","text/plain","application/octet-stream"))},onReset={onlineWeather.source(false);onlineWeather.allow(false);onlineWeather.manual(true);settingsStore.reset()},
                    initialSection=settingsSection,onManageHome={homeManager=true},onEditNote={noteId=it;noteEditor=true},onCustomizeIcon={customizing=it},onClearIconCache={LauncherIcons.clearCache();AppCatalogSnapshot.clear();iconRevision++},dockPreview={DockBar(apps,s,workspace,remember {mutableStateMapOf<String,RainSurface>()},open,menu,preview=true)},weatherSource={OnlineWeatherPanel(onlineWeather)},onPrivateExport=::requestPrivateExport,onClearUsage={recent.edit().clear().apply();recentRevision++},onManageDock={manageDock=true},wallpaperPreview={WallpaperPreview(wallpaperStore)})
                if(manageDock)SettingsTheme(s) {CompositionLocalProvider(LocalDockLanguage provides s.dock.language) {
                    DockManager(apps,s,workspace,false,{manageDock=false;settings=false;home=true;editHomeSignal++},{manageDock=false;settingsSection=7},{settingsDockFolder=it},{manageDock=false})
                }}
                settingsDockFolder?.let {folder ->SettingsTheme(s) {CompositionLocalProvider(LocalDockLanguage provides s.dock.language) {
                    DockFolderDialog(folder,apps,s,workspace,open,{id ->DockTransfers.toHome(s,workspace.snapshot(),id,workspace.page)?.let {WorkspaceTransferJournal.execute(this@MainActivity,settingsStore,workspace,it)}},{settingsDockFolder=null})
                }}}
            }
        } else {
            Box(Modifier.fillMaxSize().onGloballyPositioned {handoffOrigin=it.positionInRoot()}
                .drawerDragArea(handoff,active && !settings) {target ->
                    if(home || target.kind!=DrawerTargetKind.APP)null else apps.firstOrNull {it.component.flattenToString()==target.id}?.let {DrawerDragItem(target,it.label)}
                }) {
                WallpaperBackground(wallpaperStore,home,s)
                Column(Modifier.fillMaxSize()) {
                    if(!home) Row(Modifier.fillMaxWidth().padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically) {
                        TextButton(onClick=::chooseHome) {Text(if(isDefaultHome)"Home ✓" else "انتخاب لانچر",color=accentColor(s.palette))}
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick={home=!home;query="";searchRequest=0}) {Text(if(home)"برنامه‌ها" else "خانه",color=accentColor(s.palette))}
                        TextButton(onClick={smartSearch=true}){Text("جست‌وجوی محلی")}
                        TextButton(onClick={settings=true}) {Text("تنظیمات",color=accentColor(s.palette))}
                    }
                    LauncherScene(target=home,baseDuration=s.drawer.animationMs,modifier=Modifier.weight(1f)) { showHome ->
                        if(showHome) HomeScreen(widgets,surfaces,s,apps,workspace,settingsStore::update,open,menu,::action,
                            {plan->WorkspaceTransferJournal.execute(this@MainActivity,settingsStore,workspace,plan)},onEditNote={noteId=it;noteEditor=true},onHomeEdit=::editHome,externalDrag=handoff,editSignal=editHomeSignal,smartPanel={pageSurfaces -> SmartPanel(apps,s,drawerUsage,onlineWeather,weatherNow,open,{smartSearch=true},{settingsSection=4;settings=true},pageSurfaces)}) {home=false;searchRequest=0}
                        else AppsScreen(apps,s,surfaces,query,{query=it},searchRequest,open,menu,drawerUsage,settingsStore::update,{action("drawerSettings")},onExternalDrop={id,destination ->
                            val plan=DrawerDrops.plan(settingsStore.value,workspace.snapshot(),id,destination,workspace.page,apps.map {it.component.flattenToString()}.toSet())
                            val saved=plan!=null && WorkspaceTransferJournal.execute(this@MainActivity,settingsStore,workspace,plan)
                            if(saved) {homeHistory.clear();historyRevision++;home=true;query="";searchRequest=0}
                            saved
                        },dockCount=workspace.dock.size,externalController=handoff)
                    }
                }
                key(home) {
                    LiveWeatherLayer(surfaces,home,s.copy(weather=onlineWeather.effect(weatherNow) ?: s.weather),s.rainEnabled && active && (if(home)s.rainHome else s.rainApps) && !(s.rainPowerSaver && savingPower))
                }
                DrawerHandoffPreview(handoff,apps,s,handoffOrigin,home,surfaces)
            }
        }
        passwordRequest?.let {request -> BackupPasswordDialog(request.decrypt,backupBusy,::submitBackupPassword,{passwordRequest=null})}
        if(smartSearch)SmartSearch(apps,s,open,{settingsSection=it;settings=true},{noteId=it;noteEditor=true},{smartSearch=false})
        if(homeManager)HomeManager(s,workspace.snapshot(),apps,::editHome,{homeManager=false},
            canUndo=historyRevision>=0 && homeHistory.canUndo(s,workspace.snapshot()),canRedo=historyRevision>=0 && homeHistory.canRedo(s,workspace.snapshot()),
            onUndo={replayHome(true)},onRedo={replayHome(false)})
        if(noteEditor)NoteEditor(noteId,s,workspace.pages,workspace.page,settingsStore::update,{noteEditor=false;noteId=null})
        customizing?.let {id -> apps.firstOrNull {it.component.flattenToString()==id}?.let {app ->
            IconEditor(app,s,settingsStore::update,{pickIcon(id)},{customizing=null})
        }}
        selected?.let { app -> AppActions(app,s,workspace,settingsStore::update,{selected=null},onCustomize={customizing=app.component.flattenToString()},onTransfer={id ->
            val plan=DockTransfers.toHome(s,workspace.snapshot(),id,workspace.page)
            if(plan==null || !WorkspaceTransferJournal.execute(this@MainActivity,settingsStore,workspace,plan))
                Toast.makeText(this@MainActivity,"انتقال انجام نشد یا ذخیره کامل نیست؛ پشتیبان را نگه دارید",Toast.LENGTH_LONG).show()
        }) {
            safelyStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+app.component.packageName)))
        } }
        pendingImport?.let { candidate -> AlertDialog(onDismissRequest={pendingImport=null},title={Text("بازیابی تنظیمات؟")},
            text={Text("تنظیمات و یادداشت‌های فعلی با فایل انتخاب‌شده جایگزین می‌شوند؛ اگر فایل یادداشت نداشته باشد، یادداشت‌های فعلی پاک می‌شوند. چیدمان صفحه‌ها و پوشه‌ها در صورت وجود بازیابی می‌شود. والپیپر و اتصال ویجت‌های اندروید منتقل نمی‌شود؛ آیکون‌های اختصاصی و یادداشت‌های داخلی در فایل موجودند.")},
            confirmButton={TextButton(onClick={
                val snapshot=pendingWorkspace?.let(WorkspaceCodec::decode) ?: workspace.snapshot()
                val saved=WorkspaceTransferJournal.execute(this@MainActivity,settingsStore,workspace,DockTransferPlan(candidate,snapshot))
                if(!saved)Toast.makeText(this@MainActivity,"بازیابی کامل ذخیره نشد؛ فایل پشتیبان را نگه دارید",Toast.LENGTH_LONG).show()
                pendingImport=null;pendingWorkspace=null
            }){Text("بازیابی")}},
            dismissButton={TextButton(onClick={pendingImport=null}){Text("انصراف")}}) }
        updates.message?.let {message->AlertDialog(onDismissRequest={updates.message=null},title={Text("آپدیت لانچر")},text={Text(message)},confirmButton={TextButton(onClick={updates.message=null}){Text("بستن")}})}
        if(wallpaperBusy || updates.busy || iconBusy) androidx.compose.ui.window.Dialog(onDismissRequest={}) {
            Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(28.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    CircularProgressIndicator();Spacer(Modifier.height(16.dp));Text("در حال آماده‌سازی فایل…")
                }
            }
        }
    }
    }
    private fun openApp(app: AppEntry):Boolean = try {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
        true
    } catch(_:Exception) {
        Toast.makeText(this,"امکان باز کردن این برنامه نیست",Toast.LENGTH_SHORT).show();false
    }
}
