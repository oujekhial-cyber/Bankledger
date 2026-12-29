package com.rahim.paperlauncher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
internal fun FolderMiniatures(apps:List<AppEntry>,s:LauncherSettings,modifier:Modifier=Modifier) {
    Row(modifier.background(accentColor(s.palette).copy(alpha=.36f),RoundedCornerShape(14.dp)).padding(6.dp),
        horizontalArrangement=Arrangement.spacedBy(4.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically) {
        apps.take(3).forEach {app ->Image(app.icon.asImageBitmap(),app.label,Modifier.size((s.iconSize*.62f).dp))}
    }
}

@Composable
internal fun HomePositionedFolders(apps:List<AppEntry>,s:LauncherSettings,workspace:WorkspaceStore,page:Int,
    drag:DockDragController?,surfaces:MutableMap<String,RainSurface>,onOpen:(String)->Unit) {
    val density=LocalDensity.current.density
    val byId=apps.associateBy {it.component.flattenToString()}
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewport=androidx.compose.ui.geometry.Size(maxWidth.value*density,maxHeight.value*density)
        val card=HomeFreePlacement.cardSize(viewport,s,density)
        workspace.folders.filter {it.page==page && "home-folder:${it.id}" in s.homeGrid.freePositions}.forEach {folder ->key(folder.id) {
            val key="home-folder:${folder.id}";val surface="home:folder:${folder.id}"
            val position=HomeFreePlacement.offset(s.homeGrid.freePositions.getValue(key),viewport,card)
            DisposableEffect(key,drag) {onDispose {drag?.homeFolderCells?.remove(key);surfaces.remove(surface)}}
            Column(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset {IntOffset(position.x.roundToInt(),position.y.roundToInt())}
                .size((card.width/density).dp,(card.height/density).dp).testTag(key)
                .onGloballyPositioned {val b=it.boundsInRoot();drag?.homeFolderCells?.set(key,b);surfaces[surface]=RainSurface(surface,b.left/density,b.top/density,b.right/density,b.bottom/density,14f)}
                .graphicsLayer {alpha=if(drag?.hiddenHomeId==key)0f else 1f}
                .clickable {onOpen(folder.id)}.dockDraggable(drag,DockDragItem(key,false,folder.name),!s.homeLocked),horizontalAlignment=Alignment.CenterHorizontally) {
                FolderMiniatures(folder.members.mapNotNull {byId[it]},s,Modifier.fillMaxWidth().weight(1f))
                Text(folder.name,color=accentColor(s.palette),style=MaterialTheme.typography.labelSmall,maxLines=1)
            }
        }}
    }
}

@Composable
internal fun HomeFolderHoverPreview(target:String?,source:String?,apps:List<AppEntry>,drag:DockDragController,s:LauncherSettings,origin:Offset) {
    val bounds=target?.let {drag.homeCells[it]} ?: return
    val members=listOfNotNull(apps.firstOrNull {it.component.flattenToString()==target},apps.firstOrNull {it.component.flattenToString()==source})
    val density=LocalDensity.current.density
    FolderMiniatures(members,s,Modifier.absoluteOffset {IntOffset((bounds.left-origin.x).roundToInt(),(bounds.top-origin.y).roundToInt())}
        .size((bounds.width/density).dp,(bounds.height/density).dp).testTag("home-folder-hover"))
}
