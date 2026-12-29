package com.rahim.paperlauncher

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned

internal data class DockDragItem(val id:String,val fromDock:Boolean,val label:String)
internal class DockDragController {
    var item by mutableStateOf<DockDragItem?>(null); private set
    var position by mutableStateOf(Offset.Zero); private set
    var homeBounds=Rect.Zero
    var dockBounds=Rect.Zero
    val cells=mutableMapOf<String,Rect>()
    val homeCells=mutableMapOf<String,Rect>()
    var homeSlotItems:List<String> = emptyList()
    val homeSlots=mutableMapOf<Int,Rect>()
    var onDrop:(DockDragItem,Offset)->Unit = {_,_->}
    fun begin(payload:DockDragItem,point:Offset) {item=payload;position=point}
    fun move(delta:Offset) {position+=delta}
    fun cancel() {item=null}
    fun finish() {val payload=item ?: return;try {onDrop(payload,position)} finally {cancel()}}
}
internal fun Modifier.dockDraggable(controller:DockDragController?,item:DockDragItem,enabled:Boolean):Modifier = composed {
    var origin by remember {mutableStateOf(Offset.Zero)}
    this.onGloballyPositioned {origin=it.positionInRoot()}
        .pointerInput(controller,item,enabled) {
            if(controller!=null && enabled)detectDragGesturesAfterLongPress(
                onDragStart={controller.begin(item,origin+it)},onDrag={change,amount->change.consume();controller.move(amount)},
                onDragCancel=controller::cancel,onDragEnd=controller::finish)
        }
}
