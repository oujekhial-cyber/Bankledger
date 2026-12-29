package com.rahim.paperlauncher

import kotlin.math.abs
import kotlin.math.sqrt

internal data class SurfaceHit(val t:Float,val x:Float,val y:Float,val nx:Float,val ny:Float)

/** Earliest ENTRY along the whole motion segment into the actual rounded rectangle.
 * Tests straight sides and quarter circles, not just the top edge or the bounding box.
 */
internal fun RainSurface.intersect(x0:Float,y0:Float,x1:Float,y1:Float):SurfaceHit? {
    val dx=x1-x0;val dy=y1-y0
    val length2=dx*dx+dy*dy
    if(length2<1e-10f)return null
    val r=minOf(radius,(right-left)/2,(bottom-top)/2).coerceAtLeast(0f)
    var closest:SurfaceHit?=null
    fun accept(t:Float,nx:Float,ny:Float) {
        if(t < -.00001f || t>1.00001f || dx*nx+dy*ny>=-1e-6f)return
        val time=t.coerceIn(0f,1f)
        if(closest==null || time<closest!!.t)closest=SurfaceHit(time,x0+dx*time,y0+dy*time,nx,ny)
    }
    if(abs(dy)>1e-6f) {
        val topTime=(top-y0)/dy;val topX=x0+dx*topTime
        if(topX in (left+r)..(right-r))accept(topTime,0f,-1f)
        val bottomTime=(bottom-y0)/dy;val bottomX=x0+dx*bottomTime
        if(bottomX in (left+r)..(right-r))accept(bottomTime,0f,1f)
    }
    if(abs(dx)>1e-6f) {
        val leftTime=(left-x0)/dx;val leftY=y0+dy*leftTime
        if(leftY in (top+r)..(bottom-r))accept(leftTime,-1f,0f)
        val rightTime=(right-x0)/dx;val rightY=y0+dy*rightTime
        if(rightY in (top+r)..(bottom-r))accept(rightTime,1f,0f)
    }
    if(r>0) {
        fun corner(cx:Float,cy:Float,sx:Float,sy:Float) {
            val ox=x0-cx;val oy=y0-cy
            val b=2*(ox*dx+oy*dy);val c=ox*ox+oy*oy-r*r
            val discriminant=b*b-4*length2*c
            if(discriminant<0)return
            // The smaller root is the circle-entry root; the other is an exit.
            val t=(-b-sqrt(discriminant))/(2*length2)
            if(t < -.00001f || t>1.00001f)return
            val x=x0+dx*t;val y=y0+dy*t
            if((x-cx)*sx>=-.0001f && (y-cy)*sy>=-.0001f)accept(t,(x-cx)/r,(y-cy)/r)
        }
        corner(left+r,top+r,-1f,-1f);corner(right-r,top+r,1f,-1f)
        corner(left+r,bottom-r,-1f,1f);corner(right-r,bottom-r,1f,1f)
    }
    return closest
}
