package com.rahim.paperlauncher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Hit-testing stays in measured, unanimated root coordinates. */
internal object HomeTouchTarget {
    fun nearest(point:Offset,cells:Map<String,Rect>):String? {
        if(!point.x.isFinite() || !point.y.isFinite())return null
        val candidates=cells.entries.filter {it.value.width>0 && it.value.height>0 &&
            listOf(it.value.left,it.value.top,it.value.right,it.value.bottom).all {v->v.isFinite()}}
        if(candidates.isEmpty())return null
        val area=Rect(candidates.minOf {it.value.left},candidates.minOf {it.value.top},
            candidates.maxOf {it.value.right},candidates.maxOf {it.value.bottom})
        if(!area.contains(point))return null
        return candidates.minByOrNull {(_,r) ->
            val dx=(r.left-point.x).coerceAtLeast(0f)+(point.x-r.right).coerceAtLeast(0f)
            val dy=(r.top-point.y).coerceAtLeast(0f)+(point.y-r.bottom).coerceAtLeast(0f)
            dx*dx+dy*dy
        }?.key
    }
}

/** Retain animation state by component, even when Row/slot regrouping disposes its old composition. */
internal class HomePlacements {
    val states=mutableMapOf<String,DockPlacementState>()
    fun state(id:String)=states.getOrPut(id) {DockPlacementState()}
    fun close() {states.values.forEach {it.job?.cancel()};states.clear()}
}
@Composable
internal fun rememberHomePlacements(ids:List<String>):HomePlacements {
    val placements=remember {HomePlacements()}
    val policy=LocalLauncherMotion.current
    val duration=policy.duration(220,policy.settings.placement)
    LaunchedEffect(ids,duration) {
        placements.states.keys.filterNot {it in ids}.forEach {placements.states.remove(it)?.job?.cancel()}
        if(duration==0)placements.states.values.forEach {it.job?.cancel();it.offset.snapTo(Offset.Zero)}
    }
    DisposableEffect(placements) {onDispose {placements.close()}}
    return placements
}

/** Full Home card follows the grab point immediately; only its post-release landing is interpolated. */
@Composable
internal fun BoxScope.HomeDragPreview(controller:DockDragController,apps:List<AppEntry>,s:LauncherSettings,workspace:WorkspaceStore,
    surfaces:MutableMap<String,RainSurface>,rootOrigin:Offset) {
    val active=controller.item?.takeIf {controller.homeSource!=null}
    val flight=controller.homeFlight
    val item=active ?: flight?.item ?: return
    val app=apps.firstOrNull {it.component.flattenToString()==item.id}
    val folder=workspace.dockFolders.firstOrNull {it.key==item.id}
    val homeFolder=workspace.folders.firstOrNull {"home-folder:${it.id}"==item.id}
    if(app==null && folder==null && homeFolder==null)return
    val dock=s.dock.validated()
    val presentation=if(item.fromDock)s.copy(showLabels=dock.showLabels,iconSize=dock.iconSize,
        cardHeight=maxOf(dock.cellHeight,dock.iconSize+12+(if(dock.showLabels)(16*LocalDensity.current.fontScale).roundToInt() else 0)),
        cardOpacity=dock.opacity,corner=dock.corner,gap=dock.gap) else s.cardPresentation()
    val density=LocalDensity.current.density
    val policy=LocalLauncherMotion.current
    val duration=policy.duration(220,policy.settings.placement)
    val offset=remember(flight?.serial) {Animatable(flight?.from?.topLeft ?: Offset.Zero,Offset.VectorConverter)}
    val extent=remember(flight?.serial) {Animatable(Offset(flight?.from?.width ?: 0f,flight?.from?.height ?: 0f),Offset.VectorConverter)}
    LaunchedEffect(flight?.serial,duration,s.homeLocked,dock.locked,policy.active) {
        val landing=flight ?: return@LaunchedEffect
        if(!policy.active || (if(item.fromDock)dock.locked else s.homeLocked) || (item.id !in s.pinned && item.id !in workspace.dock && homeFolder==null)) {
            controller.clearHomeFlight(landing.serial);return@LaunchedEffect
        }
        // Let the committed workspace place its destination. No delay or speculative storage writes.
        withFrameNanos { }
        withFrameNanos { }
        val target=controller.cells[item.id]?.takeIf {item.id in workspace.dock} ?: controller.homeCells[item.id] ?: controller.homeFolderCells[item.id] ?: landing.original
        if(duration>0)coroutineScope {
            launch {offset.animateTo(target.topLeft,tween(duration))}
            launch {extent.animateTo(Offset(target.width,target.height),tween(duration))}
        } else {offset.snapTo(target.topLeft);extent.snapTo(Offset(target.width,target.height))}
        controller.clearHomeFlight(landing.serial)
    }
    val bounds=if(active!=null)controller.homePreview() else flight?.from
    if(bounds==null)return
    val privateSurfaces=remember {mutableMapOf<String,RainSurface>()}
    val surface=(if(item.fromDock)"home:dock:" else "home:")+item.id
    DisposableEffect(item.id) {
        onDispose {
            val target=if(item.id in workspace.dock)controller.cells[item.id] else controller.homeCells[item.id]
            surfaces.remove(surface)
            val destination=(if(item.id in workspace.dock)"home:dock:" else "home:")+item.id
            if(target!=null)surfaces[destination]=RainSurface(destination,target.left/density,target.top/density,target.right/density,target.bottom/density,presentation.corner.toFloat())
        }
    }
    Box(Modifier.align(androidx.compose.ui.AbsoluteAlignment.TopLeft).absoluteOffset {
        val position=if(active!=null)controller.homePreview()?.topLeft ?: bounds.topLeft else offset.value
        IntOffset((position.x-rootOrigin.x).roundToInt(),(position.y-rootOrigin.y).roundToInt())
    }.size(((if(active!=null)bounds.width else extent.value.x)/density).dp,
        ((if(active!=null)bounds.height else extent.value.y)/density).dp)
        .onGloballyPositioned {c ->
            val r=c.boundsInRoot()
            surfaces[surface]=RainSurface(surface,r.left/density,r.top/density,r.right/density,r.bottom/density,presentation.corner.toFloat())
        }.testTag("home-drag-preview").clearAndSetSemantics { }) {
        CompositionLocalProvider(LocalDockLanguage provides dock.language,
            androidx.compose.ui.platform.LocalLayoutDirection provides if(item.fromDock && dock.language=="en")androidx.compose.ui.unit.LayoutDirection.Ltr else androidx.compose.ui.platform.LocalLayoutDirection.current) {
            val frame=presentation.copy(cardHeight=((if(active!=null)bounds.height else extent.value.y)/density).roundToInt().coerceAtLeast(1))
            if(folder!=null)DockFolderCard(folder,apps.associateBy {it.component.flattenToString()},frame,privateSurfaces,{},{},false)
            else if(homeFolder!=null)FolderMiniatures(homeFolder.members.mapNotNull {id->apps.firstOrNull {it.component.flattenToString()==id}},frame,Modifier.fillMaxSize())
            else if(app!=null)AppCard(app,frame,privateSurfaces,{},{},home=true,allowMenu=false,surfacePrefix=if(item.fromDock)"home:dock:" else "home:")
        }
    }
}
