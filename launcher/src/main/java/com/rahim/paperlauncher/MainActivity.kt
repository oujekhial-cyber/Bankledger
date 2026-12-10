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
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Aqua, background = Ink, surface = Ink)) {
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
        var drawer by rememberSaveable { mutableStateOf(false) }
        var query by rememberSaveable { mutableStateOf("") }
        var apps by remember { mutableStateOf(emptyList<AppEntry>()) }
        var refresh by remember { mutableIntStateOf(0) }
        var now by remember { mutableStateOf(Date()) }
        var battery by remember { mutableIntStateOf(0) }
        DisposableEffect(Unit) {
            val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh++ }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }
        LaunchedEffect(refresh) { apps = withContext(Dispatchers.IO) { loadApps() } }
        DisposableEffect(Unit) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
                    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                    battery = if (scale > 0) level * 100 / scale else 0
                }
            }
            registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            onDispose { unregisterReceiver(receiver) }
        }
        LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000) } }
        LaunchedEffect(signal) { drawer = false; query = "" }
        BackHandler { drawer = false; query = "" }
        Box(Modifier.fillMaxSize().background(Ink)) {
            PaperBackground()
            Column(Modifier.fillMaxSize().padding(horizontal = 28.dp)) {
                Spacer(Modifier.height(46.dp))
                Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(now), color = Color.White.copy(alpha = .75f), fontSize = 13.sp)
                Text("Today's —", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(3.dp).height(34.dp).background(Aqua))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(SimpleDateFormat("EEEE", Locale.ENGLISH).format(now).uppercase(), color = Color.White.copy(alpha = .7f), fontSize = 10.sp, letterSpacing = 2.sp)
                        Text(SimpleDateFormat("MMM dd", Locale.ENGLISH).format(now).uppercase(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("PAPER / 01", color = Ink, fontSize = 11.sp, letterSpacing = 2.sp,
                    modifier = Modifier.background(Aqua, RoundedCornerShape(6.dp)).padding(horizontal = 17.dp, vertical = 10.dp))
                Spacer(Modifier.weight(1f))
                Text("LESS NOISE.\nMORE YOU.", color = Color.White.copy(alpha = .8f), fontSize = 13.sp, letterSpacing = 3.sp, lineHeight = 23.sp)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Battery $battery%", color = Color.White.copy(alpha = .55f), fontSize = 12.sp)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(7.dp).background(Aqua, CircleShape))
                }
                Spacer(Modifier.height(18.dp))
                TextButton(onClick = ::chooseHome, contentPadding = PaddingValues(0.dp)) { Text(if (isDefaultHome) "لانچر پیش‌فرض فعال است ✓" else "انتخاب به‌عنوان صفحهٔ اصلی", color = Aqua, fontSize = 12.sp) }
                if (!isDefaultHome) {
                    TextButton(onClick = ::openHomeSettings, contentPadding = PaddingValues(0.dp)) {
                        Text("اگر پنجره باز نشد: تنظیمات برنامهٔ صفحهٔ اصلی", color = Color.White, fontSize = 11.sp)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    apps.take(4).forEach { app ->
                        Image(app.icon.asImageBitmap(), app.label, Modifier.size(44.dp).clickable { openApp(app) })
                    }
                    Box(Modifier.size(44.dp).background(Aqua, CircleShape).clickable { drawer = true }, contentAlignment = Alignment.Center) {
                        Text("⠿", color = Ink, fontSize = 28.sp)
                    }
                }
                Spacer(Modifier.height(22.dp))
                OutlinedButton(onClick = { drawer = true }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(30.dp)) {
                    Text("⌕    جستجوی برنامه‌ها", color = Color.White)
                }
                Spacer(Modifier.height(24.dp))
            }
            if (drawer) {
                Column(Modifier.fillMaxSize().background(Ink).padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("برنامه‌ها", color = Color.White, fontSize = 25.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = { drawer = false; query = "" }) { Text("بستن", color = Aqua) }
                    }
                    OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true,
                        placeholder = { Text("جستجوی برنامه…") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp))
                    Spacer(Modifier.height(18.dp))
                    val filtered = apps.filter { it.label.contains(query, ignoreCase = true) }
                    if (filtered.isEmpty()) Text("برنامه‌ای پیدا نشد", color = Color.Gray)
                    LazyVerticalGrid(columns = GridCells.Adaptive(76.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        items(filtered, key = { it.component.flattenToString() }) { app ->
                            Column(Modifier.clickable { openApp(app) }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(app.icon.asImageBitmap(), app.label, Modifier.size(48.dp))
                                Spacer(Modifier.height(8.dp))
                                Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
    private fun openApp(app: AppEntry) {
        safelyStart(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
    }
}

@Composable
private fun PaperBackground() {
    Canvas(Modifier.fillMaxSize()) {
        val edge = size.height * .47f
        val points = listOf(0f to .98f, .06f to 1.01f, .12f to .97f, .18f to .99f, .24f to .94f, .30f to .96f, .36f to .91f, .41f to .94f, .47f to .88f, .53f to .90f, .59f to .85f, .64f to .88f, .70f to .81f, .76f to .83f, .82f to .78f, .88f to .80f, .94f to .74f, 1f to .76f)
        fun paper(offset: Float): Path = Path().apply {
            moveTo(0f, 0f); lineTo(size.width, 0f)
            points.reversed().forEach { (x, y) -> lineTo(x * size.width, edge * y + offset) }
            close()
        }
        drawPath(paper(15f), Color.Black.copy(alpha = .5f))
        drawPath(paper(7f), Color(0xFF06565D))
        drawPath(paper(0f), Brush.linearGradient(listOf(Color(0xFF139B9B), Color(0xFF00636D))))
    }
}
