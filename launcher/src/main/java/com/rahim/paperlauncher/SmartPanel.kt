package com.rahim.paperlauncher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.unit.dp

@Composable
internal fun SmartPanel(apps:List<AppEntry>,s:LauncherSettings,usage:Map<String,DrawerUsage>,weather:WeatherController,now:Long,
    onOpen:(AppEntry)->Unit,onSearch:()->Unit,onWeather:()->Unit,surfaces:MutableMap<String,RainSurface>?=null) {
    val density=LocalDensity.current.density
    DisposableEffect(surfaces) {onDispose {surfaces?.remove("home:smart-panel")}}
    val byId=apps.associateBy {it.component.flattenToString()}
    val suggestions=SmartCatalog.suggestions(byId.keys.toList(),s.hidden,usage,now)
    Surface(tonalElevation=2.dp,modifier=Modifier.fillMaxWidth().testTag("smart-panel").onGloballyPositioned {c ->
        val b=c.boundsInRoot();surfaces?.set("home:smart-panel",RainSurface("home:smart-panel",b.left/density,b.top/density,b.right/density,b.bottom/density,0f))
    }) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text("پنل محلی",style=MaterialTheme.typography.titleMedium)
            TextButton(onClick=onSearch,modifier=Modifier.testTag("smart-search-open")){Text("جست‌وجوی برنامه، تنظیمات و یادداشت")}
            Text("پیشنهادها فقط بر اساس آخرین اجرا از همین لانچر هستند؛ پیش‌بینی رفتار یا پایش سایر برنامه‌ها نیست.",style=MaterialTheme.typography.bodySmall)
            if(suggestions.isEmpty())Text("پس از اجرای برنامه‌ها، پیشنهادهای محلی اینجا نمایش داده می‌شوند.",style=MaterialTheme.typography.bodySmall)
            suggestions.forEach {id ->TextButton(onClick={byId[id]?.let(onOpen)}) {Text(byId.getValue(id).label)}}
            if(weather.online && weather.consent) {
                val r=weather.reading
                if(r!=null) {
                    Text("${weather.city?.name.orEmpty()} · ${r.temperature} °C · ${r.description()}")
                    if(!r.fresh(now))Text("دادهٔ کش‌شده قدیمی است؛ برای تازه‌سازی تنظیمات هوا را باز کنید.")
                    r.forecast.forEach {d ->Text("${d.date} · ${d.description()} · ${d.minimum} تا ${d.maximum} °C",style=MaterialTheme.typography.bodySmall)}
                }
            }
            TextButton(onClick=onWeather){Text("تنظیمات و دریافت آب‌وهوا")}
        }
    }
}

@Composable
internal fun SmartSearch(apps:List<AppEntry>,s:LauncherSettings,onOpen:(AppEntry)->Unit,onSettings:(Int)->Unit,onNote:(String)->Unit,onClose:()->Unit) {
    var query by remember {mutableStateOf("")}
    var includeNotes by remember {mutableStateOf(false)}
    val results=if(DrawerCatalog.normalize(query).length>=2)apps.filter {it.component.flattenToString() !in s.hidden && DrawerCatalog.matches(DrawerItem(it.component.flattenToString(),it.label,alias=it.originalLabel),query)}.take(12) else emptyList()
    AlertDialog(onDismissRequest=onClose,title={Text("جست‌وجوی محلی")},text={
        Column {
            OutlinedTextField(query,{query=it.take(100)},singleLine=true,label={Text("حداقل دو نویسه؛ فارسی یا English")},modifier=Modifier.testTag("smart-search-query"))
            Row {Checkbox(includeNotes,{includeNotes=it},modifier=Modifier.testTag("smart-search-notes"));Text("جست‌وجوی متن یادداشت‌های شخصی")}
            LazyColumn(Modifier.heightIn(max=340.dp)) {
                results.forEach {app ->item("app:"+app.component.flattenToString()) {TextButton(onClick={onClose();onOpen(app)}){Text("برنامه · ${app.label}")}}}
                SmartCatalog.settings(query).forEach {dest ->item("settings:${dest.section}") {TextButton(onClick={onClose();onSettings(dest.section)},modifier=Modifier.testTag("smart-settings-${dest.section}")){Text("تنظیمات · ${dest.title}")}}}
                if(includeNotes)SmartCatalog.notes(s.notes,query).forEach {note ->item("note:${note.id}") {TextButton(onClick={onClose();onNote(note.id)},modifier=Modifier.testTag("smart-note-${note.id}")){Text("یادداشت · ${note.title.ifBlank {"بدون عنوان"}}")}}}
            }
            Text("هیچ عبارت جست‌وجویی به اینترنت ارسال یا ذخیره نمی‌شود. مخاطبین، وب و صدا در این جست‌وجو نیستند.",style=MaterialTheme.typography.bodySmall)
        }
    },confirmButton={TextButton(onClick=onClose){Text("بستن")}})
}
