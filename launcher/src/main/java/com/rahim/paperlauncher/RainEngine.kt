package com.rahim.paperlauncher

import kotlin.math.*
import kotlin.random.Random

internal data class RainSurface(val id:String,val left:Float,val top:Float,val right:Float,val bottom:Float,val radius:Float) {
    fun edge(x:Float):Float {
        val r=minOf(radius,(right-left)/2,(bottom-top)/2).coerceAtLeast(0f)
        val d=when {x<left+r -> left+r-x;x>right-r -> x-(right-r);else->0f}
        return top+r-sqrt(max(0f,r*r-d*d))
    }
    fun bottomEdge(x:Float):Float=bottom-(edge(x)-top)
}
internal data class RainDrop(var x:Float,var y:Float,var vx:Float,var vy:Float,val radius:Float,
    val runoff:Boolean=false,var age:Float=0f,val depth:Float=.7f)
internal data class Splash(var x:Float,var y:Float,var vx:Float,var vy:Float,val radius:Float,var life:Float,val duration:Float,
    val surface:String?=null)
internal data class Bead(val surface:String,var x:Float,var y:Float,var radius:Float,var life:Float=9f,
    var velocity:Float=0f,var hanging:Float=0f,val phase:Float=0f,var age:Float=0f,var trailDistance:Float=0f,var trailX:Float=x,var trailY:Float=y,var exitNx:Float=0f,var exitNy:Float=1f)
internal data class WaterImpact(val surface:String,val u:Float,val v:Float,val energy:Float,val phase:Float,
    var age:Float=0f,val duration:Float=.38f,val normalX:Float=0f,val normalY:Float=-1f)
internal data class WetTrail(val surface:String,val x1:Float,val y1:Float,val x2:Float,val y2:Float,val radius:Float,
    var life:Float=1.8f,val duration:Float=1.8f)

/** Shared, bounded screen-space water simulation; no prerecorded effects or API-33-only code. */
internal class RainEngine(seed:Int=7) {
    private val random=Random(seed)
    val drops=mutableListOf<RainDrop>()
    val splashes=mutableListOf<Splash>()
    val beads=mutableListOf<Bead>()
    val contacts=mutableListOf<WaterImpact>()
    val trails=mutableListOf<WetTrail>()
    val wetEdges=mutableMapOf<String,Float>()
    val impactsBySurface=mutableMapOf<String,Int>()
    var impacts=0;private set
    private var spawn=0f
    private var elapsed=0f
    private val localFlux=mutableMapOf<String,Float>()
    private fun range(low:Float,high:Float)=low+random.nextFloat()*(high-low)
    fun clear() {
        drops.clear();splashes.clear();beads.clear();contacts.clear();trails.clear();wetEdges.clear()
        localFlux.clear();impactsBySurface.clear();spawn=0f;elapsed=0f
    }
    private fun deposit(s:RainSurface,x:Float,y:Float,radius:Float) {
        val u=((x-s.left)/(s.right-s.left)).coerceIn(.015f,.985f)
        val v=((y-s.top)/(s.bottom-s.top)).coerceIn(0f,.98f)
        val nearby=beads.filter {it.surface==s.id}.minByOrNull {hypot((it.x-u)*(s.right-s.left),(it.y-v)*(s.bottom-s.top))}
        if(nearby!=null && hypot((nearby.x-u)*(s.right-s.left),(nearby.y-v)*(s.bottom-s.top))<nearby.radius+radius+1.6f) {
            val old=nearby.radius*nearby.radius;val added=radius*radius
            nearby.x=(nearby.x*old+u*added)/(old+added)
            nearby.y=(nearby.y*old+v*added)/(old+added)
            nearby.radius=sqrt(old+added*.7f).coerceAtMost(3.5f)
            nearby.life=max(nearby.life,7f);nearby.age=0f
        } else if(beads.size<180 && beads.count {it.surface==s.id}<18) {
            beads+=Bead(s.id,u,v,radius.coerceIn(.4f,2.3f),range(6f,11f),phase=range(0f,6.28f))
        }
    }
    fun step(seconds:Float,width:Float,height:Float,surfaces:List<RainSurface>,intensity:Float,speed:Float,slant:Float=0f,
        dropScale:Float=1.15f,splashStrength:Float=1.25f,flowX:Float=0f,flowY:Float=1f) {
        if(width<=0 || height<=0)return
        val dt=seconds.coerceIn(0f,1f/30f)
        val rate=intensity.coerceIn(0f,1f);val wind=slant.coerceIn(-.4f,.4f)
        val gx=if(flowX.isFinite())flowX.coerceIn(-1f,1f) else 0f
        val gy=if(flowY.isFinite())flowY.coerceIn(-1f,1f) else 1f
        val gravity=sqrt(gx*gx+gy*gy).coerceAtMost(1f)
        val tilted=gx!=0f || gy!=1f
        val size=dropScale.coerceIn(.7f,1.8f);val splashPower=splashStrength.coerceIn(0f,2f)
        elapsed+=dt
        val visible=surfaces.filter {it.bottom>0 && it.top<height && it.right>it.left+4f && it.bottom>it.top}
        val byId=visible.associateBy {it.id}
        impactsBySurface.keys.retainAll(byId.keys);localFlux.keys.retainAll(byId.keys);wetEdges.keys.retainAll(byId.keys)
        for(key in wetEdges.keys.toList())wetEdges[key]=((wetEdges[key] ?: 0f)-dt*.09f).coerceAtLeast(0f)
        contacts.removeAll {it.surface !in byId || it.age>=it.duration}
        contacts.forEach {it.age+=dt}
        trails.removeAll {it.surface !in byId || it.life<=0}
        trails.forEach {it.life-=dt}
        spawn+=dt*rate*116f
        while(spawn>=1f && drops.size<300) {
            spawn--
            val depth=range(.2f,1f);val vy=290f+depth*360f
            // Sample the incoming boundary by projected flux. Top inflow remains to
            // cover the upper screen; oblique rain also enters the upstream SIDE.
            val sideFlux=abs(wind)*height
            val fromSide=random.nextFloat()*(width+sideFlux)<sideFlux
            val x=if(fromSide) {if(wind>0f)-.5f else width+.5f} else range(0f,width)
            val y=if(fromSide)range(0f,height) else -.5f
            drops+=RainDrop(x,y,vy*wind,vy,(.3f+depth*.85f)*size,depth=depth)
        }
        spawn=spawn.coerceAtMost(1f)
        // A 2D projection of a rain volume: lower planes receive attenuated incoming flux.
        for(s in visible) {
            val blockers=visible.count {it.id!=s.id && it.top<s.top-3 && it.right>s.left && it.left<s.right}
            val attenuation=.38f/(1f+blockers*.75f+(s.top/height).coerceAtLeast(0f))
            var flux=(localFlux[s.id] ?: 0f)+dt*rate*(s.right-s.left)*.07f*attenuation
            while(flux>=1f && drops.size<300) {
                flux--
                val vy=range(290f,460f);val distance=range(10f,28f);val x=range(s.left+2f,s.right-2f)
                drops+=RainDrop(x-distance*wind,s.edge(x)-distance,vy*wind,vy,range(.5f,1f)*size,depth=range(.4f,.8f))
            }
            localFlux[s.id]=flux.coerceAtMost(1f)
        }
        val runoff=mutableListOf<RainDrop>()
        val iterator=drops.iterator()
        while(iterator.hasNext()) {
            val d=iterator.next();d.age+=dt
            if(d.runoff) {
                d.vy+=680f*gy*dt
                if(tilted)d.vx+=(680f*gx-d.vx)*dt else d.vx+=(wind*28f-d.vx)*dt
            } else d.vx=d.vy*wind
            val oldY=d.y;val oldX=d.x
            val multiplier=if(d.runoff)1f else speed.coerceIn(.3f,2f)
            d.x+=d.vx*dt*multiplier;d.y+=d.vy*dt*multiplier
            var hit:RainSurface?=null;var entry:SurfaceHit?=null
            for(s in visible) {
                val candidate=s.intersect(oldX,oldY,d.x,d.y) ?: continue
                if(candidate.t<(entry?.t ?: 2f)) {entry=candidate;hit=s}
            }
            val s=hit;val collision=entry
            if(s!=null && collision!=null) {
                val x=collision.x;val y=collision.y
                impacts++;impactsBySurface[s.id]=(impactsBySurface[s.id] ?: 0)+1
                val energy=((d.vy/350f).coerceIn(.4f,1.6f)*d.radius).coerceAtMost(3f)
                wetEdges[s.id]=((wetEdges[s.id] ?: 0f)+energy*.12f).coerceAtMost(1f)
                if(splashPower>0 && contacts.size<80)contacts+=WaterImpact(s.id,(x-s.left)/(s.right-s.left),
                    (y-s.top)/(s.bottom-s.top),energy*splashPower,range(0f,6.28f),duration=range(.20f,.34f),normalX=collision.nx,normalY=collision.ny)
                if(splashPower>0) repeat((5+energy*5*splashPower).toInt().coerceAtMost(16)) {index->
                    if(splashes.size<500) {
                        val duration=range(.18f,.42f);val angle=range(.2f,2.94f)
                        val velocity=range(23f,67f)*sqrt(energy)*sqrt(splashPower)
                        val tangent=cos(angle)*velocity;val outward=sin(angle)*velocity
                        splashes+=Splash(x,y,-collision.ny*tangent+collision.nx*outward,
                            collision.nx*tangent+collision.ny*outward,
                            range(.24f,.70f)*(if(index%3==0)1.2f else 1f),duration,duration,s.id)
                    }
                }
                deposit(s,x,y,(.55f+d.radius*.72f).coerceAtMost(2.3f))
                iterator.remove()
            } else if(d.y>height+25 || (d.runoff && d.y < -25f) || d.x < -width*.2f || d.x>width*1.2f)iterator.remove()
        }
        val particles=splashes.iterator()
        while(particles.hasNext()) {
            val p=particles.next();val oldY=p.y
            p.life-=dt;p.vy+=360f*dt;p.x+=p.vx*dt;p.y+=p.vy*dt
            val s=byId[p.surface]
            if(s!=null && p.vy>0 && p.x in s.left..s.right && oldY<=s.edge(p.x) && p.y>=s.edge(p.x)) {
                deposit(s,p.x,s.edge(p.x),p.radius*.5f);particles.remove()
            } else if(p.life<=0)particles.remove()
        }
        val wet=beads.iterator()
        while(wet.hasNext()) {
            val b=wet.next();val s=byId[b.surface]
            b.life-=dt;b.age+=dt
            if(s==null || b.life<=0) {wet.remove();continue}
            b.radius=(b.radius-dt*.025f).coerceAtLeast(.15f)
            val oldX=b.x;val oldY=b.y
            val pinning=1.05f+.12f*sin(b.phase)
            val target=if(b.radius<pinning)0f else (b.radius-pinning)*24f*gravity
            b.velocity+=(target-b.velocity)*dt*3.5f
            if(b.hanging<=0f) {
                b.y+=b.velocity*gy*dt/(s.bottom-s.top)
                b.x=(b.x+(gx+sin(elapsed*2f+b.phase)*.09f*gravity)*b.velocity*dt/(s.right-s.left)).coerceIn(0f,1f)
                if(b.velocity>2f && trails.size<400) {
                    b.trailDistance+=b.velocity*dt
                    if(b.trailDistance>1f) {
                        trails+=WetTrail(s.id,b.trailX,b.trailY,b.x,b.y,b.radius*.35f)
                        b.trailX=b.x;b.trailY=b.y
                        b.trailDistance=0f
                    }
                }
            }
            if(tilted) {
                val startX=s.left+oldX*(s.right-s.left);val startY=s.top+oldY*(s.bottom-s.top)
                val reach=(s.right-s.left+s.bottom-s.top)*4f
                val exit=if(gravity>.06f)s.intersect(startX+gx*reach,startY+gy*reach,startX,startY) else null
                val moved=hypot((b.x-oldX)*(s.right-s.left),(b.y-oldY)*(s.bottom-s.top))
                if(exit!=null && (hypot(exit.x-startX,exit.y-startY)<=moved+b.radius*.2f || b.hanging>0f)) {
                    b.x=(exit.x-s.left)/(s.right-s.left);b.y=(exit.y-s.top)/(s.bottom-s.top)
                    b.exitNx=exit.nx;b.exitNy=exit.ny;b.hanging+=dt
                    if(b.hanging>=.12f+.1f/b.radius.coerceAtLeast(.5f)) {
                        val clearance=b.radius*.8f+1f
                        runoff+=RainDrop(exit.x+exit.nx*clearance,exit.y+exit.ny*clearance,gx*(35f+b.radius*6f),gy*(35f+b.radius*6f),b.radius.coerceAtMost(3.4f),true)
                        wet.remove()
                    }
                } else b.hanging=0f
            } else {
            val exitX=s.left+b.x*(s.right-s.left)
            val exitY=s.bottomEdge(exitX)
            val limit=((exitY-s.top)/(s.bottom-s.top)).coerceIn(0f,1f)
            if(b.y>=limit) {
                b.y=limit;b.exitNx=0f;b.exitNy=1f;b.hanging+=dt
                val detachTime=.12f+.1f/(b.radius.coerceAtLeast(.5f))
                if(b.hanging>=detachTime) {
                    runoff+=RainDrop(s.left+b.x*(s.right-s.left),exitY+b.radius*.8f+1f,wind*9f,
                        35f+b.radius*6f,b.radius.coerceAtMost(3.4f),true)
                    wet.remove()
                }
            }
            }
        }
        for(i in beads.indices.reversed()) {
            if(i>=beads.size)continue
            val a=beads[i];val s=byId[a.surface] ?: continue
            for(j in 0 until i) {
                val b=beads[j]
                if(a.surface==b.surface && hypot((a.x-b.x)*(s.right-s.left),(a.y-b.y)*(s.bottom-s.top))<a.radius+b.radius+.4f) {
                    val ma=a.radius*a.radius;val mb=b.radius*b.radius
                    b.x=(a.x*ma+b.x*mb)/(ma+mb);b.y=(a.y*ma+b.y*mb)/(ma+mb)
                    b.radius=sqrt(ma+mb).coerceAtMost(3.5f);b.life=max(a.life,b.life);b.age=0f;b.trailX=b.x;b.trailY=b.y
                    beads.removeAt(i);break
                }
            }
        }
        drops.addAll(runoff.take((300-drops.size).coerceAtLeast(0)))
    }
}


/** Registrations are root-dp; each weather Canvas explicitly subtracts its measured root origin. */
internal fun RainSurface.localTo(originX:Float,originY:Float)=copy(left=left-originX,top=top-originY,right=right-originX,bottom=bottom-originY)
