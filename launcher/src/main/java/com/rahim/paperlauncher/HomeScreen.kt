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
    apps:List<AppEntry>,workspace:WorkspaceStore,onChange:(LauncherSettings)->Unit,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,onAction:(String)->Unit,onTransferPlan:(DockTransferPlan)->Boolean,onEditNote:(String?)->Unit={},onHomeEdit:((HomeEdit)->Boolean)?=null,smartPanel:@Composable ()->Unit={},onApps: () -> Unit) {
    var homeMenu by remember {mutableStateOf(false)}
    var selectedWidget by remember {mutableStateOf<Int?>(null)}
    var picker by remember { mutableStateOf(false) }
    var removePage by remember {mutableStateOf(false)}
    var editing by remember { mutableStateOf(false) }
    val drag=remember {DockDragController()}
    var rootOrigin by remember {mutableStateOf(Offset.Zero)}
    var transferError by remember {mutableStateOf<String?>(null)}
    fun applyTransfer(plan:DockTransferPlan?) {
        if(plan==null) {transferError="جای کافی وجود ندارد یا چیدمان قفل است؛ انتقال انجام نشد.";return}
        if(!onTransferPlan(plan))transferError="ثبت پایدار انتقال کامل نشد. برای بازیابی خودکار، لانچر را دوباره باز کنید؛ پشتیبان را نگه دارید."
    }
    fun transferToHome(id:String) {applyTransfer(DockTransfers.toHome(s,workspace.snapshot(),id,workspace.page))}
    fun placeShortcut(id:String,slot:Int,ids:List<String>) {
        val edit=HomeEdit.Place(id,slot,ids)
        if(onHomeEdit!=null) {
            if(!onHomeEdit(edit))transferError="جابه‌جایی ثبت نشد؛ چیدمان تغییر نکرد."
        } else HomeEdits.plan(s,workspace.snapshot(),edit)?.let {onChange(it.settings)}
    }
    SideEffect {
        drag.onDrop=drop@{item,point ->
            if(s.homeLocked && (!item.fromDock || !drag.dockBounds.contains(point)))return@drop
            if(!item.fromDock && drag.homeBounds.contains(point)) {
                if(s.homeGrid.enabled) {
                    val slot=drag.homeSlots.entries.firstOrNull {it.value.contains(point)}?.key
                    if(slot!=null)placeShortcut(item.id,slot,drag.homeSlotItems)
                    return@drop
                }
                val target=drag.homeCells.entries.firstOrNull {it.value.contains(point)}?.key
                if(target!=null && target!=item.id && target in s.pinned && item.id in s.pinned) {
                    val pins=s.pinned.toMutableList()
                    java.util.Collections.swap(pins,pins.indexOf(item.id),pins.indexOf(target));onChange(s.copy(pinned=pins))
                }
            } else if(!s.dock.locked) {
                if(drag.dockBounds.contains(point)) {
                    val target=drag.cells.entries.firstOrNull {it.value.contains(point)}?.key
                    if(!item.fromDock)applyTransfer(DockTransfers.toDock(s,workspace.snapshot(),item.id,target))
                    else if(target!=null && target.startsWith(DOCK_FOLDER_PREFIX) && target!=item.id && !item.id.startsWith(DOCK_FOLDER_PREFIX)) {
                        workspace.addToDockFolder(target,item.id)
                        if(workspace.dockFolders.firstOrNull {it.key==target}?.members?.contains(item.id)!=true)transferError="پوشه پر است؛ انتقال انجام نشد."
                    } else workspace.insertInDock(item.id,workspace.dock.indexOf(target).takeIf {it>=0} ?: workspace.dock.size)
                } else if(item.fromDock && drag.homeBounds.contains(point))transferToHome(item.id)
            }
        }
    }
    val touchActive=LocalLauncherMotion.current.active
    LaunchedEffect(editing,s.dock.locked,s.homeLocked,touchActive) {
        if(!editing || s.dock.locked || s.homeLocked || !touchActive)drag.cancel()
        if(s.homeLocked) {selectedWidget=null;picker=false;removePage=false}
    }
    BackHandler(enabled=homeMenu || selectedWidget!=null || editing) {homeMenu=false;selectedWidget=null;editing=false;drag.cancel()}
    val density = LocalDensity.current.density
    val currentAction by rememberUpdatedState(onAction)
    Box(Modifier.fillMaxSize().onGloballyPositioned {rootOrigin=it.boundsInRoot().topLeft}
        .dockTouchArea(drag,s.dock.enabled && !s.dock.locked && touchActive,{id ->
            if(id !in workspace.dock)null else DockDragItem(id,true,workspace.dockFolders.firstOrNull {it.key==id}?.name ?: apps.firstOrNull {it.component.flattenToString()==id}?.label.orEmpty())
        },{drag.onHold(it)})) {
    Column(Modifier.fillMaxSize()) {
        if(editing && selectedWidget==null) AssistChip(onClick={editing=false;selectedWidget=null},label={Text(if(s.homeLocked)"پایان ویرایش داک" else "پایان ویرایش خانه")},modifier=Modifier.padding(horizontal=14.dp))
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
                    ClockWidget(s)
                }
            }
            if(s.smartPanel)item("smart-panel") {smartPanel()}
            item("workspace") {LauncherScene(workspace.page) {page ->
                HomeShortcuts(apps,s,workspace,editing && !s.homeLocked && selectedWidget==null && page==workspace.page,surfaces,onChange,onOpen,onMenu,if(page==workspace.page)drag else null,page,::placeShortcut)
            }}
            items(s.notes.items.filter {it.page.coerceAtMost(workspace.pages-1)==workspace.page},key={"note:"+it.id}) {note ->
                NoteWidget(note,s,surfaces,{onEditNote(note.id)})
            }
            items(widgets.ids.filter {workspace.pageOf("widget:$it")==workspace.page},key={ it }) { id ->
                EditableWidget(id,widgets,workspace,!s.homeLocked && selectedWidget==id,{if(!s.homeLocked){selectedWidget=id;editing=true}},{selectedWidget=null},surfaces,locked=s.homeLocked)
            }
            item("empty-space") {
                Box(Modifier.fillMaxWidth().heightIn(min=160.dp).testTag("home-empty")
                    .semantics {onClick(label="بازکردن منوی خانه") {homeMenu=true;true}}
                    .pointerInput(s.homeTouchMenu) {detectTapGestures(onTap={if(s.homeTouchMenu)homeMenu=true},onLongPress={homeMenu=true})},contentAlignment=Alignment.Center) {
                    if(s.pinned.isEmpty() && widgets.ids.isEmpty() && s.notes.items.isEmpty())Text("برای منوی خانه، فضای خالی را لمس کنید یا نگه دارید.",color=Color(0xFFB9AFBE),style=MaterialTheme.typography.bodySmall)
                }
            }
        }
        if(workspace.pages>1 || editing) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
            repeat(workspace.pages) {index->FilterChip(selected=workspace.page==index,onClick={workspace.select(index)},label={Text("${index+1}")},modifier=Modifier.padding(horizontal=3.dp))}
            if(editing && !s.homeLocked) {
                TextButton(enabled=workspace.pages<5,onClick=workspace::addPage){Text("+ صفحه")}
                TextButton(enabled=workspace.pages>1,onClick={removePage=true}){Text("− صفحه")}
            }
        }
        if(editing && !s.homeLocked) TextButton(enabled=workspace.folders.size<30,onClick={workspace.createFolder("پوشهٔ جدید")},modifier=Modifier.align(Alignment.CenterHorizontally)){Text("ساخت پوشه در این صفحه")}
        DockBar(apps,s,workspace,surfaces,onOpen,onMenu,editing=editing,onEditingChange={editing=it},drag=drag,
            onToHome=::transferToHome,onSettings={onAction("dockSettings")})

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
            TextButton(onClick={homeMenu=false;onAction("manageHome")},modifier=Modifier.testTag("home-manage")){Text("مدیریت گروهی خانه")}
            TextButton(enabled=!s.homeLocked && s.notes.items.size<20,onClick={homeMenu=false;onEditNote(null)},modifier=Modifier.testTag("home-add-note")){Text("افزودن یادداشت")}
            TextButton(onClick={onChange(s.copy(homeLocked=!s.homeLocked));homeMenu=false},modifier=Modifier.testTag("home-lock")){Text(if(s.homeLocked)"بازکردن قفل چیدمان خانه" else "قفل چیدمان خانه")}
            actions.forEach {(title,run)->TextButton(enabled=!s.homeLocked || title !in listOf("افزودن ویجت","ویرایش خانه و صفحه‌ها"),onClick=run,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(title,modifier=Modifier.fillMaxWidth())}}
            Spacer(Modifier.height(24.dp))
        }
    }
    if(removePage) AlertDialog(onDismissRequest={removePage=false},title={Text("حذف آخرین صفحه؟")},text={Text("میان‌برها، پوشه‌ها و ویجت‌های آن به صفحهٔ قبلی منتقل می‌شوند؛ حذف نمی‌شوند.")},
        confirmButton={TextButton(onClick={if(onHomeEdit!=null) {if(!onHomeEdit(HomeEdit.RemoveLastPage))transferError="حذف صفحه انجام نشد"} else applyTransfer(HomeEdits.plan(s,workspace.snapshot(),HomeEdit.RemoveLastPage));removePage=false}){Text("انتقال و حذف صفحه")}},dismissButton={TextButton(onClick={removePage=false}){Text("انصراف")}})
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
