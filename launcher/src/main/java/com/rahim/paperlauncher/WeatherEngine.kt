package com.rahim.paperlauncher

import kotlin.math.*
import kotlin.random.Random

internal data class SnowCrystal(var x:Float,var y:Float,val depth:Float,val phase:Float,var angle:Float)
internal data class WeatherPoint(val x:Float,val y:Float)

/** Deterministic, bounded scene state. No network, location, bitmaps or UI objects. */
internal class WeatherEngine(val mode:String,seed:Int=91) {
    private val random=Random(seed)
    val snow=mutableListOf<SnowCrystal>()
    val snowBanks=mutableMapOf<String,FloatArray>()
    val branches=mutableListOf<BoltBranch>()
    val bolt=mutableListOf<WeatherPoint>()
    var time=0f;private set
    var flash=0f;private set
    var snowHits=0;private set
    private var emission=0f
    private var started=false
    private var nextBolt=8f+random.nextFloat()*5f
    private var boltAge=10f
    fun gust():Float = .22f+.13f*sin(time*.61f)+.045f*sin(time*1.73f)
    fun clear() {
        snow.clear();snowBanks.clear();bolt.clear();branches.clear();time=0f;flash=0f;snowHits=0
        emission=0f;started=false;nextBolt=8f;boltAge=10f
    }
    fun step(seconds:Float,width:Float,height:Float,surfaces:List<RainSurface>,amount:Float) {
        if(width<=0 || height<=0)return
        val dt=if(seconds.isFinite())seconds.coerceIn(0f,1f/30f) else 0f
        val power=amount.coerceIn(0f,1f)
        time+=dt
        if(mode=="lightning" || mode=="storm") {
            boltAge+=dt
            if(time>=nextBolt) {
                boltAge=0f;nextBolt=time+9f+random.nextFloat()*9f
                branches.clear();branches.addAll(lightningGeometry(random))
                bolt.clear();bolt.addAll(branches.first().points)
            }
            // Fast leader/return stroke then a long afterglow. No repeating strobe pulses.
            flash=when {
                boltAge<.09f -> (boltAge/.09f).coerceIn(0f,1f)
                boltAge<.45f -> exp(-(boltAge-.09f)*5f)
                boltAge<1.35f -> .165f*(1f-(boltAge-.45f)/.9f).coerceAtLeast(0f)
                else -> 0f
            }
        }
        if(mode!="snow")return
        val visible=surfaces.filter {it.right>it.left+4f && it.bottom>it.top && it.bottom>0 && it.top<height}
        snowBanks.keys.retainAll(visible.map {it.id}.toSet())
        snowBanks.values.forEach {bank-> for(i in bank.indices)bank[i]=(bank[i]-dt*.018f).coerceAtLeast(0f)}
        if(!started && power>0f) {
            repeat((power*75).toInt()) {snow+=SnowCrystal(random.nextFloat()*width,random.nextFloat()*height,.15f+random.nextFloat()*.85f,random.nextFloat()*6.28f,random.nextFloat()*6.28f)}
            started=true
        }
        emission+=dt*power*30f
        while(emission>=1 && snow.size<180) {
            emission--;snow+=SnowCrystal(random.nextFloat()*width,-4f,.15f+random.nextFloat()*.85f,random.nextFloat()*6.28f,0f)
        }
        emission=emission.coerceAtMost(1f)
        val iterator=snow.iterator()
        while(iterator.hasNext()) {
            val flake=iterator.next();val oldX=flake.x;val oldY=flake.y
            flake.x+=(sin(time*.8f+flake.phase)*(9f+flake.depth*10f)+5f)*dt
            flake.y+=(13f+flake.depth*32f)*dt;flake.angle+=dt*(.2f+flake.depth*.5f)
            var hit:RainSurface?=null;var contact:SurfaceHit?=null
            for(s in visible) {
                val candidate=s.intersect(oldX,oldY,flake.x,flake.y) ?: continue
                if(candidate.t<(contact?.t ?: 2f)) {hit=s;contact=candidate}
            }
            val s=hit;val c=contact
            if(s!=null && c!=null) {
                snowHits++
                // Only upward-facing edges retain powder. Rounded sides shed it.
                if(c.ny<-.35f) {
                    if(snowBanks.size<80 || s.id in snowBanks) {
                        val bank=snowBanks.getOrPut(s.id){FloatArray(20)}
                        val slot=(((c.x-s.left)/(s.right-s.left))*19).toInt().coerceIn(0,19)
                        bank[slot]=(bank[slot]+.55f+flake.depth*.55f).coerceAtMost(4f)
                        for(i in max(0,slot-1)..min(19,slot+1))bank[i]=(bank[i]+.12f).coerceAtMost(4f)
                    }
                }
                iterator.remove()
            } else if(flake.y>height+8 || flake.x < -30 || flake.x>width+30)iterator.remove()
        }
    }
}
