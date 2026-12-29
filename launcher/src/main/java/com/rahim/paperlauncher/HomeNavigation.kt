package com.rahim.paperlauncher

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlin.math.abs

/** Initial-pass navigation owns vertical intent before LazyColumn; held drags retain ownership. */
internal fun Modifier.homeNavigation(enabled:Boolean,eligible:(Offset)->Boolean,empty:(Offset)->Boolean,
    onSwipe:(Boolean)->Unit,onHold:()->Unit,onDouble:()->Unit):Modifier=composed {
    var origin by remember {mutableStateOf(Offset.Zero)}
    val accepts by rememberUpdatedState(eligible)
    val isEmpty by rememberUpdatedState(empty)
    val swipe by rememberUpdatedState(onSwipe)
    val hold by rememberUpdatedState(onHold)
    val double by rememberUpdatedState(onDouble)
    onGloballyPositioned {origin=it.positionInRoot()}.pointerInput(enabled) {
        if(enabled) {
            var lastTap=0L
            var lastPoint=Offset.Zero
            awaitEachGesture {
                val down=awaitFirstDown(false,PointerEventPass.Initial)
                val point=origin+down.position
                if(!accepts(point)) {lastTap=0;return@awaitEachGesture}
                val background=isEmpty(point)
                var vertical=false
                var canceled=false
                var released=false
                var distance=Offset.Zero
                val completed=withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while(!released && !canceled && !vertical) {
                        val event=awaitPointerEvent(PointerEventPass.Initial)
                        if(event.changes.any {it.id!=down.id && (it.pressed || it.previousPressed)}) {
                            canceled=true;lastTap=0
                        } else {
                            val change=event.changes.firstOrNull {it.id==down.id}
                            if(change==null || change.isConsumed) {canceled=true;lastTap=0}
                            else {
                                distance=change.position-down.position
                                if(!vertical && distance.getDistance()>viewConfiguration.touchSlop) {
                                    lastTap=0
                                    if(abs(distance.y)>abs(distance.x)*1.25f)vertical=true else canceled=true
                                }
                                if(vertical)change.consume()
                                if(!change.pressed)released=true
                            }
                        }
                    }
                    true
                }
                if(completed==null) {
                    lastTap=0
                    if(background) {hold();consumeTouchRemainder()}
                }
                if(vertical && !released && !canceled) {
                    // Owned swipes have no long-press deadline; finish or cancel at the stable root.
                    while(true) {
                        val event=awaitPointerEvent(PointerEventPass.Initial)
                        if(event.changes.any {it.id!=down.id && (it.pressed || it.previousPressed)}) {
                            canceled=true;consumeTouchRemainder();break
                        }
                        val change=event.changes.firstOrNull {it.id==down.id}
                        if(change==null || change.isConsumed) {canceled=true;break}
                        distance=change.position-down.position;change.consume()
                        if(!change.pressed) {released=true;break}
                    }
                }
                if(!canceled && released) {
                    if(vertical) {
                        if(abs(distance.y)>viewConfiguration.touchSlop*3)swipe(distance.y<0)
                    } else if(background) {
                        val time=down.uptimeMillis
                        if(lastTap>0 && time-lastTap in 40L..viewConfiguration.doubleTapTimeoutMillis &&
                            (point-lastPoint).getDistance()<viewConfiguration.touchSlop*3) {lastTap=0;double()}
                        else {lastTap=time;lastPoint=point}
                    }
                }
            }
        }
    }
}

/** Measured exclusions follow lazy-item disposal and never retain vanished widgets. */
internal fun Modifier.homeGestureExclusion(id:String,bounds:MutableMap<String,androidx.compose.ui.geometry.Rect>):Modifier=composed {
    DisposableEffect(id,bounds) {onDispose {bounds.remove(id)}}
    onGloballyPositioned {bounds[id]=androidx.compose.ui.geometry.Rect(it.positionInRoot(),androidx.compose.ui.geometry.Size(it.size.width.toFloat(),it.size.height.toFloat()))}
}
