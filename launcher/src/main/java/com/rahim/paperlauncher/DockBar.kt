package com.rahim.paperlauncher

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DockBar(apps:List<AppEntry>,settings:LauncherSettings,workspace:WorkspaceStore,
    surfaces:MutableMap<String,RainSurface>,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,preview:Boolean=false,
    editing:Boolean=false,onEditingChange:(Boolean)->Unit={},drag:DockDragController?=null,
    onToHome:((String)->Unit)?=null,onSettings:()->Unit={},acceptExternalDrop:Boolean=false) {
    CompositionLocalProvider(LocalDockLanguage provides settings.dock.language,
        LocalLayoutDirection provides if(settings.dock.language=="en")LayoutDirection.Ltr else LayoutDirection.Rtl) {
        DockBarContent(apps,settings,workspace,surfaces,onOpen,onMenu,preview,editing,onEditingChange,drag,onToHome,onSettings,acceptExternalDrop)
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockBarContent(apps:List<AppEntry>,settings:LauncherSettings,workspace:WorkspaceStore,
    surfaces:MutableMap<String,RainSurface>,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,preview:Boolean,
    editing:Boolean,onEditingChange:(Boolean)->Unit,drag:DockDragController?,onToHome:((String)->Unit)?,onSettings:()->Unit,acceptExternalDrop:Boolean) {
    val config=settings.dock.validated()
    val renderedHeight=maxOf(config.cellHeight,config.iconSize+12+(if(config.showLabels)(16*LocalDensity.current.fontScale).roundToInt() else 0))
    val effectiveRows=minOf(config.rows,((LocalConfiguration.current.screenHeightDp*.4f)/(renderedHeight+config.gap)).toInt().coerceAtLeast(1))
    val byId=remember(apps) {apps.associateBy {it.component.flattenToString()}}
    val entries=workspace.dock.filter {id -> if(id.startsWith(DOCK_FOLDER_PREFIX)) workspace.dockFolders.any {it.key==id}
        else id !in settings.hidden && id in byId}
    var manager by remember {mutableStateOf(false)}
    var folderKey by rememberSaveable {mutableStateOf<String?>(null)}
    var collapsed by rememberSaveable {mutableStateOf(false)}
    var interaction by remember {mutableLongStateOf(0L)}
    var panelBounds by remember {mutableStateOf(Rect.Zero)}
    val scroll=rememberScrollState()
    val placementScope=rememberCoroutineScope()
    val placements=remember {mutableMapOf<String,DockPlacementState>()}
    LaunchedEffect(entries) {placements.keys.filterNot {it in entries}.forEach {placements.remove(it)?.job?.cancel()}}
    LaunchedEffect(scroll.isScrollInProgress) {if(scroll.isScrollInProgress)placements.values.forEach {it.job?.cancel();it.offset.snapTo(androidx.compose.ui.geometry.Offset.Zero)}}
    val density=LocalDensity.current.density
    val rtl=LocalLayoutDirection.current==LayoutDirection.Rtl
    val environment=rememberDockEnvironment()
    val policy=LocalLauncherMotion.current
    val duration=if(settings.animations && environment.motion)policy.duration(config.animationMs) else 0
    LaunchedEffect(duration,policy.settings.placement) {
        if(duration==0 || !policy.settings.placement)placements.values.forEach {it.job?.cancel();it.offset.snapTo(androidx.compose.ui.geometry.Offset.Zero)}
    }
    val dockDescription=dockText(if(preview)"پیش‌نمایش داک" else "داک برنامه‌ها")
    SideEffect {if(!preview && drag!=null)drag.onHold={item ->if(item.id.startsWith(DOCK_FOLDER_PREFIX))folderKey=item.id else byId[item.id]?.let(onMenu)}}
    val autoHide=config.autoHide && !preview && !environment.touchExploration
    LaunchedEffect(autoHide,config.hideSeconds,interaction,editing,manager,folderKey,drag?.item) {
        if(!autoHide || editing || manager || folderKey!=null || drag?.item!=null)collapsed=false
        else {delay(config.hideSeconds*1000L);collapsed=true}
    }
    DisposableEffect(drag) {onDispose {if(!preview)drag?.dockBounds=Rect.Zero}}
    val baseSurface="home:dock:base"
    DisposableEffect(baseSurface) {onDispose {surfaces.remove(baseSurface)}}
    LaunchedEffect(panelBounds,collapsed,config.background,config.enabled,entries.isEmpty()) {
        if(!collapsed && entries.isNotEmpty() && config.enabled && config.background!="none" && panelBounds.width>0f && panelBounds.height>0f)
            surfaces[baseSurface]=RainSurface(baseSurface,panelBounds.left/density,(panelBounds.bottom/density-3f).coerceAtLeast(panelBounds.top/density),panelBounds.right/density,panelBounds.bottom/density,0f)
        else surfaces.remove(baseSurface)
    }
    LaunchedEffect(drag?.item,rtl) {
        if(preview || drag==null)return@LaunchedEffect
        var previous=0L
        while(drag.item!=null) {
            val now=awaitTouchFrame()
            val dt=if(previous==0L)0f else ((now-previous)/1_000_000_000f).coerceIn(0f,.032f)
            previous=now
            val bounds=drag.dockBounds
            if(bounds.contains(drag.position)) {
                val delta=TouchScroll.delta(drag.position.x,bounds.left,bounds.right,32*density,540*density,dt)
                if(delta!=0f)scroll.scrollBy(delta*(if(rtl)-1 else 1))
            }
        }
    }
    SideEffect {if(!preview && (!config.enabled || collapsed || entries.isEmpty() && !editing && !acceptExternalDrop))drag?.dockBounds=Rect.Zero}
    if(!config.enabled || entries.isEmpty()) {
        if(preview) Text(dockText(if(!config.enabled)"داک مخفی است؛ میان‌برها محفوظ‌اند." else "داک هنوز میان‌بر قابل‌نمایش ندارد."),
            style=MaterialTheme.typography.bodySmall,modifier=Modifier.testTag("dock-preview-empty"))
        if(!preview && config.enabled && (editing || acceptExternalDrop))Box(Modifier.fillMaxWidth().height(72.dp).testTag("dock-empty-drop")
            .onGloballyPositioned {drag?.dockBounds=it.boundsInRoot()},contentAlignment=Alignment.Center) {
            if(acceptExternalDrop)Text(dockText(if(config.locked)"داک قفل است" else "داک خالی — آیکون را اینجا رها کنید"))
            else TextButton(onClick={manager=true}){Text(dockText("میان‌بر را اینجا رها کنید / مدیریت داک خالی"))}
        }
        if(manager)DockManager(apps,settings,workspace,editing,{onEditingChange(!editing)},onSettings,{folderKey=it},{manager=false})
        folderKey?.let {DockFolderDialog(it,apps,settings,workspace,onOpen,onToHome,{folderKey=null})}
        return
    }
    val presentation=settings.copy(showLabels=config.showLabels,iconSize=config.iconSize,cardHeight=renderedHeight,
        cardOpacity=config.opacity,corner=config.corner,gap=config.gap)
    Column(Modifier.fillMaxWidth().pointerInput(Unit) {
        awaitPointerEventScope {while(true) {
            val event=awaitPointerEvent(PointerEventPass.Initial)
            if(event.changes.any {it.changedToDownIgnoreConsumed()})interaction++
        }}
    },horizontalAlignment=Alignment.CenterHorizontally) {
        if(!preview)Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
            TextButton(modifier=Modifier.testTag("dock-manager"),onClick={manager=true;collapsed=false;interaction++}){Text(dockText("داک ⋯"))}
            if(autoHide)TextButton(modifier=Modifier.testTag("dock-visibility"),onClick={collapsed=!collapsed;interaction++}) {
                Text(dockText(if(collapsed)"نمایش داک" else "پنهان‌کردن داک"))
            }
            if(editing)TextButton(onClick={onEditingChange(false)}){Text(dockText("پایان جابه‌جایی"))}
        }
        AnimatedVisibility(visible=!collapsed,enter=fadeIn(tween(duration))+expandVertically(tween(duration)),
            exit=fadeOut(tween(duration))+shrinkVertically(tween(duration))) {
            BoxWithConstraints(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
                val visibleWidth=minOf(maxWidth*(config.widthPercent/100f),
                    (config.visibleColumns*config.cellWidth+(config.visibleColumns-1)*config.gap+28).dp)
                val viewport=DockViewport.resolve(visibleWidth.value,config.visibleColumns,config.cellWidth,config.gap)
                Box(Modifier.width(visibleWidth).clip(RoundedCornerShape(config.panelCorner.dp))
                    .onGloballyPositioned {panelBounds=it.boundsInRoot()}
                    .animateContentSize(tween(duration))) {
                    DockBackdrop(config,panelBounds,settings.reference,settings.homeDim)
                    Row(Modifier.fillMaxWidth().testTag(if(preview)"dock-preview" else "home-dock")
                        .semantics {contentDescription=dockDescription}
                        .onGloballyPositioned {if(!preview)drag?.dockBounds=it.boundsInRoot()}
                        .horizontalScroll(scroll).padding(horizontal=viewport.padding.dp,vertical=8.dp),
                        horizontalArrangement=Arrangement.spacedBy(viewport.gap.dp,Alignment.CenterHorizontally)) {
                        entries.chunked(effectiveRows).forEach {column ->
                            Column(verticalArrangement=Arrangement.spacedBy(config.gap.dp)) {
                                column.forEach {id -> key(id) {
                                    val folder=workspace.dockFolders.firstOrNull {it.key==id}
                                    val app=byId[id]
                                    val label=folder?.name ?: app?.label ?: ""
                                    DisposableEffect(id,drag) {onDispose {if(!preview)drag?.cells?.remove(id)}}
                                    val hovered=drag?.item!=null && drag.cells[id]?.contains(drag.position)==true
                                    Box(Modifier.width(viewport.cellWidth.dp)
                                        .dockPlacement(placements.getOrPut(id){DockPlacementState()},workspace.dock,if(policy.settings.placement)duration else 0,placementScope)
                                        .then(if(hovered)Modifier.border(2.dp,accentColor(settings.palette),RoundedCornerShape(config.corner.dp)) else Modifier)
                                        .onGloballyPositioned {if(!preview)drag?.cells?.set(id,it.boundsInRoot())}
                                        .graphicsLayer {alpha=if(drag?.hiddenDockId==id)0f else 1f}
                                        ) {
                                        if(folder!=null)DockFolderCard(folder,byId,presentation,surfaces,
                                            onClick={folderKey=id},onLongClick={folderKey=id},allowMenu=!editing && (preview || drag==null || config.locked))
                                        else if(app!=null)AppCard(app,presentation,surfaces,onOpen,onMenu,home=true,
                                            allowMenu=!editing && (preview || drag==null || config.locked),surfacePrefix="home:dock:",accessibleMenu=!preview && drag!=null && !config.locked && !editing)
                                    }
                                }}
                            }
                        }
                    }
                }
            }
        }
    }
    if(manager)DockManager(apps,settings,workspace,editing,{onEditingChange(!editing)},onSettings,{folderKey=it},{manager=false})
    folderKey?.let {DockFolderDialog(it,apps,settings,workspace,onOpen,onToHome,{folderKey=null})}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DockFolderCard(folder:DockFolder,byId:Map<String,AppEntry>,s:LauncherSettings,surfaces:MutableMap<String,RainSurface>,
    onClick:()->Unit,onLongClick:()->Unit,allowMenu:Boolean) {
    val accessibleName=dockText("پوشه")+" ${folder.name}, ${folder.members.size} "+dockText("برنامه")
    val surface="home:dock:"+folder.key
    val density=LocalDensity.current.density
    DisposableEffect(surface) {onDispose {surfaces.remove(surface)}}
    Column(Modifier.fillMaxWidth().height(s.cardHeight.dp).testTag("dock-folder:"+folder.id)
        .onGloballyPositioned {
            val b=it.boundsInRoot()
            if(b.width>0f && b.height>0f)surfaces[surface]=RainSurface(surface,b.left/density,b.top/density,b.right/density,b.bottom/density,s.corner.toFloat())
            else surfaces.remove(surface)
        }.background(accentColor(s.palette).copy(alpha=s.cardOpacity*.22f),RoundedCornerShape(s.corner.dp))
        .border(.5.dp,Color.White.copy(alpha=.25f),RoundedCornerShape(s.corner.dp))
        .combinedClickable(onClick=onClick,onLongClick=if(allowMenu)onLongClick else null)
        .semantics {contentDescription=accessibleName}.padding(6.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
        val icons=(if(folder.cover.isNotEmpty())listOf(folder.cover) else folder.members).filterNot {it in s.hidden}.mapNotNull {byId[it]}.take(4)
        if(icons.isEmpty())Text("▦",style=MaterialTheme.typography.titleLarge)
        else Row(horizontalArrangement=Arrangement.spacedBy(2.dp)) {
            icons.take(if(folder.cover.isNotEmpty())1 else 2).forEach {app ->
                Image(app.icon.asImageBitmap(),null,Modifier.size(if(folder.cover.isNotEmpty())s.iconSize.dp else minOf(22,s.iconSize).dp))
            }
        }
        if(s.showLabels)Text(folder.name,maxLines=1,style=MaterialTheme.typography.labelSmall)
    }
}
