package com.rahim.paperlauncher

import kotlin.math.*
import kotlin.random.Random

internal data class BoltBranch(val points:List<WeatherPoint>,val strength:Float)

/** Midpoint displacement with attached secondary/tertiary leaders, bounded to 19 paths. */
internal fun lightningGeometry(random:Random):List<BoltBranch> {
    fun channel(start:WeatherPoint,end:WeatherPoint,roughness:Float,levels:Int):List<WeatherPoint> {
        var points=listOf(start,end)
        var displacement=roughness
        repeat(levels) {
            val next=ArrayList<WeatherPoint>()
            points.zipWithNext().forEach {(a,b)->
                val dx=b.x-a.x;val dy=b.y-a.y;val length=hypot(dx,dy).coerceAtLeast(.001f)
                val offset=(random.nextFloat()-.5f)*displacement
                next+=a;next+=WeatherPoint(((a.x+b.x)/2-dy/length*offset).coerceIn(.015f,.985f),((a.y+b.y)/2+dx/length*offset).coerceIn(0f,.9f))
            }
            points=next+points.last();displacement*=.52f
        }
        return points
    }
    val top=WeatherPoint(.3f+random.nextFloat()*.4f,-.01f)
    val main=channel(top,WeatherPoint((top.x+(random.nextFloat()-.5f)*.45f).coerceIn(.12f,.88f),.65f+random.nextFloat()*.2f),.24f,6)
    val result=mutableListOf(BoltBranch(main,1f))
    repeat(6) {i->
        val index=9+i*8+random.nextInt(4)
        val root=main[index.coerceAtMost(main.lastIndex-1)]
        val sign=if(i%2==0)-1f else 1f
        val end=WeatherPoint((root.x+sign*(.12f+random.nextFloat()*.22f)).coerceIn(.02f,.98f),(root.y+.10f+random.nextFloat()*.18f).coerceAtMost(.94f))
        val branch=channel(root,end,.10f,4)
        result+=BoltBranch(branch,.40f+random.nextFloat()*.25f)
        repeat(2) {j->
            val origin=branch[5+j*5]
            result+=BoltBranch(channel(origin,WeatherPoint((origin.x+sign*(.04f+random.nextFloat()*.09f)).coerceIn(.01f,.99f),(origin.y+.045f+random.nextFloat()*.07f).coerceAtMost(.97f)),.035f,2),.16f+random.nextFloat()*.16f)
        }
    }
    return result
}
