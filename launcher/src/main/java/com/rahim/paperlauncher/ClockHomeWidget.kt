package com.rahim.paperlauncher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Internal, default-present widget. Time stays real; the widget owns its own bounds/settings. */
@Composable
internal fun ClockHomeWidget(s:LauncherSettings,page:Int,pageCount:Int,onChange:(LauncherSettings)->Unit,
    exclusions:MutableMap<String,Rect>,surfaces:MutableMap<String,RainSurface>) {
    val c=s.clock.validated()
    if(page!=c.page.coerceAtMost(pageCount-1) || (!s.showClock && !s.showDate))return
    val density=LocalDensity.current.density
    var menu by remember {mutableStateOf(false)}
    var delta by remember {mutableStateOf(Offset.Zero)}
    var travel by remember {mutableFloatStateOf(0f)}
    val latest by rememberUpdatedState(s)
    val save by rememberUpdatedState(onChange)
    val surface="home:clock"
    DisposableEffect(surface) {onDispose {surfaces.remove(surface)}}
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewport=Size(maxWidth.value*density,maxHeight.value*density)
        val size=Size(viewport.width*c.widthPercent/100f,minOf(c.heightDp*density,viewport.height))
        val base=HomeFreePlacement.offset(c.position,viewport,size)
        Column(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset {IntOffset((base.x+delta.x).roundToInt(),(base.y+delta.y).roundToInt())}
            .size((size.width/density).dp,(size.height/density).dp).clipToBounds().testTag("home-clock")
            .homeGestureExclusion("clock:$page",exclusions)
            .onGloballyPositioned {val r=it.boundsInRoot();if(c.theme=="panel")surfaces[surface]=RainSurface(surface,r.left/density,r.top/density,r.right/density,r.bottom/density,14f) else surfaces.remove(surface)}
            .background(accentColor(s.palette).copy(alpha=if(c.theme=="panel").12f else 0f),RoundedCornerShape(14.dp))
            .clickable {menu=true}
            .pointerInput(s.homeLocked,viewport,size,c.position) {
                if(!s.homeLocked)detectDragGesturesAfterLongPress(onDragStart={travel=0f;delta=Offset.Zero},onDragCancel={delta=Offset.Zero},
                    onDrag={change,amount ->change.consume();delta+=amount;travel=maxOf(travel,delta.getDistance())},onDragEnd={
                        if(travel<viewConfiguration.touchSlop)menu=true
                        else HomeFreePlacement.point(base+delta,Rect(Offset.Zero,viewport),size)?.let {save(latest.copy(clock=latest.clock.copy(position=it)))}
                        delta=Offset.Zero
                    })
            }.padding(8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
            ClockWidget(s,if(c.theme=="panel")null else surfaces)
        }
    }
    if(menu)AlertDialog(onDismissRequest={menu=false},title={Text("ویجت ساعت")},text={
        Column(Modifier.heightIn(max=440.dp).verticalScroll(rememberScrollState())) {
            SettingChoices("نوع ساعت",c.style,listOf("digital" to "دیجیتال","analog" to "عقربه‌ای")) {onChange(s.copy(clock=c.copy(style=it).validated()))}
            SettingChoices("قالب ساعت",c.theme,ClockSettings.themes(c.style).map {it to ClockSettings.themeLabels.getValue(it)}) {onChange(s.copy(clock=c.copy(theme=it)))}
            SettingToggle("تاریخ",s.showDate) {onChange(s.copy(showDate=it))}
            SettingToggle("روز هفته",c.showWeekday) {onChange(s.copy(clock=c.copy(showWeekday=it)))}
            SettingToggle("ثانیه",s.clockSeconds) {onChange(s.copy(clockSeconds=it))}
            SettingToggle("فرمت ۲۴ ساعته",s.clock24) {onChange(s.copy(clock24=it))}
            if(!s.homeLocked) {
            SettingSlider("عرض ویجت (%)",c.widthPercent.toFloat(),35f..100f) {onChange(s.copy(clock=c.copy(widthPercent=it.roundToInt())))}
            SettingSlider("ارتفاع ویجت",c.heightDp.toFloat(),100f..400f) {onChange(s.copy(clock=c.copy(heightDp=it.roundToInt())))}
            SettingChoices("صفحهٔ ویجت",c.page.toString(),(0 until pageCount).map {it.toString() to "صفحهٔ ${it+1}"}) {onChange(s.copy(clock=c.copy(page=it.toInt())))}
            }
            Text("منطقهٔ زمانی، تقویم و زبان از تنظیمات ← خانه و ساعت قابل انتخاب است. نگه دارید و بکشید تا جای ویجت تغییر کند.")
        }
    },confirmButton={TextButton(onClick={menu=false}){Text("بستن")}})
}
