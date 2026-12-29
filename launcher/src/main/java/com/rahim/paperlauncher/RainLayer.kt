package com.rahim.paperlauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.*

@Composable
internal fun RainLayer(surfaces:List<RainSurface>,running:Boolean,intensity:Float,speed:Float,slant:Float=0f,
    contrast:Float=1.25f,dropScale:Float=1.15f,splashStrength:Float=1.25f,fps:Int=60,gravity:Offset=Offset(0f,1f)) {
    val engine=remember {RainEngine(System.nanoTime().toInt())}
    val density=LocalDensity.current.density
    var origin by remember {mutableStateOf(Offset.Zero)}
    val localSurfaces=surfaces.map {it.localTo(origin.x/density,origin.y/density)}
    val currentSurfaces by rememberUpdatedState(localSurfaces)
    val parameters by rememberUpdatedState(floatArrayOf(intensity,speed,slant,dropScale,splashStrength))
    val flow by rememberUpdatedState(gravity)
    val water=remember {WaterPainter()}
    var viewport by remember {mutableStateOf(Size.Zero)}
    var frame by remember {mutableIntStateOf(0)}
    LaunchedEffect(running,fps) {
        engine.clear();frame++
        if(running) {
            val budget=WeatherFrameBudget(fps)
            while(true) withFrameNanos {now->
                val steps=budget.advance(now)
                steps.forEach {dt ->
                    engine.step(dt,viewport.width/density,viewport.height/density,currentSurfaces,
                        parameters[0],parameters[1],parameters[2],parameters[3],parameters[4],flow.x,flow.y)
                }
                if(steps.isNotEmpty())frame++
            }
        }
    }
    Canvas(Modifier.fillMaxSize().onGloballyPositioned {origin=it.positionInRoot()}) {
        @Suppress("UNUSED_VARIABLE") val invalidation=frame
        if(viewport!=size)viewport=size
        if(!running)return@Canvas
        scale(density,density,pivot=Offset.Zero) {renderWater(engine,localSurfaces,water,contrast)}
    }
}

/** Also used by instrumented deterministic frame captures: exactly the production rendering path. */
internal fun DrawScope.renderWater(engine:RainEngine,surfaces:List<RainSurface>,water:WaterPainter,contrast:Float) {
    val byId=surfaces.associateBy {it.id}
    for(s in surfaces) {
        val shape=Path().apply {addRoundRect(RoundRect(Rect(s.left,s.top,s.right,s.bottom),CornerRadius(s.radius,s.radius)))}
        clipPath(shape) {
            val wet=engine.wetEdges[s.id] ?: 0f
            if(wet>.01f) {
                val meniscus=Path().apply {
                    moveTo(s.left,s.edge(s.left)+.65f)
                    for(i in 1..20) {val x=s.left+(s.right-s.left)*i/20;lineTo(x,s.edge(x)+.65f)}
                }
                drawPath(meniscus,Color(0xFFE2F6FF).copy(alpha=(wet*.2f*contrast).coerceAtMost(.35f)),style=Stroke(.7f))
            }
            for(t in engine.trails) if(t.surface==s.id) {
                val fade=(t.life/t.duration).coerceIn(0f,1f).pow(2)
                val start=Offset(s.left+t.x1*(s.right-s.left),s.top+t.y1*(s.bottom-s.top))
                val end=Offset(s.left+t.x2*(s.right-s.left),s.top+t.y2*(s.bottom-s.top))
                drawLine(Color(0xFF102B3E).copy(alpha=.13f*fade),start,end,t.radius*1.6f,StrokeCap.Round)
                drawLine(Color(0xFFE2F7FF).copy(alpha=(.12f*fade*contrast).coerceAtMost(.25f)),start+Offset(-.22f,0f),end+Offset(-.22f,0f),
                    (t.radius*.35f).coerceAtLeast(.15f),StrokeCap.Round)
            }
            for(b in engine.beads) if(b.surface==s.id && b.hanging<=0f) {
                val x=s.left+b.x*(s.right-s.left);val y=s.top+b.y*(s.bottom-s.top)
                val fade=(b.life/2f).coerceIn(0f,1f)
                val flatten=if(b.age<.16f).72f+b.age/.16f*.28f else 1f+(b.velocity/80f).coerceAtMost(.45f)
                water.paint(this,x,y,b.radius,flatten,fade*.9f*contrast,wobble=sin(b.phase+b.age*8)*.07f)
            }
        }
    }
    // Young contact beads straddle the top edge before gravity turns them into surface runoff.
    // These are the same real deposited beads, not an always-on fringe.
    for(b in engine.beads) {
        val s=byId[b.surface] ?: continue
        val x=s.left+b.x*(s.right-s.left);val y=s.top+b.y*(s.bottom-s.top)
        if(b.hanging<=0 && b.age<.65f && abs(y-s.edge(x))<b.radius*1.5f) {
            val fade=(1-b.age/.65f).coerceIn(0f,1f)
            water.paint(this,x,s.edge(x)-b.radius*.22f,b.radius*.72f,.75f,fade*.75f*contrast)
        }
    }
    for(d in engine.drops) {
        if(d.runoff) {
            // Free drops stay compact and accelerate; no fixed-length opaque tails.
            val stretch=(1.1f+hypot(d.vx,d.vy)/1800f+sin(d.age*22)*.07f).coerceAtMost(1.5f)
            water.paint(this,d.x,d.y,d.radius,stretch,.95f*contrast,
                pinch=(1-d.age/.2f).coerceIn(0f,1f)*.65f,wobble=sin(d.age*18)*.1f)
        } else {
            val exposure=.011f+.009f*d.depth
            val tail=Offset(d.x-d.vx*exposure,d.y-d.vy*exposure)
            val alpha=((.1f+d.depth*.27f)*contrast).coerceAtMost(.7f)
            drawLine(Brush.linearGradient(listOf(Color.Transparent,Color(0xFFE1F3FC).copy(alpha=alpha)),tail,Offset(d.x,d.y)),
                tail,Offset(d.x,d.y),(d.radius*.42f).coerceIn(.28f,.70f),StrokeCap.Round)
        }
    }
    for(contact in engine.contacts) {
        val s=byId[contact.surface] ?: continue
        val x=s.left+contact.u*(s.right-s.left);val y=s.top+contact.v*(s.bottom-s.top)
        rotate(atan2(contact.normalX,-contact.normalY)*180f/PI.toFloat(),Offset(x,y)) {
            water.impact(this,x,y,contact,contrast)
        }
    }
    for(p in engine.splashes) {
        val fade=(p.life/p.duration).coerceIn(0f,1f)
        val center=Offset(p.x,p.y)
        val tail=center-Offset(p.vx,p.vy)*.009f
        drawLine(Color(0xFFE9F8FF).copy(alpha=(fade*.6f*contrast).coerceAtMost(.85f)),tail,center,
            (p.radius*fade*.65f).coerceAtLeast(.2f),StrokeCap.Round)
        water.paint(this,p.x,p.y,p.radius*(.55f+.45f*fade),1.1f,fade*.95f*contrast)
    }
    for(b in engine.beads) if(b.hanging>0) {
        val s=byId[b.surface] ?: continue
        val t=(b.hanging/(.12f+.1f/b.radius.coerceAtLeast(.5f))).coerceIn(0f,1f)
        val edge=Offset(s.left+b.x*(s.right-s.left),s.top+b.y*(s.bottom-s.top))
        val normal=Offset(b.exitNx,b.exitNy)
        val center=edge+normal*(b.radius*(.1f+t*.65f))
        val neck=(b.radius*(.65f-.5f*t)).coerceAtLeast(.16f)
        drawLine(Color(0xFFDCF4FF).copy(alpha=.35f),edge-normal*b.radius*.5f,center-normal*b.radius*.5f,neck,StrokeCap.Round)
        rotate(atan2(-normal.x,normal.y)*180f/PI.toFloat(),center) {
            water.paint(this,center.x,center.y,b.radius,1.1f+t*.85f,(b.life/2f).coerceIn(0f,1f)*contrast,pinch=t*.95f)
        }
    }
}
