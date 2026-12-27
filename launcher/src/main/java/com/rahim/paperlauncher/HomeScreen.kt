package com.rahim.paperlauncher

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun HomeScreen(widgets: WidgetController, surfaces: MutableMap<String,RainSurface>, s:LauncherSettings,
    apps:List<AppEntry>,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,onAction:(String)->Unit,onApps: () -> Unit) {
    var picker by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(Date()) }
    val density = LocalDensity.current.density
    val currentAction by rememberUpdatedState(onAction)
    LaunchedEffect(s.clockSeconds) { while (true) { now = Date(); delay(if(s.clockSeconds)1000 else 60000-System.currentTimeMillis()%60000) } }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal=14.dp), verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick={ picker=true }) { Text("افزودن ویجت") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick={ editing=!editing }) { Text(if(editing) "پایان ویرایش" else "ویرایش ویجت‌ها") }
        }
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(14.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            item("clock") {
                var distance by remember { mutableFloatStateOf(0f) }
                Column(Modifier.fillMaxWidth().heightIn(min=100.dp).padding(end=18.dp)
                    .pointerInput(s.swipeUp,s.swipeDown) {
                        detectVerticalDragGestures(onVerticalDrag={change,amount->change.consume();distance+=amount},
                            onDragStart={distance=0f},onDragCancel={distance=0f},onDragEnd={
                                if(distance < -48*density) currentAction(s.swipeUp)
                                else if(distance > 48*density) currentAction(s.swipeDown)
                                distance=0f
                            })
                    }
                    .pointerInput(s.doubleTap,s.longPress) {
                        detectTapGestures(onDoubleTap={currentAction(s.doubleTap)},onLongPress={currentAction(s.longPress)})
                    },horizontalAlignment=Alignment.End) {
                    if(s.showClock) {
                        val hours=if(s.clock24) "HH" else "hh"
                        val pattern=hours+(if(s.stackedClock) "\n" else ":")+"mm"+(if(s.clockSeconds) ":ss" else "")+(if(s.clock24) "" else " a")
                        Text(SimpleDateFormat(pattern,Locale.getDefault()).format(now),fontSize=s.clockSize.sp,lineHeight=s.clockSize.sp,
                            fontWeight=FontWeight.ExtraLight,color=accentColor(s.palette))
                    } else Text("محدودهٔ حرکات لمسی خانه",color=accentColor(s.palette),modifier=Modifier.padding(vertical=20.dp))
                    if(s.showDate) Text(SimpleDateFormat("EEE, MMM d",Locale.getDefault()).format(now),fontSize=12.sp,color=accentColor(s.palette))
                }
            }
            val pinned=s.pinned.mapNotNull { id->apps.firstOrNull {it.component.flattenToString()==id} }
            if(pinned.isNotEmpty()) item("shortcuts") {
                Column(verticalArrangement=Arrangement.spacedBy(s.gap.dp)) {
                    pinned.chunked(s.columns).forEach { row ->
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(s.gap.dp)) {
                            row.forEach { app->Box(Modifier.weight(1f)) {AppCard(app,s,surfaces,onOpen,onMenu,home=true)} }
                            repeat(s.columns-row.size) {Spacer(Modifier.weight(1f))}
                        }
                    }
                }
            }
            if(widgets.ids.isEmpty()) item("empty") {
                Text("برای قرار دادن ویجت واقعی روی صفحهٔ هوم، «افزودن ویجت» را بزنید.",color=Color(0xFFD5BBC7),modifier=Modifier.padding(vertical=20.dp))
            }
            items(widgets.ids,key={ it }) { id ->
                val key="widget:$id"
                var height by remember(id) { mutableIntStateOf(widgets.height(id)) }
                DisposableEffect(key) { onDispose { surfaces.remove(key) } }
                Column {
                    val info=widgets.info(id)
                    if(info!=null) {
                        AndroidView(factory={ widgets.createView(id) },modifier=Modifier.fillMaxWidth().height(height.dp)
                            .onGloballyPositioned { c ->
                                val p=c.positionInRoot()
                                surfaces[key]=RainSurface(key,p.x/density,p.y/density,(p.x+c.size.width)/density,(p.y+c.size.height)/density,12f)
                            },update={ view ->
                                view.post {
                                    val width=(view.width/density).toInt()
                                    if(width>0 && view.tag != Pair(width,height)) {
                                        widgets.setSize(view,width,height); view.tag=Pair(width,height)
                                    }
                                }
                            })
                    } else {
                        Text("این ویجت دیگر در دسترس نیست؛ از حالت ویرایش حذفش کنید.",color=Color.White)
                    }
                    if(editing) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        TextButton(onClick={ widgets.moveUp(id) }) { Text("بالاتر") }
                        TextButton(onClick={ height=(height-40).coerceAtLeast(80); widgets.resize(id,height) }) { Text("−") }
                        TextButton(onClick={ height=(height+40).coerceAtMost(480); widgets.resize(id,height) }) { Text("+") }
                        TextButton(onClick={ widgets.remove(id) }) { Text("حذف") }
                    }
                }
            }
        }
        FilledTonalButton(onClick=onApps,modifier=Modifier.fillMaxWidth().padding(14.dp)) { Text("همهٔ برنامه‌ها") }
    }
    if(picker) {
        val providers=remember { widgets.providers() }
        AlertDialog(onDismissRequest={picker=false},title={Text("انتخاب ویجت اندروید")},text={
            LazyColumn(Modifier.heightIn(max=440.dp)) {
                if(providers.isEmpty()) item { Text("ویجتی روی دستگاه پیدا نشد") }
                items(providers,key={it.provider.flattenToString()}) { provider ->
                    TextButton(onClick={picker=false;widgets.add(provider)},modifier=Modifier.fillMaxWidth()) {
                        Text(provider.loadLabel(androidx.compose.ui.platform.LocalContext.current.packageManager).toString())
                    }
                }
            }
        },confirmButton={TextButton(onClick={picker=false}){Text("بستن")}})
    }
}
