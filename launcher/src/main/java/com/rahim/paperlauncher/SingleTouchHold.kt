package com.rahim.paperlauncher

import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.isOutOfBounds

/** Reject an additional pointer throughout recognition, not only after the long-press timeout. */
internal suspend fun AwaitPointerEventScope.awaitSingleTouchHold(down:PointerInputChange):PointerInputChange? {
    var latest=down
    var multiple=false
    val completed=withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        var canceled=false
        while(!canceled) {
            val event=awaitPointerEvent(PointerEventPass.Main)
            if(event.changes.any {it.id!=down.id && (it.pressed || it.previousPressed)}) {
                multiple=true;canceled=true
            } else {
                val change=event.changes.firstOrNull {it.id==down.id}
                if(change==null || !change.pressed || change.isConsumed || change.isOutOfBounds(size,extendedTouchPadding))canceled=true
                else {
                    latest=change
                    val final=awaitPointerEvent(PointerEventPass.Final)
                    if(final.changes.any {it.isConsumed})canceled=true
                }
            }
        }
        true
    }
    if(multiple || currentEvent.changes.any {it.id!=down.id && (it.pressed || it.previousPressed)}) {
        consumeTouchRemainder()
        return null
    }
    return if(completed==null && latest.pressed)latest else null
}

internal suspend fun AwaitPointerEventScope.consumeTouchRemainder() {
    var event=currentEvent
    while(true) {
        event.changes.forEach {it.consume()}
        if(event.changes.none {it.pressed})return
        event=awaitPointerEvent(PointerEventPass.Initial)
    }
}
