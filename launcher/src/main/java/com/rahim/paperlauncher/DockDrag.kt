package com.rahim.paperlauncher

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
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
    var onHold:(DockDragItem)->Unit = {}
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

/** Direct Dock gesture owner stays alive while source cells/placement offsets change. */
internal fun Modifier.dockTouchArea(controller:DockDragController?,enabled:Boolean,payload:(String)->DockDragItem?,onHold:(DockDragItem)->Unit):Modifier=composed {
    var origin by remember {mutableStateOf(Offset.Zero)}
    val currentPayload by rememberUpdatedState(payload)
    val currentHold by rememberUpdatedState(onHold)
    onGloballyPositioned {origin=it.positionInRoot()}.pointerInput(controller,enabled) {
        if(enabled && controller!=null)awaitEachGesture {
            val down=awaitFirstDown(requireUnconsumed=false)
            val original=origin+down.position
            if(!controller.dockBounds.contains(original) || controller.cells.values.none {it.contains(original)})return@awaitEachGesture
            val held=awaitSingleTouchHold(down) ?: return@awaitEachGesture
            val start=origin+held.position
            val id=controller.cells.entries.firstOrNull {it.value.contains(start)}?.key ?: return@awaitEachGesture
            val item=currentPayload(id) ?: return@awaitEachGesture
            var travel=0f
            controller.begin(item,start)
            try {
                while(true) {
                    val event=awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    val change=event.changes.firstOrNull {it.id==held.id} ?: break
                    if(event.changes.any {it.id!=held.id && (it.pressed || it.previousPressed)}) {
                        consumeTouchRemainder()
                        break
                    }
                    if(change.isConsumed)break
                    val point=origin+change.position
                    travel=maxOf(travel,(point-start).getDistance())
                    controller.move(point-controller.position)
                    change.consume()
                    if(!change.pressed) {
                        if(travel<viewConfiguration.touchSlop) {controller.cancel();currentHold(item)} else controller.finish()
                        break
                    }
                }
            } finally {controller.cancel()}
        }
    }
}
