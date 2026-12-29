package com.rahim.paperlauncher

import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.scrollBy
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
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(widgets: WidgetController, surfaces: MutableMap<String,RainSurface>, s:LauncherSettings,
    apps:List<AppEntry>,workspace:WorkspaceStore,onChange:(LauncherSettings)->Unit,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,onAction:(String)->Unit,onTransferPlan:(DockTransferPlan)->Boolean,onEditNote:(String?)->Unit={},onHomeEdit:((HomeEdit)->Boolean)?=null,smartPanel:@Composable (MutableMap<String,RainSurface>)->Unit={},externalDrag:DrawerDragController?=null,editSignal:Int=0,onApps: () -> Unit) {
    var homeMenu by remember {mutableStateOf(false)}
    var selectedWidget by remember {mutableStateOf<Int?>(null)}
    var picker by remember { mutableStateOf(false) }
    var removePage by remember {mutableStateOf(false)}
    var editing by remember { mutableStateOf(false) }
    LaunchedEffect(editSignal) {if(editSignal>0)editing=true}
    val drag=remember {DockDragController()}
    val gestureExclusions=remember {mutableMapOf<String,androidx.compose.ui.geometry.Rect>()}
    val surfaceOwners=remember {mutableMapOf<String,Any>()}
    val rtl=androidx.compose.ui.platform.LocalLayoutDirection.current==androidx.compose.ui.unit.LayoutDirection.Rtl
    val pageScrollStates=List(5) {rememberLazyListState()}
    val homeScroll=pageScrollStates[workspace.page]
    val pager=rememberPagerState(initialPage=workspace.page,pageCount={workspace.pages})
    val motion=LocalLauncherMotion.current
    val pageDuration=if(s.motion.homeTransition=="none")0 else motion.duration(300)
    var syncingPage by remember {mutableStateOf(false)}
    var pagerTouchAllowed by remember {mutableStateOf(true)}
    LaunchedEffect(workspace.page,workspace.pages) {
        val target=workspace.page.coerceIn(0,workspace.pages-1)
        if(target!=pager.settledPage || target!=pager.currentPage || kotlin.math.abs(pager.currentPageOffsetFraction)>.001f) {
            syncingPage=true
            try {
                if(pageDuration>0)pager.animateScrollToPage(target,animationSpec=tween(pageDuration)) else pager.scrollToPage(target)
            } finally {syncingPage=false}
        }
    }
    LaunchedEffect(pager) {
        var moved=false
        snapshotFlow {pager.isScrollInProgress}.collect {moving ->
            if(moving)moved=true
            else if(moved) {moved=false;if(!syncingPage)workspace.select(pager.settledPage)}
        }
    }
    LaunchedEffect(motion.active) {
        if(!motion.active)pager.scrollToPage(pager.settledPage)
    }
    LaunchedEffect(workspace.page) {selectedWidget=null}
    var rootOrigin by remember {mutableStateOf(Offset.Zero)}
    var transferError by remember {mutableStateOf<String?>(null)}
    fun applyTransfer(plan:DockTransferPlan?) {
        if(plan==null) {transferError="جای کافی وجود ندارد یا چیدمان قفل است؛ انتقال انجام نشد.";return}
        if(!onTransferPlan(plan))transferError="ثبت پایدار انتقال کامل نشد. برای بازیابی خودکار، لانچر را دوباره باز کنید؛ پشتیبان را نگه دارید."
    }
    val landingDensity=LocalDensity.current.density
    fun transferToHome(id:String) {
        val plan=DockTransfers.toHome(s,workspace.snapshot(),id,workspace.page)
        if(plan==null) {applyTransfer(null);return}
        if(drag.item?.id!=id || !drag.homeBounds.contains(drag.position)) {applyTransfer(plan);return}
        val size=HomeFreePlacement.cardSize(drag.homeBounds.size,s,landingDensity)
        val position=HomeDropPlacement.free(drag.homePreview()?.topLeft ?: drag.position,drag.homeBounds,size,s.gap*landingDensity,s.homeGrid.alignCards,
            drag.homeCells.filterKeys {it!=id}.values+drag.homeFolderCells.values)
        if(position==null) {transferError="خانه جای خالی برای کارت ندارد؛ انتقال انجام نشد.";return}
        val newFolder=plan.workspace.folders.firstOrNull {folder ->workspace.folders.none {it.id==folder.id}}
        val key=if(newFolder!=null)"home-folder:${newFolder.id}" else id
        applyTransfer(HomeEdits.plan(plan.settings,plan.workspace,HomeEdit.FreePlace(key,position)))
    }
    fun placeShortcut(id:String,slot:Int,ids:List<String>) {
        val edit=HomeEdit.Place(id,slot,ids)
        if(onHomeEdit!=null) {
            if(!onHomeEdit(edit))transferError="جابه‌جایی ثبت نشد؛ چیدمان تغییر نکرد."
        } else HomeEdits.plan(s,workspace.snapshot(),edit)?.let {onChange(it.settings)}
    }
    val hoverDensity=LocalDensity.current.density
    var requestedFolder by remember {mutableStateOf<String?>(null)}
    val hover=remember {HomeFolderHover()}
    fun hoverCandidate(point:Offset,source:String):String? = (drag.homeFreeOrder.asReversed()+drag.homeCells.keys).distinct().firstOrNull {
        it!=source && it in s.pinned && it !in s.hidden && workspace.pageOf(it)==workspace.page && drag.homeCells[it]?.contains(point)==true
    }
    LaunchedEffect(drag.item?.id,s.homeLocked,workspace.page) {
        hover.clear();drag.folderPreviewTarget=null
        val item=drag.item
        if(item!=null && !item.fromDock && !s.homeLocked && item.id in s.pinned)try {
            while(true) {
                awaitTouchFrame()
                hover.update(hoverCandidate(drag.position,item.id),drag.position,android.os.SystemClock.uptimeMillis(),12*hoverDensity)
                drag.folderPreviewTarget=hover.target.takeIf {hover.armed}
            }
        } finally {hover.clear();drag.folderPreviewTarget=null}
    }
    val displayDensity=LocalDensity.current.density
    SideEffect {
        drag.onDrop=drop@{item,point ->
            if(s.homeLocked && (!item.fromDock || !drag.dockBounds.contains(point)))return@drop
            if(!item.fromDock && drag.homeBounds.contains(point)) {
                val size=HomeFreePlacement.cardSize(drag.homeBounds.size,s,displayDensity)
                val target=hoverCandidate(point,item.id)
                hover.update(target,point,android.os.SystemClock.uptimeMillis(),12*displayDensity)
                val group=target?.takeIf {hover.armed}?.let {id ->drag.homeCells[id]?.let {bounds ->
                    HomeFreePlacement.point(bounds.topLeft,drag.homeBounds,size)?.let {position ->HomeEdit.Group(listOf(id,item.id),java.util.UUID.randomUUID().toString(),"پوشه",position)}
                }}
                val edit=group ?: drag.homePreview()?.let {rect ->
                    val occupied=drag.homeCells.filterKeys {it!=item.id}.values+drag.homeFolderCells.filterKeys {it!=item.id}.values
                    HomeDropPlacement.free(rect.topLeft,drag.homeBounds,size,s.gap*displayDensity,s.homeGrid.alignCards,occupied)?.let {HomeEdit.FreePlace(item.id,it)}
                }
                if(edit==null)transferError="جای خالی برای کارت وجود ندارد؛ جای قبلی حفظ شد."
                else {
                    val committed=if(onHomeEdit!=null)onHomeEdit(edit) else HomeEdits.plan(s,workspace.snapshot(),edit)?.let(onTransferPlan)==true
                    if(!committed)transferError="جابه‌جایی ثبت نشد؛ جای قبلی حفظ شد."
                    if(committed && group!=null)drag.folderCommitted=true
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
    SideEffect {
        externalDrag?.onWorkspaceDrop={item,point,preview ->
            val id=item.target.id
            if(apps.none {it.component.flattenToString()==id} || id in s.hidden)transferError="برنامه دیگر در دسترس نیست."
            else if(drag.dockBounds.contains(point)) {
                applyTransfer(DrawerDrops.plan(s,workspace.snapshot(),id,DrawerDestination.DOCK,workspace.page,apps.map {it.component.flattenToString()}.toSet()))
            } else if(drag.homeBounds.contains(point)) {
                val size=HomeFreePlacement.cardSize(drag.homeBounds.size,s,displayDensity)
                val free=HomeDropPlacement.free(preview?.topLeft ?: point,drag.homeBounds,size,s.gap*displayDensity,s.homeGrid.alignCards,drag.homeCells.filterKeys {it!=id}.values+drag.homeFolderCells.values)
                if(free!=null) {
                    val edit=HomeEdit.AddFree(id,workspace.page,free)
                    if(onHomeEdit!=null) {if(!onHomeEdit(edit))transferError="خانه قفل یا پر است؛ انتقال ثبت نشد."}
                    else applyTransfer(HomeEdits.plan(s,workspace.snapshot(),edit))
                } else transferError="خانه جای خالی برای کارت ندارد؛ انتقال انجام نشد."
            } else transferError="آیکون را داخل فضای خانه یا داک رها کنید."
        }
    }
    DisposableEffect(externalDrag) {onDispose {externalDrag?.onWorkspaceDrop=null}}
    val touchActive=LocalLauncherMotion.current.active
    LaunchedEffect(editing,s.dock.locked,s.homeLocked,touchActive,workspace.page) {
        drag.cancel()
        drag.homeFlight?.let {drag.clearHomeFlight(it.serial)}
        if(s.homeLocked) {selectedWidget=null;picker=false;removePage=false}
    }
    BackHandler(enabled=homeMenu || selectedWidget!=null || editing) {homeMenu=false;selectedWidget=null;editing=false;drag.cancel()}
    val density = LocalDensity.current.density
    val currentAction by rememberUpdatedState(onAction)
    LaunchedEffect(drag.item,touchActive) {
        var previous=0L
        while(touchActive && drag.item?.fromDock==false && drag.homeSource!=null && drag.item?.id !in s.homeGrid.freePositions) {
            val now=awaitTouchFrame()
            val dt=if(previous==0L)0f else ((now-previous)/1_000_000_000f).coerceIn(0f,.032f)
            previous=now
            val bounds=drag.homeBounds
            if(bounds.contains(drag.position)) {
                val delta=TouchScroll.delta(drag.position.y,bounds.top,bounds.bottom,40*density,600*density,dt)
                if(delta!=0f)homeScroll.scrollBy(delta)
            }
        }
    }
    fun excludedHomePoint(point:Offset):Boolean=if(drag.homeFreeOrder.any {drag.homeCells[it]?.contains(point)==true})false else gestureExclusions.values.any {it.contains(point)} || surfaces.any {(id,r) ->
        id.startsWith("home:folder:") && androidx.compose.ui.geometry.Rect(r.left*density,r.top*density,r.right*density,r.bottom*density).contains(point)
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned {rootOrigin=it.boundsInRoot().topLeft}
        .homePagerGate(::excludedHomePoint,{pagerTouchAllowed=it})
        .homeNavigation(touchActive && !editing && selectedWidget==null && !homeMenu && !picker && !pager.isScrollInProgress,
            eligible={point -> drag.homeBounds.contains(point) && !drag.dockBounds.contains(point) && !excludedHomePoint(point)},
            empty={point -> drag.homeCells.values.none {it.contains(point)}},
            onSwipe={up -> currentAction(if(up)s.swipeUp else s.swipeDown)},
            onHold={homeMenu=true},onDouble={currentAction(s.doubleTap)})
        .dockTouchArea(drag,s.dock.enabled && !s.dock.locked && touchActive,{id ->
            if(pager.isScrollInProgress || id !in workspace.dock)null else DockDragItem(id,true,workspace.dockFolders.firstOrNull {it.key==id}?.name ?: apps.firstOrNull {it.component.flattenToString()==id}?.label.orEmpty())
        },{drag.onHold(it)})
        .homeTouchArea(drag,!s.homeLocked && touchActive && selectedWidget==null,{id ->
            apps.firstOrNull {!pager.isScrollInProgress && it.component.flattenToString()==id && id in s.pinned && id !in s.hidden}
                ?.let {DockDragItem(id,false,it.label)}
        },{item ->if(!editing)apps.firstOrNull {it.component.flattenToString()==item.id}?.let(onMenu)},eligible={point -> !excludedHomePoint(point)})) {
    Column(Modifier.fillMaxSize()) {
        if(editing && selectedWidget==null) AssistChip(onClick={editing=false;selectedWidget=null},label={Text(if(s.homeLocked)"پایان ویرایش داک" else "پایان ویرایش خانه")},modifier=Modifier.padding(horizontal=14.dp))
        HorizontalPager(state=pager,modifier=Modifier.weight(1f).fillMaxWidth()
            .onGloballyPositioned {drag.homeBounds=it.boundsInRoot()}.testTag("home-pager"),
            userScrollEnabled=externalDrag?.transferring!=true && pagerTouchAllowed && touchActive && selectedWidget==null && !homeMenu && !picker,
            flingBehavior=PagerDefaults.flingBehavior(pager,snapAnimationSpec=tween(pageDuration)),key={it}) {page ->
            val current=page==pager.settledPage
            val pageDrag=if(current)drag else null
            HomePageSurfaces(page,kotlin.math.abs((pager.currentPage-page)+pager.currentPageOffsetFraction)<1f,surfaces,surfaceOwners) {pageSurfaces ->
            Box(Modifier.fillMaxSize().graphicsLayer {
                    val distance=(pager.currentPage-page)+pager.currentPageOffsetFraction
                    val effect=if(pageDuration>0)s.motion.homeTransition else "none"
                    alpha=HomePaging.opacity(effect,distance)
                    scaleX=HomePaging.scale(effect,distance);scaleY=scaleX
                    if(effect=="depth")translationX=distance*size.width*.12f*(if(rtl)-1f else 1f)
                }) {
            LazyColumn(state=pageScrollStates[page],modifier=Modifier.fillMaxSize()
                .testTag(if(current)"home-surface" else "home-surface-$page"),contentPadding=PaddingValues(14.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                item("clock-reserved-space") {Spacer(Modifier.height(if(s.showClock || s.showDate) s.clock.heightDp.dp else 0.dp))}
                if(s.smartPanel)item("smart-panel") {Box(Modifier.then(if(current)Modifier.homeGestureExclusion("smart:$page",gestureExclusions) else Modifier)) {smartPanel(pageSurfaces)}}
                item("workspace") {
                    HomeShortcuts(apps,s,workspace,editing && !s.homeLocked && selectedWidget==null && current,pageSurfaces,onChange,onOpen,onMenu,pageDrag,page,::placeShortcut,externalDrag?.item?.takeIf {externalDrag.transferring}?.target?.id,requestedFolder,{requestedFolder=null})
                }
                items(s.notes.items.filter {it.page.coerceAtMost(workspace.pages-1)==page},key={"note:"+it.id}) {note ->
                    Box(Modifier.then(if(current)Modifier.homeGestureExclusion("note:${note.id}",gestureExclusions) else Modifier)) {NoteWidget(note,s,pageSurfaces,{onEditNote(note.id)})}
                }
                items(widgets.ids.filter {workspace.pageOf("widget:$it")==page},key={it}) {id ->
                    Box(Modifier.then(if(current)Modifier.homeGestureExclusion("widget:$id",gestureExclusions) else Modifier)) {
                        EditableWidget(id,widgets,workspace,current && !s.homeLocked && selectedWidget==id,{if(current && !s.homeLocked){selectedWidget=id;editing=true}},{selectedWidget=null},pageSurfaces,locked=s.homeLocked || !current)
                    }
                }
                item("empty-space") {
                    Box(Modifier.fillMaxWidth().heightIn(min=160.dp).testTag(if(current)"home-empty" else "home-empty-$page")
                        .semantics {onClick(label="بازکردن منوی خانه") {homeMenu=true;true}},contentAlignment=Alignment.Center) {
                        if(s.pinned.isEmpty() && widgets.ids.isEmpty() && s.notes.items.isEmpty())Text("برای منوی خانه، فضای خالی را نگه دارید.",color=Color(0xFFB9AFBE),style=MaterialTheme.typography.bodySmall)
                    }
                }
            }
            ClockHomeWidget(s,page,workspace.pages,onChange,gestureExclusions,pageSurfaces)
            HomePositionedFolders(apps,s,workspace,page,pageDrag,pageSurfaces,{requestedFolder=it})
            HomeFreeShortcuts(apps,s,workspace,page,pageSurfaces,pageDrag,onOpen,onMenu,
                externalDrag?.item?.takeIf {externalDrag.transferring}?.target?.id,externalDrag?.transferring==true)
            }
            }
        }
        if(editing && !s.homeLocked) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center) {
            TextButton(enabled=workspace.pages<5 && !pager.isScrollInProgress,onClick=workspace::addPage){Text("+ صفحه")}
            TextButton(enabled=workspace.pages>1 && !pager.isScrollInProgress,onClick={removePage=true}){Text("− صفحه")}
        }
        if(editing && !s.homeLocked) TextButton(enabled=workspace.folders.size<30,onClick={workspace.createFolder("پوشهٔ جدید")},modifier=Modifier.align(Alignment.CenterHorizontally)){Text("ساخت پوشه در این صفحه")}
        if(workspace.pages>1)Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
            HomePageDots(pager,motion,{if(drag.item==null)workspace.select(it)})
        }
        DockBar(apps,s,workspace,surfaces,onOpen,onMenu,editing=editing,onEditingChange={editing=it},drag=drag,
            onToHome=::transferToHome,onSettings={onAction("dockSettings")},acceptExternalDrop=externalDrag?.transferring==true)

    }
    if(drag.folderPreviewTarget==null)HomeDragPreview(drag,apps,s,workspace,surfaces,rootOrigin)
    HomeFolderHoverPreview(drag.folderPreviewTarget,drag.item?.id,apps,drag,s,rootOrigin)
    drag.item?.takeIf {drag.homeSource==null}?.let {item ->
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
    if(homeMenu) HomeMenuDialog(onDismissRequest={homeMenu=false}) {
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
