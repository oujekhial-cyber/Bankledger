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
internal data class HomeDragFlight(val serial:Int,val item:DockDragItem,val from:Rect,val original:Rect)
internal class DockDragController {
    var item by mutableStateOf<DockDragItem?>(null)
        private set
    var position by mutableStateOf(Offset.Zero)
        private set
    var homeBounds=Rect.Zero
    var dockBounds=Rect.Zero
    val cells=mutableMapOf<String,Rect>()
    val homeCells=mutableMapOf<String,Rect>()
    val homeFolderCells=mutableMapOf<String,Rect>()
    var folderCommitted=false
    var folderPreviewTarget by mutableStateOf<String?>(null)
    var homeFreeOrder:List<String> = emptyList()
    var homeSlotItems:List<String> = emptyList()
    val homeSlots=mutableMapOf<Int,Rect>()
    var homeFlight by mutableStateOf<HomeDragFlight?>(null)
        private set
    var homeSource:Rect?=null
        private set
    private var homeGrab=Offset.Zero
    private var flightSerial=0
    val hiddenHomeId:String? get()=item?.takeIf {!it.fromDock && homeSource!=null}?.id ?: homeFlight?.item?.id
    val hiddenDockId:String? get()=item?.takeIf {it.fromDock && homeSource!=null}?.id ?: homeFlight?.item?.id
    fun homePreview():Rect?=homeSource?.let {Rect(position-homeGrab,it.size)}
    fun clearHomeFlight(serial:Int) {if(homeFlight?.serial==serial)homeFlight=null}
    var onDrop:(DockDragItem,Offset)->Unit = {_,_->}
    var onHold:(DockDragItem)->Unit = {}
    fun begin(payload:DockDragItem,point:Offset) {
        homeFlight=null;folderPreviewTarget=null;folderCommitted=false;item=payload;position=point
        homeSource=if(payload.fromDock)cells[payload.id] else homeCells[payload.id] ?: homeFolderCells[payload.id]
        homeGrab=homeSource?.let {point-it.topLeft} ?: Offset.Zero
    }
    fun move(delta:Offset) {position+=delta}
    fun cancel() {
        val payload=item;val source=homeSource;val from=homePreview()
        if(!folderCommitted && payload!=null && source!=null && from!=null)homeFlight=HomeDragFlight(++flightSerial,payload,from,source)
        item=null;homeSource=null;folderPreviewTarget=null
    }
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


/** Own Home pin gestures above the lazy workspace and its floating preview. */
internal fun Modifier.homeTouchArea(controller:DockDragController,enabled:Boolean,payload:(String)->DockDragItem?,onHold:(DockDragItem)->Unit,eligible:(Offset)->Boolean={true}):Modifier=composed {
    var origin by remember {mutableStateOf(Offset.Zero)}
    val currentPayload by rememberUpdatedState(payload)
    val currentHold by rememberUpdatedState(onHold)
    val accepts by rememberUpdatedState(eligible)
    onGloballyPositioned {origin=it.positionInRoot()}.pointerInput(controller,enabled) {
        if(enabled)awaitEachGesture {
            val down=awaitFirstDown(requireUnconsumed=false)
            val point=origin+down.position
            if(!controller.homeBounds.contains(point) || !accepts(point))return@awaitEachGesture
            val id=controller.homeFreeOrder.asReversed().firstOrNull {controller.homeCells[it]?.contains(point)==true}
                ?: controller.homeCells.entries.firstOrNull {it.value.contains(point)}?.key ?: return@awaitEachGesture
            val item=currentPayload(id) ?: return@awaitEachGesture
            val held=awaitSingleTouchHold(down) ?: return@awaitEachGesture
            val start=origin+held.position
            var travel=0f
            controller.begin(item,start)
            try {
                while(true) {
                    val event=awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    val change=event.changes.firstOrNull {it.id==held.id} ?: break
                    if(event.changes.any {it.id!=held.id && (it.pressed || it.previousPressed)}) {
                        controller.cancel();consumeTouchRemainder();break
                    }
                    if(change.isConsumed)break
                    val position=origin+change.position
                    travel=maxOf(travel,(position-start).getDistance())
                    controller.move(position-controller.position);change.consume()
                    if(!change.pressed) {
                        if(travel<viewConfiguration.touchSlop) {controller.cancel();currentHold(item)} else controller.finish()
                        break
                    }
                }
            } finally {controller.cancel()}
        }
    }
}
