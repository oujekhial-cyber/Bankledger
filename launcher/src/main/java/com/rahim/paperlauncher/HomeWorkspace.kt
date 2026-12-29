package com.rahim.paperlauncher

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HomeShortcuts(apps:List<AppEntry>,settings:LauncherSettings,workspace:WorkspaceStore,editing:Boolean,
    surfaces:MutableMap<String,RainSurface>,onChange:(LauncherSettings)->Unit,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,drag:DockDragController?=null,page:Int=workspace.page,onGridPlace:((String,Int,List<String>)->Unit)?=null,hiddenExternalId:String?=null,openRequested:String?=null,onRequestedHandled:()->Unit={}) {
    val s=settings.cardPresentation()
    var openFolder by remember {mutableStateOf<String?>(null)}
    LaunchedEffect(openRequested) {if(openRequested!=null) {openFolder=openRequested;onRequestedHandled()}}
    val appMap=remember(apps){apps.associateBy {it.component.flattenToString()}}
    val memberIds=workspace.folders.flatMap {it.members}.toSet()
    val pinned=s.pinned.filter {it !in memberIds && workspace.pageOf(it)==page && it in appMap}
    val folders=workspace.folders.filter {it.page==page && "home-folder:${it.id}" !in s.homeGrid.freePositions}
    val placements=rememberHomePlacements(pinned)
    val placementScope=rememberCoroutineScope()
    val motion=LocalLauncherMotion.current
    val placementDuration=motion.duration(220,motion.settings.placement)
    val density=LocalDensity.current.density
    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides if(s.reference) androidx.compose.ui.unit.LayoutDirection.Ltr else androidx.compose.ui.platform.LocalLayoutDirection.current) {
    Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.CenterStart) {
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(s.gap.dp)) {
        if(folders.isNotEmpty()) folders.chunked(s.columns).forEach {row->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(s.gap.dp)) {
                val empty=s.columns-row.size
                if(s.reference && empty>0) Spacer(Modifier.weight(empty/2f))
                row.forEach {folder->
                    val key="home:folder:${folder.id}"
                    DisposableEffect(key){onDispose{surfaces.remove(key);drag?.homeFolderCells?.remove("home-folder:${folder.id}")}}
                    Column(Modifier.weight(1f).height(s.cardHeight.dp).onGloballyPositioned {c->
                        drag?.homeFolderCells?.set("home-folder:${folder.id}",c.boundsInRoot());val p=c.positionInRoot();surfaces[key]=RainSurface(key,p.x/density,p.y/density,(p.x+c.size.width)/density,(p.y+c.size.height)/density,s.corner.toFloat())
                    }.dockDraggable(drag,DockDragItem("home-folder:"+folder.id,false,folder.name),editing && !s.homeLocked && !s.dock.locked)
                        .background(accentColor(s.palette).copy(alpha=.22f),RoundedCornerShape(s.corner.dp))
                        .combinedClickable(onClick={openFolder=folder.id},onLongClick=if(editing)null else ({openFolder=folder.id})).padding(6.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                        Row(horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                            folder.members.filter {it in s.pinned}.mapNotNull {appMap[it]}.take(3).forEach {app->Image(app.icon.asImageBitmap(),null,Modifier.size(22.dp))}
                        }
                        Text(folder.name,maxLines=1,color=Color.White,style=MaterialTheme.typography.labelSmall)
                    }
                }
                if(s.reference && empty>0) Spacer(Modifier.weight(empty/2f))
                if(!s.reference) repeat(empty){Spacer(Modifier.weight(1f))}
            }
        }
        if(s.homeGrid.enabled) {
            HomeShortcutGrid(pinned,appMap,s,editing,surfaces,drag,onChange,onOpen,onMenu,if(onGridPlace==null)null else ({id,slot -> onGridPlace(id,slot,pinned)}),hiddenExternalId)
        } else pinned.chunked(s.columns).forEachIndexed {rowIndex,row->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(s.gap.dp)) {
                val empty=s.columns-row.size
                if(s.reference && empty>0) Spacer(Modifier.weight(empty/2f))
                row.forEachIndexed {column,id->
                    val free=id in s.homeGrid.freePositions
                    DisposableEffect(id,drag,free) {onDispose {if(!free)drag?.homeCells?.remove(id)}}
                    var dx by remember(id){mutableFloatStateOf(0f)}
                    var dy by remember(id){mutableFloatStateOf(0f)}
                    var width by remember(id){mutableFloatStateOf(1f)}
                    Box(Modifier.weight(1f).zIndex(if(dx!=0f || dy!=0f)1f else 0f)
                        .onGloballyPositioned {width=it.size.width.toFloat()+s.gap*density;if(id !in s.homeGrid.freePositions)drag?.homeCells?.set(id,it.boundsInRoot())}
                        .graphicsLayer {translationX=dx;translationY=dy}
                        .pointerInput(id,editing,pinned,s.columns) {
                            if(editing && drag==null) detectDragGesturesAfterLongPress(onDrag={change,drag->change.consume();dx+=drag.x;dy+=drag.y},onDragCancel={dx=0f;dy=0f},onDragEnd={
                                val targetColumn=(column+(dx/width).roundToInt()).coerceIn(0,s.columns-1)
                                val targetRow=(rowIndex+(dy/((s.cardHeight+s.gap)*density)).roundToInt()).coerceIn(0,(pinned.size-1)/s.columns)
                                val target=pinned[(targetRow*s.columns+targetColumn).coerceAtMost(pinned.lastIndex)]
                                val all=s.pinned.toMutableList();java.util.Collections.swap(all,all.indexOf(id),all.indexOf(target));onChange(settings.copy(pinned=all))
                                dx=0f;dy=0f
                            })
                        }) {
                        Box(Modifier.fillMaxWidth()
                            .dockPlacement(placements.state(id),pinned,placementDuration,placementScope)
                            .graphicsLayer {alpha=if(drag?.hiddenHomeId==id || drag?.folderPreviewTarget==id || hiddenExternalId==id)0f else 1f}) {
                            if(id in s.homeGrid.freePositions)Spacer(Modifier.height(s.cardHeight.dp))
                            else AppCard(appMap.getValue(id),s,surfaces,onOpen,onMenu,home=true,
                                allowMenu=!editing && (drag==null || s.homeLocked),accessibleMenu=drag!=null && !s.homeLocked)
                        }
                    }
                }
                if(s.reference && empty>0) Spacer(Modifier.weight(empty/2f))
                if(!s.reference) repeat(empty){Spacer(Modifier.weight(1f))}
            }
        }
        if(editing && pinned.isNotEmpty())Text("میان‌بر را نگه دارید و بکشید؛ با تراز روشن، هنگام رهاکردن به قاب کامل کارت‌ها می‌چسبد. نگه‌داشتن و رهاکردن بدون حرکت، گزینه‌ها را باز می‌کند.",style=MaterialTheme.typography.bodySmall)
    }
    }
    }
    workspace.folders.firstOrNull {it.id==openFolder}?.let {folder->
        var name by remember(folder.id){mutableStateOf(folder.name)}
        var deleting by remember(folder.id){mutableStateOf(false)}
        AlertDialog(onDismissRequest={openFolder=null},title={Text(folder.name)},text={
            Column(Modifier.launcherFolderEntry(folder.id).heightIn(max=440.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(value=name,onValueChange={name=it.take(30)},label={Text("نام پوشه")},singleLine=true)
                TextButton(enabled=!s.homeLocked,onClick={workspace.renameFolder(folder.id,name)}){Text("ذخیرهٔ نام")}
                val members=folder.members.filter {it in s.pinned}.mapNotNull {appMap[it]}
                if(members.isEmpty())Text("برای افزودن برنامه، روی برنامهٔ دلخواه نگه دارید و این پوشه را انتخاب کنید.")
                members.forEach {app->
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        TextButton(onClick={openFolder=null;onOpen(app)},modifier=Modifier.weight(1f)) {
                            Image(app.icon.asImageBitmap(),null,Modifier.size(32.dp));Spacer(Modifier.width(8.dp));Text(app.label)
                        }
                        TextButton(enabled=!s.homeLocked,onClick={workspace.removeFromFolder(app.component.flattenToString())}){Text("بیرون")}
                    }
                }
                Text("انتقال پوشه به صفحه")
                Row {repeat(workspace.pages){page->TextButton(enabled=!s.homeLocked,onClick={workspace.moveFolder(folder.id,page);openFolder=null}){Text("${page+1}")}}}
                TextButton(enabled=!s.homeLocked,onClick={deleting=true}){Text("حذف پوشه و حفظ میان‌برها")}
                if(deleting && !s.homeLocked)TextButton(onClick={workspace.deleteFolder(folder.id);openFolder=null}){Text("تأیید حذف پوشه")}
            }
        },confirmButton={TextButton(onClick={openFolder=null}){Text("بستن")}})
    }
}
