package com.rahim.paperlauncher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

internal val weatherModes = listOf("rain","snow","sunny","lightning","storm","fog")
internal val gestureActions = listOf("none", "apps", "search", "settings", "wallpaper", "notifications", "lock")
internal data class LauncherSettings(
    val smartPanel:Boolean=false,
    val clock:ClockSettings=ClockSettings(),
    val typography:LauncherTypography=LauncherTypography(),
    val homeGrid:HomeGridSettings=HomeGridSettings(),
    val homeLocked:Boolean=false,
    val notes:HomeNotes=HomeNotes(),
    val icons:IconSettings = IconSettings(),
    val motion:MotionSettings = MotionSettings(),
    val drawer:DrawerSettings = DrawerSettings(),
    val dock:DockSettings = DockSettings(),
    val visualStyle: String = "reference",
    val iconGlass:Float=.25f,val alphabetRail:Boolean=true,val homeTouchMenu:Boolean=true,
    val columns: Int = 3, val cardHeight: Int = 60, val iconSize: Int = 34,
    val labelSize: Int = 10, val corner: Int = 14, val gap: Int = 8,
    val showLabels: Boolean = true, val alphabet: Boolean = true, val searchBar: Boolean = true,
    val iconPack: String = "", val sort: String = "name", val cardOpacity: Float = 1f, val palette: String = "rose",
    val drawerBlur: Int = 12, val drawerDim: Float = .4f, val homeDim: Float = .15f,
    val showClock: Boolean = true, val clockSize: Int = 68, val clock24: Boolean = true,
    val stackedClock: Boolean = true, val showDate: Boolean = true, val clockSeconds: Boolean = false,
    val showStatusBar: Boolean = true, val animations: Boolean = true, val haptics: Boolean = true,
    val portrait: Boolean = false, val rainEnabled: Boolean = true, val rainHome: Boolean = true,
    val useSystemWallpaper:Boolean=false,val settingsTheme:String="system",val tiltRunoff:Boolean=false,val weatherFps:Int=60, val weather:String="rain",val weatherAmount:Float=.6f,val gentleLightning:Boolean=true,
    val rainApps: Boolean = true, val rainPowerSaver: Boolean = true,
    val dropScale:Float=1.15f, val splashStrength:Float=1.25f, val rainContrast: Float = 1.25f, val intensity: Float = .6f, val speed: Float = 1f, val slant: Float = 0f,
    val swipeUp: String = "apps", val swipeDown: String = "notifications",
    val doubleTap: String = "lock", val longPress: String = "settings",
    val hidden: Set<String> = emptySet(), val pinned: List<String> = emptyList()
) {
    val reference: Boolean get() = visualStyle == "reference"
    fun cardPresentation() = this
    fun validated() = copy(typography=typography.validated(),homeGrid=homeGrid.validated(),clock=clock.validated(),notes=notes.validated(),icons=icons.validated(),motion=motion.validated(),drawer=drawer.validated(),dock=dock.validated(),visualStyle=visualStyle.takeIf {it in listOf("reference","classic")} ?: "reference",
        settingsTheme=settingsTheme.takeIf {it in listOf("system","light","dark")} ?: "system",weatherFps=if(weatherFps<=30)30 else 60,iconGlass=iconGlass.finite(.25f,0f,1f),weather=weather.takeIf {it in weatherModes} ?: "rain",weatherAmount=weatherAmount.finite(.6f,0f,1f),
        columns=columns.coerceIn(2,5), cardHeight=cardHeight.coerceIn(52,110),
        iconSize=iconSize.coerceIn(24,56), labelSize=labelSize.coerceIn(9,18), corner=corner.coerceIn(0,28),
        gap=gap.coerceIn(4,20), cardOpacity=cardOpacity.finite(1f,.15f,1f),
        drawerBlur=drawerBlur.coerceIn(0,25), drawerDim=drawerDim.finite(.4f,0f,.9f), homeDim=homeDim.finite(.15f,0f,.9f),
        iconPack=iconPack.takeIf {it.length<=200 && it.matches(Regex("[a-zA-Z0-9_.]*"))} ?: "", clockSize=clockSize.coerceIn(32,110), sort=sort.takeIf { it in listOf("name","recent") } ?: "name",
        palette=palette.takeIf { it in listOf("rose","ocean","forest") } ?: "rose",
        dropScale=dropScale.finite(1.15f,.7f,1.8f), splashStrength=splashStrength.finite(1.25f,0f,2f), rainContrast=rainContrast.finite(1.25f,.6f,1.8f), intensity=intensity.finite(.6f,0f,1f), speed=speed.finite(1f,.3f,2f), slant=slant.finite(0f,-.35f,.35f),
        swipeUp=swipeUp.takeIf { it in gestureActions } ?: "apps", swipeDown=swipeDown.takeIf { it in gestureActions } ?: "notifications",
        doubleTap=doubleTap.takeIf { it in gestureActions } ?: "lock", longPress=longPress.takeIf { it in gestureActions } ?: "settings",
        hidden=hidden.take(1000).toSet(), pinned=pinned.distinct().filterNot { it in hidden }.take(64))
}
private fun Float.finite(default: Float, min: Float, max: Float) = if (isFinite()) coerceIn(min,max) else default

/** Local-only settings, versioned JSON; reset never deletes hosted widget IDs or app data. */
internal class LauncherSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("launcher_settings",Context.MODE_PRIVATE)
    var value by mutableStateOf(runCatching { decode(prefs.getString("json",null) ?: "{}") }.getOrDefault(LauncherSettings()))
        private set
    init {
        if (!prefs.contains("json")) {
            val old=context.getSharedPreferences("rain",Context.MODE_PRIVATE)
            update(value.copy(rainEnabled=old.getBoolean("enabled",true), intensity=old.getFloat("intensity",.6f),
                speed=old.getFloat("speed",1f),slant=old.getFloat("slant",0f)))
        }
    }
    fun update(next: LauncherSettings) { value=next.validated(); prefs.edit().putString("json",encode(value)).apply() }
    fun flush():Boolean = prefs.edit().putString("json",encode(value)).commit()
    fun reset() = update(LauncherSettings(notes=value.notes))
    companion object {
        fun encode(s: LauncherSettings): String {
            val j=JSONObject().put("version",1).put("smartPanel",s.smartPanel).put("typography",s.typography.encode()).put("weatherFps",s.weatherFps).put("homeGrid",s.homeGrid.encode()).put("dockSettings",s.dock.encode()).put("drawerSettings",s.drawer.encode()).put("icons",s.icons.encode()).put("motion",s.motion.encode()).put("homeLocked",s.homeLocked).put("notes",s.notes.encode()).put("clock",s.clock.encode())
            // Explicit public schema. No reflection and no permissions, widget tokens or filesystem paths.
            j.put("iconGlass",s.iconGlass).put("alphabetRail",s.alphabetRail).put("homeTouchMenu",s.homeTouchMenu).put("visualStyle",s.visualStyle).put("columns",s.columns).put("cardHeight",s.cardHeight).put("iconSize",s.iconSize).put("labelSize",s.labelSize)
                .put("corner",s.corner).put("gap",s.gap).put("showLabels",s.showLabels).put("alphabet",s.alphabet)
                .put("iconPack",s.iconPack).put("searchBar",s.searchBar).put("sort",s.sort).put("cardOpacity",s.cardOpacity).put("palette",s.palette)
                .put("drawerBlur",s.drawerBlur).put("drawerDim",s.drawerDim).put("homeDim",s.homeDim)
                .put("showClock",s.showClock).put("clockSize",s.clockSize).put("clock24",s.clock24).put("stackedClock",s.stackedClock)
                .put("showDate",s.showDate).put("clockSeconds",s.clockSeconds).put("showStatusBar",s.showStatusBar)
                .put("animations",s.animations).put("haptics",s.haptics).put("portrait",s.portrait)
                .put("useSystemWallpaper",s.useSystemWallpaper).put("settingsTheme",s.settingsTheme).put("tiltRunoff",s.tiltRunoff).put("weather",s.weather).put("weatherAmount",s.weatherAmount).put("gentleLightning",s.gentleLightning)
                .put("rainEnabled",s.rainEnabled).put("rainHome",s.rainHome).put("rainApps",s.rainApps)
                .put("dropScale",s.dropScale).put("splashStrength",s.splashStrength).put("rainContrast",s.rainContrast).put("rainPowerSaver",s.rainPowerSaver).put("intensity",s.intensity).put("speed",s.speed).put("slant",s.slant)
                .put("homeGestureVersion",1).put("swipeUp",s.swipeUp).put("swipeDown",s.swipeDown).put("doubleTap",s.doubleTap).put("longPress",s.longPress)
                .put("hidden",JSONArray(s.hidden.toList())).put("pinned",JSONArray(s.pinned))
            return j.toString(2)
        }
        fun decode(text: String): LauncherSettings {
            val j=JSONObject(text)
            require(j.optInt("version",1)==1) { "Unsupported settings version" }
            fun list(key:String):List<String> = j.optJSONArray(key)?.let { a ->
                (0 until a.length().coerceAtMost(1000)).mapNotNull { a.opt(it) as? String }.filter { it.length in 1..300 }
            } ?: emptyList()
            val d=LauncherSettings()
            return d.copy(smartPanel=j.optBoolean("smartPanel",false),typography=LauncherTypography.decode(j.optJSONObject("typography")),weatherFps=j.optInt("weatherFps",60),homeGrid=HomeGridSettings.decode(j.optJSONObject("homeGrid")),clock=ClockSettings.decode(j.optJSONObject("clock")),homeLocked=j.optBoolean("homeLocked",false),notes=HomeNotes.decode(j.optJSONArray("notes")),icons=IconSettings.decode(j.optJSONObject("icons")),motion=MotionSettings.decode(j.optJSONObject("motion")),drawer=j.optJSONObject("drawerSettings")?.let(DrawerSettings::decode) ?: DrawerSettings.fromLegacy(j),dock=DockSettings.decode(j.optJSONObject("dockSettings")),iconGlass=j.optDouble("iconGlass",.25).toFloat(),alphabetRail=j.optBoolean("alphabetRail",true),homeTouchMenu=j.optBoolean("homeTouchMenu",true),visualStyle=j.optString("visualStyle",d.visualStyle),columns=j.optInt("columns",d.columns),cardHeight=j.optInt("cardHeight",d.cardHeight),
                iconSize=j.optInt("iconSize",d.iconSize),labelSize=j.optInt("labelSize",d.labelSize),corner=j.optInt("corner",d.corner),gap=j.optInt("gap",d.gap),
                showLabels=j.optBoolean("showLabels",d.showLabels),alphabet=j.optBoolean("alphabet",d.alphabet),searchBar=j.optBoolean("searchBar",d.searchBar),
                iconPack=j.optString("iconPack",""),sort=j.optString("sort",d.sort),palette=j.optString("palette",d.palette),cardOpacity=j.optDouble("cardOpacity",1.0).toFloat(),
                drawerBlur=j.optInt("drawerBlur",d.drawerBlur),drawerDim=j.optDouble("drawerDim",.4).toFloat(),homeDim=j.optDouble("homeDim",.15).toFloat(),
                showClock=j.optBoolean("showClock",d.showClock),clockSize=j.optInt("clockSize",d.clockSize),clock24=j.optBoolean("clock24",d.clock24),
                stackedClock=j.optBoolean("stackedClock",d.stackedClock),showDate=j.optBoolean("showDate",d.showDate),clockSeconds=j.optBoolean("clockSeconds",d.clockSeconds),
                showStatusBar=j.optBoolean("showStatusBar",d.showStatusBar),animations=j.optBoolean("animations",d.animations),haptics=j.optBoolean("haptics",d.haptics),portrait=j.optBoolean("portrait",d.portrait),
                useSystemWallpaper=j.optBoolean("useSystemWallpaper",false),settingsTheme=j.optString("settingsTheme","system"),tiltRunoff=j.optBoolean("tiltRunoff",false),weather=j.optString("weather",d.weather),weatherAmount=j.optDouble("weatherAmount",.6).toFloat(),gentleLightning=j.optBoolean("gentleLightning",true),
                rainEnabled=j.optBoolean("rainEnabled",d.rainEnabled),rainHome=j.optBoolean("rainHome",d.rainHome),rainApps=j.optBoolean("rainApps",d.rainApps),rainPowerSaver=j.optBoolean("rainPowerSaver",d.rainPowerSaver),
                dropScale=j.optDouble("dropScale",1.15).toFloat(),splashStrength=j.optDouble("splashStrength",1.25).toFloat(),rainContrast=j.optDouble("rainContrast",1.25).toFloat(),intensity=j.optDouble("intensity",.6).toFloat(),speed=j.optDouble("speed",1.0).toFloat(),slant=j.optDouble("slant",0.0).toFloat(),
                swipeUp=j.optString("swipeUp",d.swipeUp),swipeDown=if(j.optInt("homeGestureVersion",0)==0 && j.optString("swipeDown","search")=="search" && j.optString("doubleTap","none")=="none")"notifications" else j.optString("swipeDown",d.swipeDown),doubleTap=if(j.optInt("homeGestureVersion",0)==0 && j.optString("swipeDown","search")=="search" && j.optString("doubleTap","none")=="none")"lock" else j.optString("doubleTap",d.doubleTap),longPress=j.optString("longPress",d.longPress),
                hidden=list("hidden").toSet(),pinned=list("pinned")).validated()
        }
    }
}
