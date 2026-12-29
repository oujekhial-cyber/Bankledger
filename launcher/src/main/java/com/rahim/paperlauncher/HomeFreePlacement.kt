package com.rahim.paperlauncher

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal data class HomePoint(val x:Float,val y:Float) {
    fun valid()=x.isFinite() && y.isFinite()
    fun clamped()=HomePoint(x.coerceIn(0f,1f),y.coerceIn(0f,1f))
}
internal object HomeFreePlacement {
    fun cardSize(viewport:Size,s:LauncherSettings,density:Float):Size {
        if(density<=0 || !density.isFinite() || viewport.width<=0 || viewport.height<=0)return Size.Zero
        val columns=s.columns.coerceIn(2,8)
        val width=((viewport.width/density-(columns+1)*s.gap)/columns).coerceAtLeast(48f).coerceAtMost(viewport.width/density)
        return Size(width*density,minOf(s.cardHeight*density,viewport.height))
    }
    fun point(topLeft:Offset,viewport:Rect,card:Size):HomePoint? {
        if(listOf(viewport.left,viewport.top,viewport.right,viewport.bottom,card.width,card.height).any {!it.isFinite()} || viewport.width<=0 || viewport.height<=0 || !topLeft.x.isFinite() || !topLeft.y.isFinite() || card.width<=0 || card.height<=0)return null
        val width=(viewport.width-card.width).coerceAtLeast(0f)
        val height=(viewport.height-card.height).coerceAtLeast(0f)
        return HomePoint(if(width>0)(topLeft.x-viewport.left)/width else 0f,if(height>0)(topLeft.y-viewport.top)/height else 0f).clamped()
    }
    fun offset(point:HomePoint,viewport:Size,card:Size)=Offset(point.x*(viewport.width-card.width).coerceAtLeast(0f),point.y*(viewport.height-card.height).coerceAtLeast(0f))
}

/** No full-surface pointer handler: empty areas continue to route to clock/widgets/background. */
@Composable
internal fun HomeFreeShortcuts(apps:List<AppEntry>,s:LauncherSettings,workspace:WorkspaceStore,page:Int,
    surfaces:MutableMap<String,RainSurface>,drag:DockDragController?,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,
    hiddenExternalId:String?=null) {
    val byId=remember(apps) {apps.associateBy {it.component.flattenToString()}}
    val folderMembers=workspace.folders.flatMap {it.members}.toSet()
    val ids=s.pinned.filter {it in s.homeGrid.freePositions && it !in s.hidden && it !in folderMembers && workspace.pageOf(it)==page}
    val density=LocalDensity.current.density
    SideEffect {drag?.homeFreeOrder=ids}
    DisposableEffect(drag) {onDispose {drag?.homeFreeOrder=emptyList()}}
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewport=Size(maxWidth.value*density,maxHeight.value*density)
        val card=HomeFreePlacement.cardSize(viewport,s,density)
        val cellWidth=card.width/density
        val height=card.height/density
        ids.forEach {id ->
            val app=byId[id]
            if(app!=null)key(id) {
            val position=HomeFreePlacement.offset(s.homeGrid.freePositions.getValue(id),viewport,card)
            DisposableEffect(id,drag) {onDispose {drag?.homeCells?.remove(id)}}
            Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset {IntOffset(position.x.roundToInt(),position.y.roundToInt())}
                .size(cellWidth.dp,height.dp).testTag("home-free:$id")
                .onGloballyPositioned {drag?.homeCells?.set(id,it.boundsInRoot())}
                .graphicsLayer {alpha=if(drag?.hiddenHomeId==id || hiddenExternalId==id)0f else 1f}) {
                AppCard(app,s.copy(cardHeight=height.roundToInt()),surfaces,onOpen,onMenu,home=true,
                    allowMenu=drag==null || s.homeLocked,accessibleMenu=drag!=null && !s.homeLocked)
            }
        }}
    }
}
