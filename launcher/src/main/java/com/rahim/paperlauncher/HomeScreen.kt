package com.rahim.paperlauncher

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
    apps:List<AppEntry>,workspace:WorkspaceStore,onChange:(LauncherSettings)->Unit,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,onAction:(String)->Unit,onApps: () -> Unit) {
    var picker by remember { mutableStateOf(false) }
    var removePage by remember {mutableStateOf(false)}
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
                var horizontal by remember {mutableFloatStateOf(0f)}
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
                    .pointerInput(workspace.page,workspace.pages) {
                        detectHorizontalDragGestures(onDragStart={horizontal=0f},onHorizontalDrag={change,amount->change.consume();horizontal+=amount},
                            onDragEnd={if(horizontal < -48*density)workspace.select(workspace.page+1) else if(horizontal>48*density)workspace.select(workspace.page-1);horizontal=0f},onDragCancel={horizontal=0f})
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
            item("workspace:${workspace.page}") {HomeShortcuts(apps,s,workspace,editing,surfaces,onChange,onOpen,onMenu)}
            if(widgets.ids.isEmpty()) item("empty") {
                Text("برای قرار دادن ویجت واقعی روی صفحهٔ هوم، «افزودن ویجت» را بزنید.",color=Color(0xFFD5BBC7),modifier=Modifier.padding(vertical=20.dp))
            }
            items(widgets.ids.filter {workspace.pageOf("widget:$it")==workspace.page},key={ it }) { id ->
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
                    if(editing) Column {
                        Row(Modifier.horizontalScroll(rememberScrollState())) {repeat(workspace.pages){page->TextButton(onClick={workspace.moveWidget(id,page)}){Text("صفحه ${page+1}")}}}
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        TextButton(onClick={ widgets.moveUp(id) }) { Text("بالاتر") }
                        TextButton(onClick={ height=(height-40).coerceAtLeast(80); widgets.resize(id,height) }) { Text("−") }
                        TextButton(onClick={ height=(height+40).coerceAtMost(480); widgets.resize(id,height) }) { Text("+") }
                        TextButton(onClick={ widgets.remove(id) }) { Text("حذف") }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
            repeat(workspace.pages) {index->FilterChip(selected=workspace.page==index,onClick={workspace.select(index)},label={Text("${index+1}")},modifier=Modifier.padding(horizontal=3.dp))}
            if(editing) {
                TextButton(enabled=workspace.pages<5,onClick=workspace::addPage){Text("+ صفحه")}
                TextButton(enabled=workspace.pages>1,onClick={removePage=true}){Text("− صفحه")}
            }
        }
        if(editing) TextButton(enabled=workspace.folders.size<30,onClick={workspace.createFolder("پوشهٔ جدید")},modifier=Modifier.align(Alignment.CenterHorizontally)){Text("ساخت پوشه در این صفحه")}
        FilledTonalButton(onClick=onApps,modifier=Modifier.fillMaxWidth().padding(14.dp)) { Text("همهٔ برنامه‌ها") }
    }
    if(removePage) AlertDialog(onDismissRequest={removePage=false},title={Text("حذف آخرین صفحه؟")},text={Text("میان‌برها، پوشه‌ها و ویجت‌های آن به صفحهٔ قبلی منتقل می‌شوند؛ حذف نمی‌شوند.")},
        confirmButton={TextButton(onClick={workspace.removeLastPage();removePage=false}){Text("انتقال و حذف صفحه")}},dismissButton={TextButton(onClick={removePage=false}){Text("انصراف")}})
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
