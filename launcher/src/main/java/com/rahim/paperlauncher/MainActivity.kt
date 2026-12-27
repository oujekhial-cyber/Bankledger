package com.rahim.paperlauncher

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Aqua = Color(0xFF30DDD0)
private val Ink = Color(0xFF101216)
private data class AppEntry(val label: String, val component: ComponentName, val icon: Bitmap)

class MainActivity : ComponentActivity() {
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
                Toast.makeText(this, "در بخش برنامهٔ صفحهٔ اصلی، Paper Launcher را انتخاب کنید", Toast.LENGTH_LONG).show()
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
        widgets = WidgetController(this)
        window.statusBarColor = android.graphics.Color.rgb(32, 15, 27)
        window.navigationBarColor = android.graphics.Color.rgb(16, 13, 22)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFE6BCC8), background = Ink, surface = Ink)) {
                Launcher(homeSignal)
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
    private fun loadApps(): List<AppEntry> {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(query, PackageManager.MATCH_ALL)
            .filter { it.activityInfo.packageName != packageName }
            .mapNotNull { info ->
                try {
                    val drawable = info.loadIcon(packageManager)
                    val bitmap = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
                    drawable.setBounds(0, 0, 120, 120)
                    drawable.draw(AndroidCanvas(bitmap))
                    AppEntry(info.loadLabel(packageManager).toString(), ComponentName(info.activityInfo.packageName, info.activityInfo.name), bitmap)
                } catch (_: Exception) { null }
            }.distinctBy { it.component }.sortedBy { it.label.lowercase(Locale.getDefault()) }
    }
    @Composable
    private fun Launcher(signal: Int) {
        var apps by remember { mutableStateOf(emptyList<AppEntry>()) }
        var refresh by remember { mutableIntStateOf(0) }
        var query by rememberSaveable { mutableStateOf("") }
        var home by rememberSaveable { mutableStateOf(true) }
        var settings by rememberSaveable { mutableStateOf(false) }
        val prefs = remember { getSharedPreferences("rain", MODE_PRIVATE) }
        var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", true)) }
        var intensity by remember { mutableFloatStateOf(prefs.getFloat("intensity", .6f)) }
        var slant by remember { mutableFloatStateOf(prefs.getFloat("slant", 0f)) }
        var speed by remember { mutableFloatStateOf(prefs.getFloat("speed", 1f)) }
        var active by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
        val surfaces = remember { mutableStateMapOf<String, RainSurface>() }
        val density = androidx.compose.ui.platform.LocalDensity.current.density
        DisposableEffect(Unit) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) { refresh++; active = true }
                if (event == Lifecycle.Event.ON_PAUSE) active = false
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }
        LaunchedEffect(refresh) { apps = withContext(Dispatchers.IO) { loadApps() } }
        LaunchedEffect(signal) { settings = false; query = ""; home = true }
        BackHandler { if (settings) settings = false else { query = ""; home = true } }
        LaunchedEffect(enabled, intensity, speed, slant) {
            prefs.edit().putBoolean("enabled", enabled).putFloat("intensity", intensity).putFloat("speed", speed).putFloat("slant", slant).apply()
        }
        val groups = remember(apps, query) {
            apps.filter { it.label.contains(query, true) }.groupBy { it.label.firstOrNull()?.uppercaseChar()?.toString() ?: "#" }
        }
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF301323), Color(0xFF100D16), Color(0xFF230F1A))))) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = ::chooseHome) { Text(if (isDefaultHome) "Home ✓" else "انتخاب لانچر", color = Color(0xFFF2B4C4)) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { home = !home; query = "" }) { Text(if (home) "برنامه‌ها" else "خانه", color = Color(0xFFF2B4C4)) }
                    TextButton(onClick = { settings = true }) { Text("تنظیمات باران", color = Color(0xFFF2B4C4)) }
                }
                if (home) {
                    Box(Modifier.weight(1f)) { HomeScreen(widgets,surfaces) { home = false } }
                } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    groups.forEach { (letter, entries) ->
                        item(key = "heading:$letter") {
                            Text(letter, color = Color(0xFFF1ACBE), fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                        entries.chunked(3).forEach { row ->
                            item(key = "row:" + row.first().component.flattenToString()) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { app ->
                                        val id = app.component.flattenToString()
                                        DisposableEffect(id) { onDispose { surfaces.remove(id) } }
                                        val palette = listOf(Color(0xFFB85068), Color(0xFFAC7C92), Color(0xFFD75B76))
                                        val tint = palette[(id.hashCode() and Int.MAX_VALUE) % palette.size]
                                        Row(
                                            Modifier.weight(1f).height(60.dp)
                                                .onGloballyPositioned { coordinates ->
                                                    val pos = coordinates.positionInRoot()
                                                    surfaces[id] = RainSurface(id, pos.x/density, pos.y/density,
                                                        (pos.x+coordinates.size.width)/density, (pos.y+coordinates.size.height)/density, 14f)
                                                }
                                                .background(Brush.linearGradient(listOf(tint.copy(alpha=.7f), tint)), RoundedCornerShape(14.dp))
                                                .clickable { openApp(app) }.padding(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Image(app.icon.asImageBitmap(), app.label, Modifier.size(34.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(app.label, color = Color(0xFF281621), fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    repeat(3-row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    if (groups.isEmpty()) item { Text("برنامه‌ای پیدا نشد", color = Color.White) }
                }
                OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true,
                    placeholder = { Text("جستجوی برنامه‌ها") }, modifier = Modifier.fillMaxWidth().padding(12.dp), shape = RoundedCornerShape(24.dp))
                }
            }
            key(home) {
                val visibleSurfaces = surfaces.values.filter { it.id.startsWith("widget:") == home }
                RainLayer(visibleSurfaces, enabled && active && !settings, intensity, speed, slant)
            }
            if (settings) AlertDialog(onDismissRequest = { settings = false },
                title = { Text("باران تعاملی — نسخهٔ آزمایشی") },
                text = {
                    Column(Modifier.heightIn(max=440.dp).verticalScroll(rememberScrollState())) {
                        Text("باران، پاشش و رطوبت کارت‌ها")
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                        Text("شدت بارش")
                        Slider(value = intensity, onValueChange = { intensity = it }, valueRange = 0f..1f)
                        Text("سرعت بارش")
                        Slider(value = speed, onValueChange = { speed = it }, valueRange = .3f..2f)
                        Text("جهت بارش")
                        Row {
                            TextButton(onClick = { slant = 0f }) { Text(if (slant == 0f) "عمودی ✓" else "عمودی") }
                            TextButton(onClick = { slant = .18f }) { Text(if (slant > 0f) "مورب راست ✓" else "مورب راست") }
                            TextButton(onClick = { slant = -.18f }) { Text(if (slant < 0f) "مورب چپ ✓" else "مورب چپ") }
                        }
                        Text("قطرات ریز روی سطح ثابت می‌مانند؛ قطرات بزرگ‌تر ادغام شده و چکه می‌کنند.",fontSize=12.sp)
                        TextButton(onClick = ::openHomeSettings) { Text("تنظیمات لانچر پیش‌فرض") }
                    }
                }, confirmButton = { TextButton(onClick = { settings = false }) { Text("بستن") } })
        }
    }
    private fun openApp(app: AppEntry) {
        safelyStart(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
    }
}
