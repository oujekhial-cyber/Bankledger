package com.rahim.paperlauncher

import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(widgets: WidgetController, surfaces: MutableMap<String,RainSurface>, s:LauncherSettings,
    apps:List<AppEntry>,workspace:WorkspaceStore,onChange:(LauncherSettings)->Unit,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,onAction:(String)->Unit,onApps: () -> Unit) {
    var homeMenu by remember {mutableStateOf(false)}
    var selectedWidget by remember {mutableStateOf<Int?>(null)}
    var picker by remember { mutableStateOf(false) }
    var removePage by remember {mutableStateOf(false)}
    var editing by remember { mutableStateOf(false) }
    val drag=remember {DockDragController()}
    var rootOrigin by remember {mutableStateOf(Offset.Zero)}
    var transferError by remember {mutableStateOf<String?>(null)}
    fun transferToHome(id:String) {
        if(s.dock.locked)return
        val folder=workspace.dockFolders.firstOrNull {it.key==id}
        val members=folder?.members ?: listOf(id)
        val pins=(s.pinned+members).distinct()
        if(pins.size>64 || (folder!=null && workspace.folders.size>=30)) {
            transferError="خانه جای کافی ندارد؛ انتقال انجام نشد و محتوا در داک محفوظ است.";return
        }
        onChange(s.copy(pinned=pins))
        if(folder!=null) {
            val homeFolder=workspace.createFolder(folder.name)
            members.forEach {workspace.addToFolder(it,homeFolder.id)}
        } else workspace.moveApp(id,workspace.page)
        workspace.removeFromDock(id)
        // Cross-container changes also affect settings.pinned: local-only dock undo must not undo half a transfer.
        workspace.clearDockHistory()
    }
    fun homeFolderToDock(folderId:String,target:String?=null) {
        if(s.dock.locked)return
        val folder=workspace.folders.firstOrNull {it.id==folderId} ?: return
        val targetFolder=workspace.dockFolders.firstOrNull {it.key==target}
        if(targetFolder==null && workspace.dock.size>=DockLayout.CAPACITY) {transferError="داک پر است؛ پوشه در خانه محفوظ ماند.";return}
        if(targetFolder!=null && (targetFolder.members+folder.members).distinct().size>64) {transferError="پوشهٔ مقصد جای کافی ندارد.";return}
        val key=targetFolder?.key ?: workspace.createDockFolder(folder.name) ?: return
        folder.members.forEach {workspace.addToDockFolder(key,it)}
        workspace.deleteFolder(folderId)
        onChange(s.copy(pinned=s.pinned-folder.members.toSet()))
        workspace.clearDockHistory()
    }
    SideEffect {
        drag.onDrop={item,point ->
            if(!item.fromDock && drag.homeBounds.contains(point)) {
                val target=drag.homeCells.entries.firstOrNull {it.value.contains(point)}?.key
                if(target!=null && target!=item.id && target in s.pinned && item.id in s.pinned) {
                    val pins=s.pinned.toMutableList()
                    java.util.Collections.swap(pins,pins.indexOf(item.id),pins.indexOf(target));onChange(s.copy(pinned=pins))
                }
            } else if(!s.dock.locked) {
                if(drag.dockBounds.contains(point)) {
                    val target=drag.cells.entries.firstOrNull {it.value.contains(point)}?.key
                    if(item.id.startsWith("home-folder:"))homeFolderToDock(item.id.removePrefix("home-folder:"),target)
                    else if(target!=null && target.startsWith(DOCK_FOLDER_PREFIX) && target!=item.id && !item.id.startsWith(DOCK_FOLDER_PREFIX)) {
                        workspace.addToDockFolder(target,item.id)
                        val added=workspace.dockFolders.firstOrNull {it.key==target}?.members?.contains(item.id)==true
                        if(added && !item.fromDock) {onChange(s.copy(pinned=s.pinned-item.id));workspace.removeFromFolder(item.id);workspace.clearDockHistory()}
                        else if(!added)transferError="پوشه پر است؛ انتقال انجام نشد."
                    } else {
                        workspace.insertInDock(item.id,workspace.dock.indexOf(target).takeIf {it>=0} ?: workspace.dock.size)
                        if(item.id in workspace.dock && !item.fromDock) {
                            onChange(s.copy(pinned=s.pinned-item.id));workspace.removeFromFolder(item.id);workspace.clearDockHistory()
                        } else if(item.id !in workspace.dock)transferError="داک پر است؛ میان‌بر در خانه محفوظ ماند."
                    }
                } else if(item.fromDock && drag.homeBounds.contains(point))transferToHome(item.id)
            }
        }
    }
    LaunchedEffect(editing,s.dock.locked) {if(!editing || s.dock.locked)drag.cancel()}
    BackHandler(enabled=homeMenu || selectedWidget!=null || editing) {homeMenu=false;selectedWidget=null;editing=false;drag.cancel()}
    var now by remember { mutableStateOf(Date()) }
    val density = LocalDensity.current.density
    val currentAction by rememberUpdatedState(onAction)
    LaunchedEffect(s.clockSeconds) { while (true) { now = Date(); delay(if(s.clockSeconds)1000 else 60000-System.currentTimeMillis()%60000) } }
    Box(Modifier.fillMaxSize().onGloballyPositioned {rootOrigin=it.boundsInRoot().topLeft}) {
    Column(Modifier.fillMaxSize()) {
        if(editing && selectedWidget==null) AssistChip(onClick={editing=false;selectedWidget=null},label={Text("پایان ویرایش خانه")},modifier=Modifier.padding(horizontal=14.dp))
        LazyColumn(Modifier.weight(1f).onGloballyPositioned {drag.homeBounds=it.boundsInRoot()}.testTag("home-surface")
            .pointerInput(s.homeTouchMenu) {detectTapGestures(onTap={if(s.homeTouchMenu)homeMenu=true},onLongPress={homeMenu=true})},contentPadding=PaddingValues(14.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            item("clock") {
                var horizontal by remember {mutableFloatStateOf(0f)}
                var distance by remember { mutableFloatStateOf(0f) }
                Column(Modifier.testTag("home-clock").fillMaxWidth().heightIn(min=100.dp).padding(end=18.dp)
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
                    .pointerInput(s.doubleTap,s.homeTouchMenu) {
                        detectTapGestures(onTap={if(s.homeTouchMenu)homeMenu=true},onDoubleTap=if(s.doubleTap=="none")null else ({currentAction(s.doubleTap)}),onLongPress={homeMenu=true})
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
            item("workspace:${workspace.page}") {HomeShortcuts(apps,s,workspace,editing && selectedWidget==null,surfaces,onChange,onOpen,onMenu,drag)}
            items(widgets.ids.filter {workspace.pageOf("widget:$it")==workspace.page},key={ it }) { id ->
                EditableWidget(id,widgets,workspace,selectedWidget==id,{selectedWidget=id;editing=true},{selectedWidget=null},surfaces)
            }
            item("empty-space") {
                Box(Modifier.fillMaxWidth().heightIn(min=160.dp).testTag("home-empty")
                    .semantics {onClick(label="بازکردن منوی خانه") {homeMenu=true;true}}
                    .pointerInput(s.homeTouchMenu) {detectTapGestures(onTap={if(s.homeTouchMenu)homeMenu=true},onLongPress={homeMenu=true})},contentAlignment=Alignment.Center) {
                    if(s.pinned.isEmpty() && widgets.ids.isEmpty())Text("برای منوی خانه، فضای خالی را لمس کنید یا نگه دارید.",color=Color(0xFFB9AFBE),style=MaterialTheme.typography.bodySmall)
                }
            }
        }
        if(workspace.pages>1 || editing) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
            repeat(workspace.pages) {index->FilterChip(selected=workspace.page==index,onClick={workspace.select(index)},label={Text("${index+1}")},modifier=Modifier.padding(horizontal=3.dp))}
            if(editing) {
                TextButton(enabled=workspace.pages<5,onClick=workspace::addPage){Text("+ صفحه")}
                TextButton(enabled=workspace.pages>1,onClick={removePage=true}){Text("− صفحه")}
            }
        }
        DockBar(apps,s,workspace,surfaces,onOpen,onMenu,editing=editing,onEditingChange={editing=it},drag=drag,
            onToHome=::transferToHome,onSettings={onAction("dockSettings")})
        if(editing) TextButton(enabled=workspace.folders.size<30,onClick={workspace.createFolder("پوشهٔ جدید")},modifier=Modifier.align(Alignment.CenterHorizontally)){Text("ساخت پوشه در این صفحه")}

    }
    drag.item?.let {item ->
        val app=apps.firstOrNull {it.component.flattenToString()==item.id}
        Surface(Modifier.absoluteOffset {IntOffset((drag.position.x-rootOrigin.x-28*density).roundToInt(),(drag.position.y-rootOrigin.y-28*density).roundToInt())}.size(56.dp),
            shape=RoundedCornerShape(14.dp),color=accentColor(s.palette).copy(alpha=.8f),shadowElevation=8.dp) {
            Box(contentAlignment=Alignment.Center) {
                if(app!=null)Image(app.icon.asImageBitmap(),item.label,Modifier.size(s.dock.iconSize.dp)) else Text("▦")
            }
        }
    }
    }
    if(transferError!=null)AlertDialog(onDismissRequest={transferError=null},title={Text("انتقال انجام نشد")},text={Text(transferError!!)},confirmButton={TextButton(onClick={transferError=null}){Text("متوجه شدم")}})
    if(homeMenu) ModalBottomSheet(onDismissRequest={homeMenu=false},containerColor=Color(0xFF1C202C)) {
        Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).verticalScroll(rememberScrollState())) {
            Text("FasaLauncher",style=MaterialTheme.typography.headlineSmall)
            Text("خانهٔ شخصی شما",style=MaterialTheme.typography.bodyMedium,color=Color(0xFFB6BECE))
            Spacer(Modifier.height(12.dp))
            val actions=listOf("برنامه‌ها" to {homeMenu=false;onApps()},"جستجو" to {homeMenu=false;onAction("search")},
                "افزودن ویجت" to {homeMenu=false;picker=true},"ویرایش خانه و صفحه‌ها" to {homeMenu=false;editing=true},
                "پس‌زمینه" to {homeMenu=false;onAction("wallpaper")},"انتخاب لانچر پیش‌فرض" to {homeMenu=false;onAction("default")},
                "تنظیمات" to {homeMenu=false;onAction("settings")})
            actions.forEach {(title,run)->TextButton(onClick=run,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(title,modifier=Modifier.fillMaxWidth())}}
            Spacer(Modifier.height(24.dp))
        }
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
