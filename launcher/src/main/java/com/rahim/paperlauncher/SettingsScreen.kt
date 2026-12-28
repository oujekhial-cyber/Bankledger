package com.rahim.paperlauncher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal val actionLabels = mapOf("none" to "بدون عملکرد", "apps" to "برنامه‌ها", "search" to "جستجو", "settings" to "تنظیمات", "wallpaper" to "والپیپر")

@Composable
internal fun SettingsScreen(s: LauncherSettings, onChange: (LauncherSettings)->Unit, appNames: Map<String,String>, iconPacks:Map<String,String>,
    onClose: ()->Unit, onWallpaper: ()->Unit, onClearWallpaper: ()->Unit, onSystemWallpaper: ()->Unit,
    onDefaultHome: ()->Unit, onInstallUpdate:()->Unit, onDownloadUpdates:()->Unit, onPreviewRain:()->Unit, onExport: ()->Unit, onImport: ()->Unit, onReset: ()->Unit) {
    var section by rememberSaveable { mutableIntStateOf(-1) }
    var reset by remember { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    BackHandler(enabled=section>=0) {section=-1}
    val sections=listOf("ظاهر برنامه‌ها","پس‌زمینه","خانه و ساعت","حرکات لمسی","باران و سازگاری","برنامه‌های من","سیستم و پشتیبان")
    val descriptions=listOf("ستون‌ها، آیکون، کارت، رنگ و مرتب‌سازی","والپیپر، تاری و نور پس‌زمینه","ساعت، میان‌برها و صفحه‌های خانه","کشیدن، دو ضربه و نگه‌داشتن","قطرات، وضوح، شدت و باتری","نمایش دوبارهٔ برنامه‌های مخفی","نمایشگر، فایل پشتیبان و بازنشانی")
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if(section<0) "تنظیمات لانچر" else sections[section],style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                Text("PAPER / PERSONAL SPACE",style=MaterialTheme.typography.labelSmall,color=accentColor(s.palette))
            }
            TextButton(onClick={if(section>=0)section=-1 else onClose()}) {Text(if(section>=0)"دسته‌ها" else "بستن")}
        }
        if(section<0) {
            LazyColumn(Modifier.testTag("settings-categories").weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=24.dp)) {
                item("overview") {
                    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(accentColor(s.palette).copy(alpha=.22f),Color(0xFF202333))),RoundedCornerShape(26.dp)).padding(22.dp)) {
                        Text("خانه، به سبک شما",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("${s.columns} ستون · ${s.pinned.size} میان‌بر · Android ${android.os.Build.VERSION.RELEASE}")
                        Text("رندر آب مشترک و سازگار با اندروید ۱۲",color=accentColor(s.palette),style=MaterialTheme.typography.bodySmall)
                    }
                }
                item("search") {OutlinedTextField(value=search,onValueChange={search=it},singleLine=true,label={Text("پیداکردن دستهٔ تنظیمات")},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp))}
                val matches=sections.indices.filter {sections[it].contains(search,true) || descriptions[it].contains(search,true)}
                if(matches.isEmpty()) item("empty") {Text("دسته‌ای پیدا نشد")}
                itemsIndexed(matches,key={_,index->index}) {_,index->
                    Card(onClick={section=index},shape=RoundedCornerShape(22.dp),modifier=Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(18.dp),verticalAlignment=Alignment.CenterVertically) {
                            Surface(color=accentColor(s.palette).copy(alpha=.12f),shape=RoundedCornerShape(14.dp)) {
                                Text("0${index+1}",modifier=Modifier.padding(14.dp),color=accentColor(s.palette))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {Text(sections[index],fontWeight=FontWeight.Bold);Text(descriptions[index],style=MaterialTheme.typography.bodySmall)}
                            Text("‹",style=MaterialTheme.typography.headlineSmall)
                        }
                    }
                }
            }
        } else {
        key(section) {
            Column(Modifier.weight(1f).background(MaterialTheme.colorScheme.surfaceContainer,RoundedCornerShape(24.dp)).padding(16.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Spacer(Modifier.height(6.dp))
                when(section) {
                    0 -> {
                        SettingTitle("چیدمان و کارت‌ها")
                        SettingChoices("سبک نمایش",s.visualStyle,listOf("reference" to "کارت‌های مرجع فیلم (پیش‌فرض)","classic" to "کارت‌های قبلی")) {onChange(s.copy(visualStyle=it))}
                        Text("کارت‌های رنگی، آیکون اصلی و وسط‌چین‌بودن ردیف‌های ناقص؛ سبک کپسولی جایگزین شده است.",style=MaterialTheme.typography.bodySmall)
                        SettingChoices("بستهٔ آیکون",s.iconPack,listOf("" to "آیکون اصلی برنامه")+iconPacks.map {it.key to it.value}) {onChange(s.copy(iconPack=it))}
                        Text("بسته‌های نصب‌شدهٔ دارای appfilter پشتیبانی می‌شوند. آیکون‌های بدون نگاشت از خود برنامه گرفته می‌شوند.",style=MaterialTheme.typography.bodySmall)
                        SettingSlider("تعداد ستون‌ها",s.columns.toFloat(),2f..5f) { onChange(s.copy(columns=it.roundToInt())) }
                        SettingSlider("ارتفاع کارت (dp)",s.cardHeight.toFloat(),52f..110f) { onChange(s.copy(cardHeight=it.roundToInt())) }
                        SettingSlider("اندازهٔ آیکون (dp)",s.iconSize.toFloat(),24f..56f) { onChange(s.copy(iconSize=it.roundToInt())) }
                        SettingSlider("اندازهٔ نوشته (sp)",s.labelSize.toFloat(),9f..18f) { onChange(s.copy(labelSize=it.roundToInt())) }
                        SettingSlider("گردی گوشه‌ها (dp)",s.corner.toFloat(),0f..28f) { onChange(s.copy(corner=it.roundToInt())) }
                        SettingSlider("فاصلهٔ کارت‌ها (dp)",s.gap.toFloat(),4f..20f) { onChange(s.copy(gap=it.roundToInt())) }
                        SettingSlider("شفافیت کارت (%)",s.cardOpacity*100,15f..100f) { onChange(s.copy(cardOpacity=it/100)) }
                        SettingToggle("نمایش نام برنامه‌ها",s.showLabels) { onChange(s.copy(showLabels=it)) }
                        SettingToggle("گروه‌بندی الفبایی",s.alphabet) { onChange(s.copy(alphabet=it)) }
                        SettingToggle("نوار جستجوی همیشگی",s.searchBar) { onChange(s.copy(searchBar=it)) }
                        SettingChoices("مرتب‌سازی",s.sort,listOf("name" to "نام","recent" to "آخرین اجرای این لانچر")) { onChange(s.copy(sort=it)) }
                        SettingChoices("رنگ کارت‌ها و تأکید",s.palette,listOf("rose" to "رز مرجع","ocean" to "اقیانوسی","forest" to "جنگلی")) { onChange(s.copy(palette=it)) }
                    }
                    1 -> {
                        SettingTitle("تصویر پس‌زمینه")
                        Text("انتخاب عکس فقط پس‌زمینهٔ این لانچر را تغییر می‌دهد؛ به دسترسی گالری عمومی نیاز ندارد.")
                        Button(onClick=onWallpaper) { Text("انتخاب عکس از فایل‌ها") }
                        OutlinedButton(onClick=onClearWallpaper) { Text("حذف عکس و بازگشت به پس‌زمینهٔ اصلی") }
                        OutlinedButton(onClick=onSystemWallpaper) { Text("بازکردن انتخابگر والپیپر سیستم") }
                        SettingSlider("تاری پس‌زمینهٔ برنامه‌ها",s.drawerBlur.toFloat(),0f..25f) { onChange(s.copy(drawerBlur=it.roundToInt())) }
                        Text("تاری روی عکس انتخاب‌شده اعمال می‌شود؛ کارت‌ها و نوشته‌ها تار نمی‌شوند.",style=MaterialTheme.typography.bodySmall)
                        SettingSlider("تیرگی صفحهٔ برنامه‌ها (%)",s.drawerDim*100,0f..90f) { onChange(s.copy(drawerDim=it/100)) }
                        SettingSlider("تیرگی صفحهٔ خانه (%)",s.homeDim*100,0f..90f) { onChange(s.copy(homeDim=it/100)) }
                    }
                    2 -> {
                        SettingTitle("ساعت خانه")
                        SettingToggle("نمایش ساعت",s.showClock) { onChange(s.copy(showClock=it)) }
                        SettingSlider("اندازهٔ ساعت (sp)",s.clockSize.toFloat(),32f..110f) { onChange(s.copy(clockSize=it.roundToInt())) }
                        SettingToggle("فرمت ۲۴ ساعته",s.clock24) { onChange(s.copy(clock24=it)) }
                        SettingToggle("ساعت و دقیقه زیر هم",s.stackedClock) { onChange(s.copy(stackedClock=it)) }
                        SettingToggle("نمایش ثانیه",s.clockSeconds) { onChange(s.copy(clockSeconds=it)) }
                        SettingToggle("نمایش تاریخ میلادی",s.showDate) { onChange(s.copy(showDate=it)) }
                        SettingTitle("میان‌برهای خانه")
                        Text("با نگه‌داشتن انگشت روی برنامه، آن را به خانه اضافه کنید. حداکثر ۶۴ میان‌بر در صفحه‌های خانه و پوشه‌ها.")
                        if(s.pinned.isEmpty()) Text("هنوز میان‌بری انتخاب نشده")
                        s.pinned.forEachIndexed { index,id ->
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text(appNames[id] ?: id.substringAfterLast('/'),modifier=Modifier.weight(1f))
                                TextButton(enabled=index>0,onClick={ val list=s.pinned.toMutableList();java.util.Collections.swap(list,index,index-1);onChange(s.copy(pinned=list)) }) { Text("قبل‌تر") }
                                TextButton(onClick={onChange(s.copy(pinned=s.pinned-id))}) { Text("حذف") }
                            }
                        }
                        Text("افزودن، حذف، تغییر ارتفاع و ترتیب ویجت‌ها از صفحهٔ خانه انجام می‌شود.")
                    }
                    3 -> {
                        SettingTitle("حرکات روی محدودهٔ ساعت و فضای مخصوص هوم")
                        Text("برای جلوگیری از تداخل با ویجت‌ها و پیمایش، این حرکات روی خود ویجت‌ها اجرا نمی‌شوند. نگه‌داشتن روی برنامه منوی برنامه را باز می‌کند.")
                        val actions=gestureActions.map { it to actionLabels.getValue(it) }
                        SettingChoices("کشیدن به بالا",s.swipeUp,actions) { onChange(s.copy(swipeUp=it)) }
                        SettingChoices("کشیدن به پایین",s.swipeDown,actions) { onChange(s.copy(swipeDown=it)) }
                        SettingChoices("دو ضربه",s.doubleTap,actions) { onChange(s.copy(doubleTap=it)) }
                        SettingChoices("نگه‌داشتن",s.longPress,actions) { onChange(s.copy(longPress=it)) }
                        Text("عمداً از مجوز دسترس‌پذیری یا قفل‌کردن مصنوعی گوشی استفاده نمی‌شود.",style=MaterialTheme.typography.bodySmall)
                    }
                    4 -> {
                        SettingTitle("جلوهٔ زندهٔ آب‌وهوا")
                        Text("این حالت‌ها انتخاب دستیِ جلوه هستند، نه پیش‌بینی آب‌وهوای واقعی؛ نیازی به موقعیت مکانی یا اینترنت ندارند.")
                        SettingChoices("حالت",s.weather,listOf("rain" to "بارانی","snow" to "برفی","sunny" to "آفتابی","lightning" to "رعد و برق","storm" to "طوفانی","fog" to "مه‌آلود")) {onChange(s.copy(weather=it))}
                        SettingToggle("فعال‌بودن جلوهٔ آب‌وهوا",s.rainEnabled) {onChange(s.copy(rainEnabled=it))}
                        SettingSlider("شدت برف، نور و مه (%)",s.weatherAmount*100,0f..100f) {onChange(s.copy(weatherAmount=it/100))}
                        if(s.weather=="lightning" || s.weather=="storm") {
                            SettingToggle("روشن‌شدن ملایم صفحه با برق",s.gentleLightning) {onChange(s.copy(gentleLightning=it))}
                            Text("پیش‌فرض خاموش است. اگر به تغییر نور حساس هستید، خاموش نگه دارید؛ حالت بدون برق را انتخاب کنید.",style=MaterialTheme.typography.bodySmall)
                        }
                        Text("برف روی لبه‌ها می‌نشیند؛ طوفان باد متغیر و باران مایل دارد؛ مه لایه‌ای و نور خورشید آهسته حرکت می‌کنند.")
                        SettingTitle("آب با تغییر شکل و پاشش برخوردی")
                        Text("پاشش فقط با برخورد ایجاد می‌شود؛ قطره‌ها روی لبه آویزان می‌شوند، رد رطوبت می‌گذارند و سپس جدا می‌شوند.")
                        SettingSlider("اندازهٔ قطره (%)",s.dropScale*100,70f..180f){onChange(s.copy(dropScale=it/100))}
                        SettingSlider("قدرت پاشش (%)",s.splashStrength*100,0f..200f){onChange(s.copy(splashStrength=it/100))}
                        OutlinedButton(onClick=onPreviewRain){Text("دیدن باران روی برنامه‌های واقعی")}
                        SettingSlider("وضوح قطرات (%)",s.rainContrast*100,60f..180f) {onChange(s.copy(rainContrast=it/100))}

                        SettingToggle("جلوه در خانه و روی ویجت‌ها",s.rainHome) { onChange(s.copy(rainHome=it)) }
                        SettingToggle("جلوه در صفحهٔ برنامه‌ها",s.rainApps) { onChange(s.copy(rainApps=it)) }
                        SettingToggle("توقف هنگام ذخیرهٔ باتری سیستم",s.rainPowerSaver) { onChange(s.copy(rainPowerSaver=it)) }
                        SettingSlider("شدت (%)",s.intensity*100,0f..100f) { onChange(s.copy(intensity=it/100)) }
                        SettingSlider("سرعت (%)",s.speed*100,30f..200f) { onChange(s.copy(speed=it/100)) }
                        SettingSlider("جهت مورب؛ منفی از راست / مثبت از چپ",s.slant*100,-35f..35f) { onChange(s.copy(slant=it/100)) }
                        TextButton(onClick={onChange(s.copy(slant=0f))}) { Text("بارش کاملاً عمودی") }
                    }
                    5 -> {
                        SettingTitle("برنامه‌های مخفی")
                        Text("مخفی‌کردن فقط برنامه را از فهرست این لانچر پنهان می‌کند؛ قفل امنیتی یا حذف برنامه نیست.")
                        if(s.hidden.isEmpty()) Text("برنامهٔ مخفی ندارید")
                        s.hidden.forEach { id ->
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text(appNames[id] ?: id.substringAfterLast('/'),modifier=Modifier.weight(1f))
                                TextButton(onClick={onChange(s.copy(hidden=s.hidden-id))}) { Text("نمایش دوباره") }
                            }
                        }
                        Text("برای افزودن به خانه، مخفی‌کردن یا اطلاعات سیستم، روی برنامه نگه دارید.")
                    }
                    6 -> {
                        SettingToggle("نمایش نوار وضعیت",s.showStatusBar) { onChange(s.copy(showStatusBar=it)) }
                        SettingToggle("انیمیشن تغییر صفحه",s.animations) { onChange(s.copy(animations=it)) }
                        SettingToggle("بازخورد لرزشی",s.haptics) { onChange(s.copy(haptics=it)) }
                        SettingToggle("قفل جهت عمودی",s.portrait) { onChange(s.copy(portrait=it)) }
                        OutlinedButton(onClick=onDefaultHome) { Text("انتخاب لانچر پیش‌فرض") }
                        SettingTitle("نصب نسخهٔ جدید")
                        val context=androidx.compose.ui.platform.LocalContext.current
                        val info=remember {context.packageManager.getPackageInfo(context.packageName,0)}
                        Text("نسخهٔ نصب‌شده: ${info.versionName}")
                        val testBuild=(context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0
                        if(testBuild) Text("این APK آزمایشی است؛ برای آپدیت‌های پایدار از خروجی امضاشدهٔ ثابت استفاده کنید.",style=MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick=onDownloadUpdates){Text("بازکردن صفحهٔ دریافت نسخه‌ها")}
                        OutlinedButton(onClick=onInstallUpdate){Text("انتخاب و نصب APK آپدیت")}
                        Text("فقط نسخهٔ جدیدتر با شناسه و امضای یکسان پذیرفته می‌شود. تأیید نصب با خود اندروید است. APKهای تست ممکن است امضای موقت متفاوت داشته باشند.",style=MaterialTheme.typography.bodySmall)
                        SettingTitle("پشتیبان تنظیمات محلی")
                        Text("فایل JSON فقط تنظیمات، شناسهٔ میان‌برها و فهرست مخفی را دارد؛ چیدمان صفحه‌ها و پوشه‌ها هم ذخیره می‌شود؛ عکس و خود ویجت‌ها منتقل نمی‌شوند.")
                        OutlinedButton(onClick=onExport) { Text("ذخیرهٔ تنظیمات در فایل") }
                        OutlinedButton(onClick=onImport) { Text("بازیابی تنظیمات از فایل") }
                        OutlinedButton(onClick={reset=true}) { Text("بازنشانی تنظیمات لانچر") }
                        Text("ویجت‌ها، عکس و داده‌های سایر برنامه‌ها با بازنشانی تنظیمات پاک نمی‌شوند.")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        }
    }
    if(reset) AlertDialog(onDismissRequest={reset=false},title={Text("بازنشانی تنظیمات؟")},text={Text("ظاهر، حرکات، باران، میان‌برها و فهرست مخفی به حالت اولیه برمی‌گردند.")},
        confirmButton={TextButton(onClick={reset=false;onReset()}){Text("بازنشانی")}},dismissButton={TextButton(onClick={reset=false}){Text("انصراف")}})
}
@Composable private fun SettingTitle(text:String) { Text(text,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold) }
@Composable private fun SettingToggle(title:String,value:Boolean,onChange:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Text(title,modifier=Modifier.weight(1f)); Switch(checked=value,onCheckedChange=onChange)
    }
}
@Composable private fun SettingSlider(title:String,value:Float,range:ClosedFloatingPointRange<Float>,onChange:(Float)->Unit) {
    Column { Text("$title: ${value.roundToInt()}"); Slider(value=value.coerceIn(range.start,range.endInclusive),onValueChange=onChange,valueRange=range) }
}
@Composable private fun SettingChoices(title:String,value:String,choices:List<Pair<String,String>>,onChange:(String)->Unit) {
    Column { Text(title); Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        choices.forEach { (id,label)-> FilterChip(selected=id==value,onClick={onChange(id)},label={Text(label)}) }
    } }
}
