package com.rahim.paperlauncher

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

internal object HomeDropPlacement {
    fun free(topLeft:Offset,viewport:Rect,card:Size,gap:Float,align:Boolean,occupied:Collection<Rect>):HomePoint? {
        val requested=HomeFreePlacement.alignedPoint(topLeft,viewport,card,gap,align) ?: return null
        fun clear(point:HomePoint):Boolean {
            val r=Rect(HomeFreePlacement.offset(point,viewport.size,card)+viewport.topLeft,card)
            return occupied.none {it.width>0 && it.height>0 && r.left<it.right-.5f && r.right>it.left+.5f && r.top<it.bottom-.5f && r.bottom>it.top+.5f}
        }
        if(clear(requested))return requested
        val (xs,ys)=HomeFreePlacement.anchors(viewport.size,card,gap)
        return ys.flatMap {y->xs.mapNotNull {x->HomeFreePlacement.point(Offset(x,y)+viewport.topLeft,viewport,card)}}
            .filter(::clear).minByOrNull {(HomeFreePlacement.offset(it,viewport.size,card)+viewport.topLeft-topLeft).getDistanceSquared()}
    }
}

/** Reversible dwell: no persistence; leaving the target or moving significantly restarts the timer. */
internal class HomeFolderHover(private val dwellMillis:Long=550) {
    var target:String?=null;private set
    var armed:Boolean=false;private set
    private var since=0L
    private var anchor=Offset.Zero
    fun update(id:String?,point:Offset,time:Long,tolerance:Float) {
        if(id==null) {clear();return}
        if(id!=target || (point-anchor).getDistance()>tolerance) {target=id;anchor=point;since=time;armed=false}
        else armed=time-since>=dwellMillis
    }
    fun clear() {target=null;armed=false;since=0L}
}
