package com.rahim.paperlauncher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal val actionLabels = mapOf("none" to "بدون عملکرد", "apps" to "برنامه‌ها", "search" to "جستجو", "settings" to "تنظیمات", "wallpaper" to "والپیپر", "notifications" to "پنل اعلان اندروید", "lock" to "قفل صفحهٔ گوشی")

@Composable
internal fun SettingsScreen(s: LauncherSettings, onChange: (LauncherSettings)->Unit, appNames: Map<String,String>, iconPacks:Map<String,String>,
    onClose: ()->Unit, onWallpaper: ()->Unit, onClearWallpaper: ()->Unit, onSystemWallpaper: ()->Unit,
    onDefaultHome: ()->Unit, onInstallUpdate:()->Unit, onDownloadUpdates:()->Unit, onPreviewRain:()->Unit, onExport: ()->Unit, onImport: ()->Unit, onReset: ()->Unit, initialSection:Int=-1,onManageHome:()->Unit={},onEditNote:(String?)->Unit={},onCustomizeIcon:(String)->Unit={},onClearIconCache:()->Unit={},dockPreview:@Composable ()->Unit = {},weatherSource:@Composable ()->Unit = {},onPrivateExport:()->Unit={},onClearUsage:()->Unit={},onManageDock:()->Unit={},wallpaperPreview:@Composable ()->Unit={}) {
    SettingsTheme(s) {SettingsContent(s=s,onChange=onChange,appNames=appNames,iconPacks=iconPacks,onClose=onClose,onWallpaper=onWallpaper,onClearWallpaper=onClearWallpaper,onSystemWallpaper=onSystemWallpaper,onDefaultHome=onDefaultHome,onInstallUpdate=onInstallUpdate,onDownloadUpdates=onDownloadUpdates,onPreviewRain=onPreviewRain,onExport=onExport,onImport=onImport,onReset=onReset,initialSection=initialSection,onManageHome=onManageHome,onEditNote=onEditNote,onCustomizeIcon=onCustomizeIcon,onClearIconCache=onClearIconCache,dockPreview=dockPreview,weatherSource=weatherSource,onPrivateExport=onPrivateExport,onClearUsage=onClearUsage,onManageDock=onManageDock,wallpaperPreview=wallpaperPreview)}
}

@Composable
private fun SettingsContent(s: LauncherSettings, onChange: (LauncherSettings)->Unit, appNames: Map<String,String>, iconPacks:Map<String,String>,
    onClose: ()->Unit, onWallpaper: ()->Unit, onClearWallpaper: ()->Unit, onSystemWallpaper: ()->Unit,
    onDefaultHome: ()->Unit, onInstallUpdate:()->Unit, onDownloadUpdates:()->Unit, onPreviewRain:()->Unit, onExport: ()->Unit, onImport: ()->Unit, onReset: ()->Unit, initialSection:Int=-1,onManageHome:()->Unit={},onEditNote:(String?)->Unit={},onCustomizeIcon:(String)->Unit={},onClearIconCache:()->Unit={},dockPreview:@Composable ()->Unit = {},weatherSource:@Composable ()->Unit = {},onPrivateExport:()->Unit={},onClearUsage:()->Unit={},onManageDock:()->Unit={},wallpaperPreview:@Composable ()->Unit={}) {
    var section by rememberSaveable { mutableIntStateOf(initialSection) }
    var typeStudio by remember {mutableStateOf(false)}
    if(typeStudio) TypographyStudio(s,onChange) {typeStudio=false}
    var reset by remember { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    BackHandler(enabled=section>=0) {section=-1}
    val sections=listOf("ظاهر برنامه‌ها","پس‌زمینه","خانه و ساعت","حرکات لمسی","باران و سازگاری","برنامه‌های من","سیستم و پشتیبان","داک","فهرست برنامه‌ها","آیکون‌های اختصاصی","حرکت و انیمیشن","یادداشت‌های خانه")
    val descriptions=listOf("ستون‌ها، آیکون، کارت، رنگ و مرتب‌سازی","والپیپر، تاری و نور پس‌زمینه","ساعت، میان‌برها و صفحه‌های خانه","کشیدن، دو ضربه و نگه‌داشتن","قطرات، وضوح، شدت و باتری","نمایش دوبارهٔ برنامه‌های مخفی","نمایشگر، فایل پشتیبان و بازنشانی","ردیف، اندازه، فاصله، عرض و شفافیت داک","شبکه/فهرست، جستجو، دسته‌بندی و پوشه‌ها","نام، تصویر، شکل و حافظهٔ آیکون‌ها","سرعت، نوع گذار و کاهش حرکت","ساخت، ویرایش و اندازهٔ یادداشت‌های محلی")
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if(section<0) "تنظیمات لانچر" else sections[section],style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                Text("FasaLauncher · تنظیمات شخصی",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick={if(section>=0)section=-1 else onClose()}) {Text(if(section>=0)"دسته‌ها" else "بستن")}
        }
        if(section<0) {
            LazyColumn(Modifier.testTag("settings-categories").weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=24.dp)) {
                item("overview") {
                    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha=.22f),MaterialTheme.colorScheme.surfaceContainerHigh)),RoundedCornerShape(16.dp)).padding(18.dp)) {
                        Text("خانه، به سبک شما",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("${s.columns} ستون · ${s.pinned.size} میان‌بر · Android ${android.os.Build.VERSION.RELEASE}")
                        Text("FasaLauncher · شخصی‌سازی خانه، برنامه‌ها و حرکات",color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(12.dp))
                        SettingChoices("پوستهٔ تنظیمات",s.settingsTheme,listOf("system" to "همراه سیستم","light" to "روز","dark" to "شب")) {onChange(s.copy(settingsTheme=it))}
                    }
                }
                item("search") {OutlinedTextField(value=search,onValueChange={search=it},singleLine=true,label={Text("پیداکردن دستهٔ تنظیمات")},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp))}
                val matches=sections.indices.filter {search.isBlank() || DrawerCatalog.matches(DrawerItem(it.toString(),sections[it],alias=descriptions[it]+" "+SmartCatalog.destinations[it].keywords),search)}
                if(matches.isEmpty()) item("empty") {Text("دسته‌ای پیدا نشد")}
                itemsIndexed(matches,key={_,index->index}) {_,index->
                    Surface(onClick={section=index},border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=.55f)),shape=RoundedCornerShape(20.dp),color=MaterialTheme.colorScheme.surfaceContainerLow,modifier=Modifier.fillMaxWidth()) {
                        ListItem(headlineContent={Text(sections[index],fontWeight=FontWeight.Medium)},supportingContent={Text(descriptions[index],style=MaterialTheme.typography.bodySmall)},
                            leadingContent={Surface(color=MaterialTheme.colorScheme.primary.copy(alpha=.13f),shape=RoundedCornerShape(10.dp)) {
                                SettingsGlyph(index,MaterialTheme.colorScheme.primary,Modifier.padding(12.dp))
                            }},trailingContent={Text("‹",style=MaterialTheme.typography.headlineSmall)},colors=ListItemDefaults.colors(containerColor=Color.Transparent))
                    }
                }
            }
        } else {
        key(section) {
            Column(Modifier.weight(1f).background(MaterialTheme.colorScheme.surfaceContainer,RoundedCornerShape(24.dp)).padding(16.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Spacer(Modifier.height(6.dp))
                when(section) {
                    0 -> {
                        TextButton(onClick={typeStudio=true}){Text("پیش‌نمایش قلم و رنگ؛ اعمال یا انصراف")}
                        SettingTitle("چیدمان و کارت‌ها")
                        Text("اندازه‌های این صفحه برای خانه‌اند؛ فهرست برنامه‌ها تنظیمات مستقل دارد.",style=MaterialTheme.typography.bodySmall)
                        TextButton(onClick={section=8}){Text("تنظیمات مستقل فهرست برنامه‌ها")}
                        SettingChoices("سبک نمایش",s.visualStyle,listOf("reference" to "کارت‌های مرجع فیلم (پیش‌فرض)","classic" to "کارت‌های قبلی")) {onChange(s.copy(visualStyle=it))}
                        Text("کارت‌های رنگی، آیکون اصلی و وسط‌چین‌بودن ردیف‌های ناقص؛ سبک کپسولی جایگزین شده است.",style=MaterialTheme.typography.bodySmall)
                        TextButton(onClick={section=9}){Text("نام، تصویر و شکل اختصاصی آیکون‌ها")}
                        SettingChoices("بستهٔ آیکون",s.iconPack,listOf("" to "آیکون اصلی برنامه")+iconPacks.map {it.key to it.value}) {onChange(s.copy(iconPack=it))}
                        Text("بسته‌های نصب‌شدهٔ دارای appfilter پشتیبانی می‌شوند. آیکون‌های بدون نگاشت از خود برنامه گرفته می‌شوند.",style=MaterialTheme.typography.bodySmall)
                        SettingSlider("تعداد ستون‌ها",s.columns.toFloat(),2f..5f) { onChange(s.copy(columns=it.roundToInt())) }
                        SettingSlider("ارتفاع کارت (dp)",s.cardHeight.toFloat(),52f..110f) { onChange(s.copy(cardHeight=it.roundToInt())) }
                        SettingSlider("اندازهٔ آیکون (dp)",s.iconSize.toFloat(),24f..56f) { onChange(s.copy(iconSize=it.roundToInt())) }
                        SettingSlider("اندازهٔ نوشته (sp)",s.labelSize.toFloat(),9f..18f) { onChange(s.copy(labelSize=it.roundToInt())) }
                        SettingSlider("گردی گوشه‌ها (dp)",s.corner.toFloat(),0f..28f) { onChange(s.copy(corner=it.roundToInt())) }
                        SettingSlider("فاصلهٔ کارت‌ها (dp)",s.gap.toFloat(),4f..20f) { onChange(s.copy(gap=it.roundToInt())) }
                        SettingSlider("میزان شیشه‌ای‌بودن آیکون و کارت (%)",s.iconGlass*100,0f..100f) {onChange(s.copy(iconGlass=it/100))}
                        Text("شفافیت لایه، بازتاب روشن و شفافیت ملایم خود آیکون؛ متن خوانا می‌ماند. این افکت شکست نور سه‌بعدی نیست.",style=MaterialTheme.typography.bodySmall)
                        SettingSlider("شفافیت کارت (%)",s.cardOpacity*100,15f..100f) { onChange(s.copy(cardOpacity=it/100)) }
                        SettingToggle("نمایش نام برنامه‌ها",s.showLabels) { onChange(s.copy(showLabels=it)) }
                        SettingChoices("رنگ کارت‌ها و تأکید",s.palette,listOf("rose" to "رز مرجع","ocean" to "اقیانوسی","forest" to "جنگلی")) { onChange(s.copy(palette=it)) }
                    }
                    1 -> {
                        SettingTitle("تصویر پس‌زمینه")
                        SettingToggle("نمایش والپیپر سیستم اندروید",s.useSystemWallpaper) {onChange(s.copy(useSystemWallpaper=it))}
                        if(s.useSystemWallpaper)Text("والپیپر زنده یا تصویر خود اندروید نمایش داده می‌شود؛ تصویر آن خوانده یا کپی نمی‌شود. تاری فقط برای عکس شخصی لانچر در دسترس است.") else wallpaperPreview()
                        Text("انتخاب عکس فقط پس‌زمینهٔ این لانچر را تغییر می‌دهد؛ به دسترسی گالری عمومی نیاز ندارد.")
                        Button(onClick=onWallpaper) { Text("انتخاب عکس از فایل‌ها") }
                        OutlinedButton(onClick=onClearWallpaper) { Text("حذف عکس و بازگشت به پس‌زمینهٔ اصلی") }
                        OutlinedButton(onClick=onSystemWallpaper) { Text("بازکردن انتخابگر والپیپر سیستم") }
                        if(!s.useSystemWallpaper)SettingSlider("تاری پس‌زمینهٔ برنامه‌ها",s.drawerBlur.toFloat(),0f..25f) { onChange(s.copy(drawerBlur=it.roundToInt())) }
                        Text("تاری روی عکس انتخاب‌شده اعمال می‌شود؛ کارت‌ها و نوشته‌ها تار نمی‌شوند.",style=MaterialTheme.typography.bodySmall)
                        SettingSlider("تیرگی صفحهٔ برنامه‌ها (%)",s.drawerDim*100,0f..90f) { onChange(s.copy(drawerDim=it/100)) }
                        SettingSlider("تیرگی صفحهٔ خانه (%)",s.homeDim*100,0f..90f) { onChange(s.copy(homeDim=it/100)) }
                    }
                    2 -> {
                        SettingTitle("ساعت خانه")
                        SettingChoices("نوع ساعت",s.clock.style,listOf("digital" to "دیجیتال","analog" to "عقربه‌ای")) {onChange(s.copy(clock=s.clock.copy(style=it)))}
                        SettingChoices("قالب ویجت ساعت",s.clock.theme,ClockSettings.themes(s.clock.style).map {it to ClockSettings.themeLabels.getValue(it)}) {onChange(s.copy(clock=s.clock.copy(theme=it)))}
                        SettingToggle("نمایش روز هفته",s.clock.showWeekday) {onChange(s.copy(clock=s.clock.copy(showWeekday=it)))}
                        Text("ساعت ویجت داخلی قابل جابه‌جایی است: لمس برای تنظیمات، نگه‌داشتن و کشیدن برای حرکت. قالب، اندازه و صفحهٔ آن مستقل تنظیم می‌شود.")
                        SettingChoices("تقویم تاریخ",s.clock.calendar,listOf("gregorian" to "میلادی","persian" to "هجری خورشیدی")) {onChange(s.copy(clock=s.clock.copy(calendar=it)))}
                        SettingChoices("زبان ساعت و تاریخ",s.clock.language,listOf("system" to "زبان سیستم","fa" to "فارسی","en" to "English")) {onChange(s.copy(clock=s.clock.copy(language=it)))}
                        SettingChoices("منطقهٔ زمانی ساعت",s.clock.zone,listOf("system" to "منطقهٔ زمانی سیستم","UTC" to "UTC","Asia/Tehran" to "تهران","Europe/London" to "لندن")+(if(s.clock.zone !in listOf("system","UTC","Asia/Tehran","Europe/London"))listOf(s.clock.zone to s.clock.zone) else emptyList())) {onChange(s.copy(clock=s.clock.copy(zone=it)))}
                        var clockZone by remember(s.clock.zone) {mutableStateOf(s.clock.zone)}
                        var zoneError by remember {mutableStateOf(false)}
                        OutlinedTextField(clockZone,{clockZone=it.take(80)},singleLine=true,label={Text("شناسهٔ منطقهٔ زمانی، مانند Asia/Tehran")},modifier=Modifier.testTag("clock-zone-input"))
                        TextButton(onClick={
                            val candidate=s.clock.copy(zone=clockZone.trim())
                            zoneError=candidate.validated().zone!=candidate.zone
                            if(!zoneError)onChange(s.copy(clock=candidate))
                        },modifier=Modifier.testTag("clock-zone-save")){Text("اعمال منطقهٔ زمانی")}
                        if(zoneError)Text("شناسهٔ منطقهٔ زمانی معتبر نیست؛ تغییر انجام نشد.")
                        Text("ساعت داخلی از زمان دستگاه استفاده می‌کند؛ منطقهٔ زمانی انتخابی فقط نمایش را تغییر می‌دهد، نه ساعت سیستم را. پس از توقف صفحه، تیک دوره‌ای متوقف می‌شود.",style=MaterialTheme.typography.bodySmall)

                        SettingToggle("نمایش ساعت",s.showClock) { onChange(s.copy(showClock=it)) }
                        SettingSlider("اندازهٔ ساعت (sp)",s.clockSize.toFloat(),32f..110f) { onChange(s.copy(clockSize=it.roundToInt())) }
                        SettingToggle("فرمت ۲۴ ساعته",s.clock24) { onChange(s.copy(clock24=it)) }
                        SettingToggle("ساعت و دقیقه زیر هم",s.stackedClock) { onChange(s.copy(stackedClock=it)) }
                        SettingToggle("نمایش ثانیه",s.clockSeconds) { onChange(s.copy(clockSeconds=it)) }
                        SettingToggle("نمایش تاریخ",s.showDate) { onChange(s.copy(showDate=it)) }
                        SettingToggle("پنل محلی پیشنهادها و پیش‌بینی در خانه",s.smartPanel) {onChange(s.copy(smartPanel=it))}
                        SettingTitle("مدیریت چیدمان خانه")
                        SettingToggle("قفل چیدمان خانه",s.homeLocked) {onChange(s.copy(homeLocked=it))}
                        Text("این قفل فقط جلوی تغییر تصادفی چیدمان را می‌گیرد؛ قفل امنیتی برنامه‌ها نیست. بازنشانی و بازیابیِ تأییدشده همچنان مجاز است.",style=MaterialTheme.typography.bodySmall)
                        TextButton(onClick=onManageHome,modifier=Modifier.testTag("home-manage-settings")){Text("انتخاب و انتقال گروهی میان‌برها")}
                        TextButton(onClick={section=11}){Text("یادداشت‌های خانه")}
                        SettingToggle("هم‌ترازی آیکون‌ها با ابعاد کامل کارت",s.homeGrid.alignCards) {onChange(s.copy(homeGrid=s.homeGrid.copy(alignCards=it)))}
                        SettingToggle("شبکهٔ خانه با خانه‌های خالی",s.homeGrid.enabled) {if(!s.homeLocked)onChange(s.copy(homeGrid=s.homeGrid.copy(enabled=it)))}
                        if(s.homeGrid.enabled) {
                            SettingSlider("ستون‌های شبکه",s.homeGrid.columns.toFloat(),2f..5f) {if(!s.homeLocked)onChange(s.copy(homeGrid=s.homeGrid.copy(columns=it.roundToInt())))}
                            SettingSlider("ردیف‌های خالی اولیه",s.homeGrid.rows.toFloat(),1f..12f) {if(!s.homeLocked)onChange(s.copy(homeGrid=s.homeGrid.copy(rows=it.roundToInt())))}
                            Text("کارت را نگه دارید و بکشید؛ با هم‌ترازی روشن، چارچوب ابعاد کارت نمایش داده می‌شود و رهاکردن روی همان ردیف و ستون می‌نشیند. خانهٔ خالی برای انتخاب دستی جایگاه است. پوشه‌ها و ویجت‌ها فعلاً بیرون از این شبکه‌اند. حالت قبلی و ترتیب آن حفظ می‌شود.")
                        }
                        SettingTitle("میان‌برهای خانه")
                        Text("با نگه‌داشتن انگشت روی برنامه، آن را به خانه اضافه کنید. حداکثر ۶۴ میان‌بر در صفحه‌های خانه و پوشه‌ها.")
                        if(s.pinned.isEmpty()) Text("هنوز میان‌بری انتخاب نشده")
                        s.pinned.forEachIndexed { index,id ->
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text(appNames[id] ?: id.substringAfterLast('/'),modifier=Modifier.weight(1f))
                                TextButton(enabled=!s.homeLocked && index>0,onClick={ val list=s.pinned.toMutableList();java.util.Collections.swap(list,index,index-1);onChange(s.copy(pinned=list)) }) { Text("قبل‌تر") }
                                TextButton(enabled=!s.homeLocked,onClick={onChange(s.copy(pinned=s.pinned-id))}) { Text("حذف") }
                            }
                        }
                        Text("افزودن، حذف، تغییر ارتفاع و ترتیب ویجت‌ها از صفحهٔ خانه انجام می‌شود.")
                    }
                    3 -> {
                        SettingTitle("خانه و حرکات لمسی")
                        Text("نگه‌داشتن فضای خالی همیشه منوی خانه را باز می‌کند. نگه‌داشتن خود ویجت: قاب ویرایش؛ کشیدن قاب: جابه‌جایی؛ کشیدن دستگیرهٔ گوشه: تغییر اندازه در محدودهٔ مجاز سازنده.")
                        Text("سوایپ عمودی روی خانه و میان‌برها، دو ضربه فقط روی فضای خالی؛ این حرکات با لمس عادی و پیمایش داخل ویجت‌ها تداخل ندارند. نگه‌داشتن برنامه منوی همان برنامه را باز می‌کند.")
                        val actions=gestureActions.map { it to actionLabels.getValue(it) }
                        SettingChoices("کشیدن به بالا",s.swipeUp,actions) { onChange(s.copy(swipeUp=it)) }
                        SettingChoices("کشیدن به پایین",s.swipeDown,actions) { onChange(s.copy(swipeDown=it)) }
                        SettingChoices("دو ضربه",s.doubleTap,actions) { onChange(s.copy(doubleTap=it)) }
                        Text("نگه‌داشتن فضای خالی: منوی خانه (ثابت برای دسترسی همیشگی به تنظیمات)")
                        Text("قفل واقعی و پنل اعلان به فعال‌سازی اختیاری سرویس FasaLauncher در تنظیمات دسترس‌پذیری نیاز دارند؛ هنگام اولین استفاده توضیح و انتخاب نمایش داده می‌شود. سرویس متن صفحه و اعلان‌ها را نمی‌خواند. قفل به اندروید ۹ یا جدیدتر نیاز دارد.",style=MaterialTheme.typography.bodySmall)
                    }
                    4 -> {
                        weatherSource()
                        SettingToggle("حرکت آب با شیب گوشی (مصرف بیشتر)",s.tiltRunoff) {onChange(s.copy(tiltRunoff=it))}
                        Text("پیش‌فرض خاموش؛ فقط هنگام نمایش باران و فعال‌بودن لانچر حسگر روشن می‌شود. در ذخیرهٔ نیرو غیرفعال است. بدون حسگر، ریزش معمولی باقی می‌ماند.",style=MaterialTheme.typography.bodySmall)
                        SettingChoices("سقف نرخ شبیه‌سازی آب‌وهوا",s.weatherFps.toString(),listOf("60" to "۶۰ فریم (روان)","30" to "۳۰ فریم (کم‌مصرف)")) {onChange(s.copy(weatherFps=it.toInt()))}
                        Text("این سقف شبیه‌سازی است، نه تضمین نرخ نمایش گوشی. پس از مکث، انباشت فریم جبران نمی‌شود.",style=MaterialTheme.typography.bodySmall)
                        SettingTitle("جلوهٔ زندهٔ آب‌وهوا")
                        Text("این حالت‌ها انتخاب دستیِ جلوه هستند، نه پیش‌بینی آب‌وهوای واقعی؛ نیازی به موقعیت مکانی یا اینترنت ندارند.")
                        SettingChoices("حالت",s.weather,listOf("rain" to "بارانی","snow" to "برفی","sunny" to "آفتابی","lightning" to "رعد و برق","storm" to "طوفانی","fog" to "مه‌آلود")) {onChange(s.copy(weather=it))}
                        SettingToggle("فعال‌بودن جلوهٔ آب‌وهوا",s.rainEnabled) {onChange(s.copy(rainEnabled=it))}
                        SettingSlider("شدت برف، نور و مه (%)",s.weatherAmount*100,0f..100f) {onChange(s.copy(weatherAmount=it/100))}
                        if(s.weather=="lightning" || s.weather=="storm") {
                            SettingToggle("روشن‌شدن ملایم صفحه با برق",s.gentleLightning) {onChange(s.copy(gentleLightning=it))}
                            Text("روشنایی صفحه با برق هماهنگ است. اگر به تغییر نور حساس هستید، خاموش کنید یا حالت بدون برق را انتخاب کنید.",style=MaterialTheme.typography.bodySmall)
                        }
                        Text("برف روی لبه‌ها می‌نشیند؛ طوفان باد متغیر و باران مایل دارد؛ مه لایه‌ای و نور خورشید آهسته حرکت می‌کنند.")
                        SettingTitle("آب با تغییر شکل و پاشش برخوردی")
                        Text("پاشش فقط با برخورد ایجاد می‌شود؛ قطره‌ها روی لبه آویزان می‌شوند، رد رطوبت می‌گذارند و سپس جدا می‌شوند.")
                        SettingSlider("اندازهٔ قطره (%)",s.dropScale*100,70f..180f){onChange(s.copy(dropScale=it/100))}
                        SettingSlider("قدرت پاشش (%)",s.splashStrength*100,0f..200f){onChange(s.copy(splashStrength=it/100))}
                        OutlinedButton(onClick=onPreviewRain){Text("دیدن جلوه روی برنامه‌های واقعی")}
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
                    11 -> {
                        SettingTitle("یادداشت‌های خانه")
                        Text("ویجت یادداشت محلی و قابل ویرایش؛ بدون شبکه یا مجوز اضافه. این یادداشت AppWidget اندروید یا یادآور زمان‌دار نیست.")
                        Text("متن داخل پشتیبان JSON ذخیره می‌شود و رمزگذاری‌شده نیست؛ اطلاعات محرمانه ننویسید.",style=MaterialTheme.typography.bodySmall)
                        TextButton(enabled=!s.homeLocked && s.notes.items.size<20,onClick={onEditNote(null)},modifier=Modifier.testTag("settings-add-note")){Text("یادداشت تازه")}
                        if(s.notes.items.isEmpty())Text("هنوز یادداشتی ندارید")
                        s.notes.items.forEach {note ->
                            TextButton(onClick={onEditNote(note.id)},modifier=Modifier.testTag("settings-note:"+note.id)){Text("${note.title.ifBlank {"یادداشت"}} — صفحهٔ ${note.page+1}")}
                        }
                    }
                    9 -> {
                        SettingTitle("آیکون‌های اختصاصی")
                        Text("نام و تصویر دلخواه در خانه، داک، فهرست و پوشه‌ها مشترک است؛ برنامهٔ نصب‌شده تغییر نمی‌کند.")
                        SettingChoices("شکل آیکون",s.icons.shape,listOf("system" to "اصلی/بسته","circle" to "دایره","rounded" to "مربع گرد","square" to "مربع")) {onChange(s.copy(icons=s.icons.copy(shape=it)))}
                        Text("شکل روی تصویر رندرشده اعمال می‌شود؛ بازسازی لایه‌های داخلی تمام آیکون‌های تطبیقی نیست.",style=MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick=onClearIconCache,modifier=Modifier.testTag("icon-cache-clear")){Text("پاک‌سازی حافظهٔ موقت آیکون و بارگذاری دوباره")}
                        Text("حداکثر ۶۴ برنامهٔ شخصی‌سازی‌شده؛ مجموع دادهٔ تصاویر در تنظیمات حداکثر ۳۶۰ هزار نویسه. پاک‌سازی حافظهٔ موقت تصاویر ذخیره‌شده را حذف نمی‌کند.",style=MaterialTheme.typography.bodySmall)
                        var filter by rememberSaveable {mutableStateOf("")}
                        OutlinedTextField(filter,{filter=it.take(60)},singleLine=true,label={Text("پیداکردن برنامه برای ویرایش")},modifier=Modifier.fillMaxWidth().testTag("icon-app-search"))
                        appNames.filter {(id,name)->DrawerCatalog.matches(DrawerItem(id,name),filter)}.entries.sortedBy {it.value}.forEach {(id,name)->
                            TextButton(onClick={onCustomizeIcon(id)},modifier=Modifier.testTag("icon-edit:"+id)){Text(name)}
                        }
                    }
                    10 -> {
                        SettingTitle("حرکت و انیمیشن")
                        SettingToggle("انیمیشن‌های لانچر",s.animations) {onChange(s.copy(animations=it))}
                        SettingChoices("نوع گذار",s.motion.style,listOf("fade" to "محو ملایم","slide" to "حرکت کوتاه و محو","none" to "بدون حرکت")) {onChange(s.copy(motion=s.motion.copy(style=it)))}
                        SettingChoices("گذار صفحه‌های خانه",s.motion.homeTransition,listOf("slide" to "اسلاید نرم","fade" to "اسلاید و محو","zoom" to "بزرگ‌نمایی ملایم","depth" to "عمق لایه‌ای","none" to "ساده، بدون انیمیشن تکمیلی")) {onChange(s.copy(motion=s.motion.copy(homeTransition=it)))}
                        Text("صفحه‌های خانه با سوایپ افقی عوض می‌شوند؛ نقطهٔ فعال با حرکت انگشت بزرگ‌تر و روشن‌تر می‌شود. در حالت کاهش حرکت، افکت اضافه و میان‌یابی نقطه‌ها غیرفعال است؛ ورق‌زدن مستقیم همچنان کار می‌کند.",style=MaterialTheme.typography.bodySmall)
                        SettingSlider("سرعت حرکت (%)",s.motion.speedPercent.toFloat(),50f..200f) {onChange(s.copy(motion=s.motion.copy(speedPercent=it.roundToInt())))}
                        SettingToggle("ورود محتوای پوشه",s.motion.folders) {onChange(s.copy(motion=s.motion.copy(folders=it)))}
                        SettingToggle("بازخورد فشردن کارت برنامه",s.motion.press) {onChange(s.copy(motion=s.motion.copy(press=it)))}
                        SettingToggle("حرکت مرتب‌سازی داک",s.motion.placement) {onChange(s.copy(motion=s.motion.copy(placement=it)))}
                        SettingToggle("کاهش حرکت در ذخیرهٔ نیرو",s.motion.reduceOnPowerSave) {onChange(s.copy(motion=s.motion.copy(reduceOnPowerSave=it)))}
                        Text("خاموشی هر مقیاس انیمیشن سیستم و توقف Activity، حرکت لانچر را غیرفعال می‌کند. سرعت روی مدت‌های مستقل داک و فهرست اعمال می‌شود. حرکت Recents، بازشدن برنامه‌های دیگر و پنجره‌های سیستمی در اختیار لانچر نیست.",style=MaterialTheme.typography.bodySmall)
                        var preview by remember {mutableIntStateOf(0)}
                        TextButton(onClick={preview++},modifier=Modifier.testTag("motion-preview-button")){Text("اجرای پیش‌نمایش حرکت")}
                        LauncherScene(preview,Modifier.fillMaxWidth().height(72.dp)) {value ->
                            Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.surfaceContainerHighest,shape=RoundedCornerShape(14.dp)) {
                                Box(contentAlignment=Alignment.Center){Text("FasaLauncher · ${value+1}")}
                            }
                        }
                        OutlinedButton(onClick={onChange(s.copy(animations=true,motion=MotionSettings()))}){Text("بازنشانی تنظیمات حرکت")}
                    }
                    8 -> {
                        val d=s.drawer
                        CompositionLocalProvider(LocalDockLanguage provides d.language,
                            LocalLayoutDirection provides if(d.language=="en")LayoutDirection.Ltr else LayoutDirection.Rtl) {
                            SettingTitle(drawerText("فهرست برنامه‌ها"))
                            SettingChoices(drawerText("زبان فهرست"),d.language,listOf("fa" to "فارسی","en" to "English")) {onChange(s.copy(drawer=d.copy(language=it)))}
                            Text(drawerText("این تنظیمات مستقل از خانه و داک‌اند؛ نام برنامه‌ها از سیستم گرفته می‌شود."))
                            SettingChoices(drawerText("نوع نمایش"),d.layout,listOf("grid" to drawerText("شبکه‌ای"),"list" to drawerText("فهرستی"))) {onChange(s.copy(drawer=d.copy(layout=it)))}
                            SettingChoices(drawerText("مرتب‌سازی فهرست"),d.sort,listOf("name" to drawerText("نام"),"install" to drawerText("تازه نصب‌شده"),"recent" to drawerText("آخرین اجرا در لانچر"),"frequent" to drawerText("پرتکرار در لانچر"))) {onChange(s.copy(drawer=d.copy(sort=it)))}
                            SettingToggle(drawerText("دسته‌بندی خودکار"),d.categories) {onChange(s.copy(drawer=d.copy(categories=it)))}
                            Text(drawerText("دسته‌بندی از اطلاعات اعلام‌شدهٔ برنامه در اندروید است؛ موارد بدون اطلاعات در «سایر» قرار می‌گیرند."),style=MaterialTheme.typography.bodySmall)
                            SettingSlider(drawerText("ستون‌های فهرست"),d.columns.toFloat(),2f..8f) {onChange(s.copy(drawer=d.copy(columns=it.roundToInt())))}
                            SettingSlider(drawerText("آیکون فهرست (dp)"),d.iconSize.toFloat(),24f..64f) {onChange(s.copy(drawer=d.copy(iconSize=it.roundToInt())))}
                            SettingSlider(drawerText("ارتفاع کارت فهرست (dp)"),d.cardHeight.toFloat(),52f..110f) {onChange(s.copy(drawer=d.copy(cardHeight=it.roundToInt())))}
                            SettingSlider(drawerText("نوشتهٔ فهرست (sp)"),d.labelSize.toFloat(),9f..20f) {onChange(s.copy(drawer=d.copy(labelSize=it.roundToInt())))}
                            SettingSlider(drawerText("فاصلهٔ فهرست (dp)"),d.gap.toFloat(),4f..20f) {onChange(s.copy(drawer=d.copy(gap=it.roundToInt())))}
                            SettingToggle(drawerText("نام برنامه‌ها در شبکه"),d.showLabels) {onChange(s.copy(drawer=d.copy(showLabels=it)))}
                            SettingToggle(drawerText("سرصفحه‌های الفبایی"),d.alphabet) {onChange(s.copy(drawer=d.copy(alphabet=it)))}
                            SettingToggle(drawerText("ریل حروف با بزرگ‌نمایی"),d.rail) {onChange(s.copy(drawer=d.copy(rail=it)))}
                            SettingToggle(drawerText("جستجوی همیشگی فهرست"),d.searchBar) {onChange(s.copy(drawer=d.copy(searchBar=it)))}
                            SettingSlider(drawerText("مدت ورود و خروج فهرست (ms)"),d.animationMs.toFloat(),0f..600f) {onChange(s.copy(drawer=d.copy(animationMs=it.roundToInt())))}
                            Text(drawerText("خاموشی انیمیشن سیستم و لانچر رعایت می‌شود. آمار اخیر/پرتکرار محلی است و مجوز مصرف سیستم نمی‌خواهد."),style=MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick={onChange(s.copy(drawer=DrawerSettings(folders=d.folders)))}) {Text(drawerText("بازنشانی ظاهر فهرست بدون حذف پوشه‌ها"))}
                        }
                    }
                    7 -> {
                        val initialDock=remember {s.dock}
                        CompositionLocalProvider(LocalDockLanguage provides s.dock.language,
                            LocalLayoutDirection provides if(s.dock.language=="en")LayoutDirection.Ltr else LayoutDirection.Rtl) {
                        SettingTitle("داک مستقل")
                        FilledTonalButton(onClick=onManageDock,modifier=Modifier.testTag("dock-manager")){Text(dockText("مدیریت میان‌برها و پوشه‌های داک"))}
                        SettingChoices("زبان داک",s.dock.language,listOf("fa" to "فارسی","en" to "English")) {onChange(s.copy(dock=s.dock.copy(language=it)))}
                        Text(dockText("تغییرات بلافاصله ذخیره می‌شوند؛ میان‌برها با مخفی‌کردن داک حذف نمی‌شوند."))
                        SettingToggle("نمایش داک",s.dock.enabled) {onChange(s.copy(dock=s.dock.copy(enabled=it)))}
                        SettingToggle("قفل چیدمان داک",s.dock.locked) {onChange(s.copy(dock=s.dock.copy(locked=it)))}
                        Text(dockText("پیش‌نمایش زنده با میان‌برهای واقعی؛ برای افزودن، روی برنامه در خانه یا فهرست برنامه‌ها نگه دارید."),style=MaterialTheme.typography.bodySmall)
                        dockPreview()
                        SettingSlider("ردیف‌های داک",s.dock.rows.toFloat(),1f..3f) {onChange(s.copy(dock=s.dock.copy(rows=it.roundToInt())))}
                        SettingSlider("ستون‌های قابل‌نمایش داک",s.dock.visibleColumns.toFloat(),1f..8f) {onChange(s.copy(dock=s.dock.copy(visibleColumns=it.roundToInt())))}
                        Text(dockText("تا ۱۲ جایگاه (برنامه یا پوشه)؛ موارد اضافه بر عرض با اسکرول افقی در دسترس‌اند و با تغییر ابعاد حذف نمی‌شوند."),style=MaterialTheme.typography.bodySmall)
                        SettingSlider("آیکون داک (dp)",s.dock.iconSize.toFloat(),24f..56f) {onChange(s.copy(dock=s.dock.copy(iconSize=it.roundToInt())))}
                        SettingToggle("نمایش نام در داک",s.dock.showLabels) {onChange(s.copy(dock=s.dock.copy(showLabels=it)))}
                        SettingSlider("عرض کارت داک (dp)",s.dock.cellWidth.toFloat(),56f..100f) {onChange(s.copy(dock=s.dock.copy(cellWidth=it.roundToInt())))}
                        SettingSlider("ارتفاع کارت داک (dp)",s.dock.cellHeight.toFloat(),52f..96f) {onChange(s.copy(dock=s.dock.copy(cellHeight=it.roundToInt())))}
                        SettingSlider("فاصلهٔ داک (dp)",s.dock.gap.toFloat(),4f..20f) {onChange(s.copy(dock=s.dock.copy(gap=it.roundToInt())))}
                        SettingSlider("عرض داک (%)",s.dock.widthPercent.toFloat(),50f..100f) {onChange(s.copy(dock=s.dock.copy(widthPercent=it.roundToInt())))}
                        SettingSlider("شفافیت کارت داک (%)",s.dock.opacity*100,15f..100f) {onChange(s.copy(dock=s.dock.copy(opacity=it/100)))}
                        SettingSlider("گردی کارت داک (dp)",s.dock.corner.toFloat(),0f..28f) {onChange(s.copy(dock=s.dock.copy(corner=it.roundToInt())))}
                        SettingTitle("پس‌زمینهٔ داک")
                        SettingChoices("جنس پس‌زمینهٔ داک",s.dock.background,listOf("none" to "بدون لایهٔ پس‌زمینه","color" to "رنگی / مات","glass" to "شیشه‌ای با تاری والپیپر")) {onChange(s.copy(dock=s.dock.copy(background=it)))}
                        if(s.dock.background!="none") {
                            SettingSlider("شفافیت پس‌زمینهٔ داک (%)",s.dock.backgroundOpacity*100,0f..100f) {onChange(s.copy(dock=s.dock.copy(backgroundOpacity=it/100)))}
                            SettingSlider("گردی پنل داک (dp)",s.dock.panelCorner.toFloat(),0f..48f) {onChange(s.copy(dock=s.dock.copy(panelCorner=it.roundToInt())))}
                            listOf("قرمز" to 16,"سبز" to 8,"آبی" to 0).forEach {(name,shift) ->
                                SettingSlider("$name پس‌زمینهٔ داک",((s.dock.backgroundColor ushr shift) and 255).toFloat(),0f..255f) {
                                    val color=(s.dock.backgroundColor and (255 shl shift).inv()) or (it.roundToInt() shl shift) or (255 shl 24)
                                    onChange(s.copy(dock=s.dock.copy(backgroundColor=color)))
                                }
                            }
                            if(s.dock.background=="glass") {
                                SettingSlider("تاری والپیپر زیر داک (dp)",s.dock.blur.toFloat(),0f..25f) {onChange(s.copy(dock=s.dock.copy(blur=it.roundToInt())))}
                                Text(dockText("در Android 12+ فقط لایهٔ والپیپر داخلی محو می‌شود، نه آیکون‌ها یا نوشته‌ها. محتوای برنامه‌های دیگر/والپیپر زنده نمونه‌برداری نمی‌شود؛ نسخه‌های قدیمی‌تر لایهٔ نیمه‌شفاف دارند."),style=MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text(dockText("ترتیب در صفحهٔ کوتاه برای حفظ فضای خانه به‌صورت خودکار کم‌ردیف می‌شود؛ داده‌ها و تنظیم اصلی محفوظ‌اند."),style=MaterialTheme.typography.bodySmall)
                        SettingTitle("رفتار و حرکت")
                        SettingToggle("مخفی‌سازی خودکار داک",s.dock.autoHide) {onChange(s.copy(dock=s.dock.copy(autoHide=it)))}
                        if(s.dock.autoHide)SettingSlider("زمان بی‌کاری داک (ثانیه)",s.dock.hideSeconds.toFloat(),3f..30f) {onChange(s.copy(dock=s.dock.copy(hideSeconds=it.roundToInt())))}
                        Text(dockText("دکمهٔ نمایش همیشه در دسترس است. هنگام ویرایش، بازبودن پوشه یا TalkBack مخفی‌سازی خودکار متوقف می‌شود."),style=MaterialTheme.typography.bodySmall)
                        SettingSlider("مدت انیمیشن داک (ms)",s.dock.animationMs.toFloat(),0f..600f) {onChange(s.copy(dock=s.dock.copy(animationMs=it.roundToInt())))}
                        Text(dockText("صفر یعنی بدون انیمیشن؛ خاموش‌کردن انیمیشن در سیستم یا لانچر هم رعایت می‌شود. برای جابه‌جایی لمسی، از منوی «داک ⋯» وارد حالت ویرایش شوید."),style=MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick={onChange(s.copy(dock=initialDock))}){Text(dockText("برگرداندن تنظیمات داک هنگام ورود"))}
                        OutlinedButton(onClick={onChange(s.copy(dock=DockSettings()))}){Text(dockText("بازنشانی ظاهر داک بدون حذف میان‌برها"))}
                    }
                        }
                    6 -> {
                        OutlinedButton(onClick=onPrivateExport,modifier=Modifier.testTag("backup-private-export")){Text("پشتیبان رمزگذاری‌شده با عبارت عبور")}
                        Text("پشتیبان عادی JSON رمزگذاری نشده و شامل متن یادداشت‌هاست؛ آن را عمومی نکنید. بازیابی، فایل عادی و رمزگذاری‌شده را تشخیص می‌دهد. شهر/رضایت هوا و شناسهٔ میزبانی ویجت منتقل نمی‌شوند.",style=MaterialTheme.typography.bodySmall)
                        var eraseUsage by remember {mutableStateOf(false)}
                        TextButton(onClick={eraseUsage=true},modifier=Modifier.testTag("privacy-clear-usage")){Text("حذف تاریخچهٔ اجرا و پیشنهادهای محلی")}
                        if(eraseUsage)AlertDialog(onDismissRequest={eraseUsage=false},title={Text("تاریخچهٔ محلی پاک شود؟")},text={Text("فقط زمان و شمارندهٔ اجرا از این لانچر پاک می‌شود؛ برنامه‌ها، چیدمان، یادداشت و داده‌های مالی حفظ می‌شوند.")},confirmButton={TextButton(onClick={onClearUsage();eraseUsage=false},modifier=Modifier.testTag("privacy-clear-usage-confirm")){Text("پاک‌کردن تاریخچه")}},dismissButton={TextButton(onClick={eraseUsage=false}){Text("انصراف")}})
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
                        Text("یادداشت‌های داخلی، ویجت‌ها، عکس و داده‌های سایر برنامه‌ها با بازنشانی تنظیمات پاک نمی‌شوند.")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        }
    }
    if(reset) AlertDialog(onDismissRequest={reset=false},title={Text("بازنشانی تنظیمات؟")},text={Text("ظاهر، آیکون‌های اختصاصی، حرکات، باران، میان‌برها و فهرست مخفی به حالت اولیه برمی‌گردند. متن و اندازهٔ یادداشت‌ها نگه داشته می‌شود؛ حذف هر یادداشت تأیید جداگانه دارد.")},
        confirmButton={TextButton(onClick={reset=false;onReset()}){Text("بازنشانی")}},dismissButton={TextButton(onClick={reset=false}){Text("انصراف")}})
}
@Composable private fun SettingTitle(text:String) { Text(dockText(text),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold) }
@Composable internal fun SettingToggle(title:String,value:Boolean,onChange:(Boolean)->Unit) {
    val spoken=dockText(title)
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Text(spoken,modifier=Modifier.weight(1f)); Switch(checked=value,onCheckedChange=onChange,modifier=Modifier.testTag("toggle:$title").semantics {contentDescription=spoken})
    }
}
@Composable internal fun SettingSlider(title:String,value:Float,range:ClosedFloatingPointRange<Float>,onChange:(Float)->Unit) {
    val spoken=dockText(title)
    Column { Text("$spoken: ${value.roundToInt()}"); Slider(modifier=Modifier.testTag("slider:$title").semantics {contentDescription=spoken},value=value.coerceIn(range.start,range.endInclusive),onValueChange=onChange,valueRange=range) }
}
@Composable internal fun SettingChoices(title:String,value:String,choices:List<Pair<String,String>>,onChange:(String)->Unit) {
    var expanded by remember(title){mutableStateOf(false)}
    Column {
        Text(dockText(title),style=MaterialTheme.typography.labelLarge)
        Surface(onClick={expanded=true},shape=RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.surfaceContainerHighest,modifier=Modifier.fillMaxWidth().testTag("choice:$title")) {
            Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
                Text(dockText(choices.firstOrNull {it.first==value}?.second ?: value),modifier=Modifier.weight(1f))
                Text("⌄",modifier=Modifier.padding(horizontal=8.dp))
            }
        }
    }
    if(expanded)AlertDialog(onDismissRequest={expanded=false},title={Text(dockText(title))},text={
        Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())) {
            choices.forEach {(id,label)->
                Row(Modifier.fillMaxWidth().testTag("option:$title:$id").selectable(selected=value==id,role=Role.RadioButton,onClick={expanded=false;onChange(id)}).padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(selected=value==id,onClick=null)
                    Spacer(Modifier.width(10.dp));Text(dockText(label),modifier=Modifier.weight(1f))
                }
            }
        }
    },confirmButton={TextButton(onClick={expanded=false}){Text(dockText("انصراف"))}})
}
