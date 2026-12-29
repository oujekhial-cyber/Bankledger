package com.rahim.paperlauncher

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Optional shortcut grid; folders/widgets retain their existing independent containers. */
@Composable
internal fun HomeShortcutGrid(ids:List<String>,apps:Map<String,AppEntry>,s:LauncherSettings,editing:Boolean,
    surfaces:MutableMap<String,RainSurface>,drag:DockDragController?,onChange:(LauncherSettings)->Unit,
    onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,onPlace:((String,Int)->Unit)?=null) {
    val grid=s.homeGrid.validated()
    val positions=HomeGrid.resolve(ids,grid.positions)
    val bySlot=positions.entries.associate {it.value to it.key}
    var choosing by remember {mutableStateOf<Int?>(null)}
    SideEffect {drag?.homeSlotItems=ids}
    DisposableEffect(drag) {onDispose {drag?.homeSlots?.clear();drag?.homeSlotItems=emptyList()}}
    BoxWithConstraints {
    val columns=minOf(grid.columns,((maxWidth.value+s.gap)/(48+s.gap)).toInt().coerceAtLeast(1))
    val last=(positions.values.maxOrNull() ?: -1)+1
    val count=maxOf(grid.rows*columns,last+if(editing)columns else 0).coerceAtMost(192)
    Column(verticalArrangement=Arrangement.spacedBy(s.gap.dp)) {
        (0 until count).chunked(columns).forEach {row ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(s.gap.dp)) {
                row.forEach {slot ->
                    val id=bySlot[slot]
                    key(slot) {
                        DisposableEffect(slot,drag) {onDispose {drag?.homeSlots?.remove(slot)}}
                        Box(Modifier.weight(1f).height(s.cardHeight.dp).testTag("home-grid-slot-$slot")
                            .onGloballyPositioned {drag?.homeSlots?.set(slot,it.boundsInRoot())}) {
                            if(id!=null) {
                                Box(Modifier.fillMaxSize().launcherPlacementEntry(id to slot).dockDraggable(drag,DockDragItem(id,false,apps.getValue(id).label),editing && !s.homeLocked)) {
                                    AppCard(apps.getValue(id),s,surfaces,onOpen,onMenu,home=true,allowMenu=!editing)
                                }
                            } else if(editing && !s.homeLocked) {
                                OutlinedButton(onClick={choosing=slot},modifier=Modifier.fillMaxSize().testTag("home-grid-pick-$slot"),contentPadding=PaddingValues(0.dp)) {Text("${slot+1} +")}
                            }
                        }
                    }
                }
                repeat(columns-row.size) {Spacer(Modifier.weight(1f))}
            }
        }
    }
    }
    choosing?.let {slot ->
        AlertDialog(onDismissRequest={choosing=null},title={Text("انتقال به خانهٔ ${slot+1}")},text={
            androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max=360.dp)) {
                items(ids.size) {index -> val id=ids[index]
                    TextButton(modifier=Modifier.testTag("home-grid-choice-$index"),enabled=!s.homeLocked,onClick={
                        if(onPlace!=null)onPlace(id,slot) else HomeGrid.move(grid,ids,id,slot,s.homeLocked)?.let {onChange(s.copy(homeGrid=it))};choosing=null
                    }) {Text(apps.getValue(id).label)}
                }
            }
        },confirmButton={TextButton(onClick={choosing=null}){Text("بستن")}})
    }
}
