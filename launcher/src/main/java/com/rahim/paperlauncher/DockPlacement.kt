package com.rahim.paperlauncher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Shared across column regrouping. Scroll changes update coordinates but never start placement animations. */
internal class DockPlacementState {
    val offset=Animatable(Offset.Zero,Offset.VectorConverter)
    var position:Offset?=null
    var order:List<String>?=null
    var job:Job?=null
}
@Composable
internal fun Modifier.dockPlacement(state:DockPlacementState,order:List<String>,duration:Int,scope:CoroutineScope):Modifier =
    this.onPlaced {coordinates ->
        val target=coordinates.positionInRoot()
        val previous=state.position
        if(state.order!=order && previous!=null) {
            val delta=previous-target
            state.job?.cancel()
            state.job=scope.launch {
                if(duration>0 && delta.getDistance()>1f) {
                    state.offset.snapTo(state.offset.value+delta)
                    state.offset.animateTo(Offset.Zero,tween(duration))
                } else state.offset.snapTo(Offset.Zero)
            }
        }
        state.position=target;state.order=order
    }.absoluteOffset {IntOffset(state.offset.value.x.roundToInt(),state.offset.value.y.roundToInt())}
