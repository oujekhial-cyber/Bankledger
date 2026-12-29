package com.rahim.paperlauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal enum class DrawerTargetKind { APP,FOLDER,MEMBER,EXTRACT,HOME,DOCK }
internal data class DrawerTarget(val kind:DrawerTargetKind,val id:String)
internal data class DrawerDragItem(val target:DrawerTarget,val label:String)
internal class DrawerDragController {
    var item by mutableStateOf<DrawerDragItem?>(null);private set
    var position by mutableStateOf(Offset.Zero);private set
    var viewport by mutableStateOf(Rect.Zero)
    val targets=mutableStateMapOf<DrawerTarget,Rect>()
    var onDrop:(DrawerDragItem,DrawerTarget)->Unit={_,_->}
    var onHold:(DrawerDragItem)->Unit={}
    private var start=Offset.Zero
    var travel=0f;private set
    fun targetAt(point:Offset):DrawerTarget?=targets.entries.firstOrNull {it.value.width>0f && it.value.height>0f && it.value.contains(point)}?.key
    fun begin(item:DrawerDragItem,point:Offset) {this.item=item;position=point;start=point;travel=0f}
    fun moveTo(point:Offset) {position=point;travel=maxOf(travel,(point-start).getDistance())}
    fun cancel() {item=null}
    fun finish(stationary:Boolean=false) {
        val payload=item ?: return
        val target=targetAt(position)
        try {if(stationary)onHold(payload) else if(target!=null)onDrop(payload,target)} finally {cancel()}
    }
}
internal fun Modifier.drawerTarget(controller:DrawerDragController,target:DrawerTarget):Modifier=composed {
    DisposableEffect(controller,target) {onDispose {controller.targets.remove(target)}}
    onGloballyPositioned {controller.targets[target]=it.boundsInRoot()}
}
/** Own the gesture at the viewport, not a lazy cell: edge scrolling may dispose the source cell. */
internal fun Modifier.drawerDragArea(controller:DrawerDragController,enabled:Boolean,payload:(DrawerTarget)->DrawerDragItem?):Modifier=composed {
    var origin by remember {mutableStateOf(Offset.Zero)}
    val currentPayload by rememberUpdatedState(payload)
    onGloballyPositioned {origin=it.positionInRoot()}.pointerInput(controller,enabled) {
        if(enabled)awaitEachGesture {
            val down=awaitFirstDown(requireUnconsumed=false)
            val held=awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
            val point=origin+held.position
            val item=controller.targetAt(point)?.let(currentPayload) ?: return@awaitEachGesture
            controller.begin(item,point)
            try {
                while(true) {
                    // Consume BEFORE the nested LazyColumn's scrollable sees vertical moves.
                    // A Main-pass detector on an ancestor loses upward/downward drags to it.
                    val event=awaitPointerEvent(PointerEventPass.Initial)
                    val change=event.changes.firstOrNull {it.id==held.id} ?: break
                    if(event.changes.count {it.pressed}>1) {
                        var canceled=event
                        while(true) {
                            canceled.changes.forEach {it.consume()}
                            if(canceled.changes.none {it.pressed})break
                            canceled=awaitPointerEvent(PointerEventPass.Initial)
                        }
                        break
                    }
                    if(change.isConsumed)break
                    controller.moveTo(origin+change.position)
                    change.consume()
                    if(!change.pressed) {controller.finish(controller.travel<viewConfiguration.touchSlop);break}
                }
            } finally {controller.cancel()}
        }
    }
}
internal fun Modifier.drawerDragFeedback(controller:DrawerDragController,target:DrawerTarget,enabled:Boolean):Modifier=composed {
    val hovered by remember(controller,target,enabled) {derivedStateOf {enabled && controller.item!=null && controller.targetAt(controller.position)==target && controller.item?.target!=target}}
    if(hovered)border(2.dp,MaterialTheme.colorScheme.primary,RoundedCornerShape(12.dp)) else this
}

@Composable
internal fun DrawerDragLifecycle(controller:DrawerDragController,enabled:Boolean,state:LazyListState) {
    val density=LocalDensity.current.density
    LaunchedEffect(enabled) {if(!enabled)controller.cancel()}
    DisposableEffect(controller) {onDispose {controller.cancel();controller.targets.clear();controller.viewport=Rect.Zero}}
    LaunchedEffect(controller.item!=null,enabled,density,state) {
        var previous=0L
        while(enabled && controller.item!=null) {
            val now=awaitTouchFrame()
            val dt=if(previous==0L)0f else ((now-previous)/1_000_000_000f).coerceIn(0f,.032f)
            previous=now
            val bounds=controller.viewport
            val point=controller.position
            if(bounds.contains(point)) {
                val delta=TouchScroll.delta(point.y,bounds.top,bounds.bottom,40*density,600*density,dt)
                if(delta!=0f)state.scrollBy(delta)
            }
        }
    }
}

/** Absolute offset is deliberate: pointer coordinates remain physical in RTL as well as LTR. */
@Composable
internal fun BoxScope.DrawerDragGhost(controller:DrawerDragController,origin:Offset,apps:Map<String,AppEntry>) {
    val payload=controller.item ?: return
    val density=LocalDensity.current.density
    val app=apps[payload.target.id]
    Surface(Modifier.absoluteOffset {IntOffset((controller.position.x-origin.x-32*density).roundToInt(),(controller.position.y-origin.y-28*density).roundToInt())}
        .width(100.dp).height(64.dp).testTag("drawer-drag-ghost"),shape=RoundedCornerShape(12.dp),shadowElevation=8.dp) {
        Column(Modifier.padding(4.dp)) {
            if(app!=null)Image(app.icon.asImageBitmap(),null,Modifier.size(28.dp))
            Text(payload.label,maxLines=1,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
        }
    }
}
