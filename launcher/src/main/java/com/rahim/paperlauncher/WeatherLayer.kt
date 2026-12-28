package com.rahim.paperlauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.*

@Composable
internal fun WeatherLayer(surfaces:List<RainSurface>,s:LauncherSettings,running:Boolean) {
    val scene=remember(s.weather){WeatherEngine(s.weather)}
    val currentSurfaces by rememberUpdatedState(surfaces)
    val currentAmount by rememberUpdatedState(s.weatherAmount)
    val density=LocalDensity.current.density
    var viewport by remember {mutableStateOf(androidx.compose.ui.geometry.Size.Zero)}
    var frame by remember {mutableIntStateOf(0)}
    LaunchedEffect(scene,running) {
        scene.clear();frame++
        if(running) {
            var previous=0L
            while(true) withFrameNanos {now->
                if(previous!=0L) {
                    val dt=(now-previous)/1_000_000_000f
                    if(dt<.15f)scene.step(dt,viewport.width/density,viewport.height/density,currentSurfaces,currentAmount)
                }
                previous=now;frame++
            }
        }
    }
    // Rain and atmospheric material are separate, sharing the real measured surface geometry.
    if(s.weather in listOf("rain","storm","lightning")) {
        @Suppress("UNUSED_VARIABLE") val tick=frame
        val storm=s.weather=="storm"
        RainLayer(surfaces,running,if(storm)(s.intensity*1.4f).coerceAtMost(1f) else s.intensity,
            if(storm)(s.speed*1.3f).coerceAtMost(2f) else s.speed,
            if(storm)scene.gust()*(if(s.slant<0)-1f else 1f) else s.slant,
            s.rainContrast,s.dropScale,s.splashStrength)
    }
    Canvas(Modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE") val tick=frame
        if(viewport!=size)viewport=size
        if(!running)return@Canvas
        scale(density,density,pivot=Offset.Zero) {
            renderAtmosphere(scene,surfaces,size.width/density,size.height/density,s.weatherAmount,s.gentleLightning)
        }
    }
}

/** Production and API-31 diagnostics call this same painter. All coordinates are dp. */
internal fun DrawScope.renderAtmosphere(scene:WeatherEngine,surfaces:List<RainSurface>,width:Float,height:Float,amount:Float,light:Boolean) {
    val t=scene.time;val power=amount.coerceIn(0f,1f)
    when(scene.mode) {
        "snow" -> {
            val byId=surfaces.associateBy {it.id}
            for((id,bank) in scene.snowBanks) {
                val s=byId[id] ?: continue
                for(i in 0 until bank.lastIndex) {
                    if(bank[i]+bank[i+1]<.025f)continue
                    val x1=s.left+(s.right-s.left)*i/bank.lastIndex
                    val x2=s.left+(s.right-s.left)*(i+1)/bank.lastIndex
                    val powder=Path().apply {
                        moveTo(x1,s.edge(x1)+.4f)
                        lineTo(x1,s.edge(x1)-bank[i])
                        quadraticBezierTo((x1+x2)/2,minOf(s.edge(x1)-bank[i],s.edge(x2)-bank[i+1])-.25f,x2,s.edge(x2)-bank[i+1])
                        lineTo(x2,s.edge(x2)+.4f);close()
                    }
                    drawPath(powder,Brush.verticalGradient(listOf(Color(0xFFF3F7FF).copy(alpha=.86f),Color(0xFFC2D2E6).copy(alpha=.55f)),s.top-4f,s.top+3f))
                }
            }
            for(flake in scene.snow) {
                val r=.45f+flake.depth*1.5f
                val alpha=(.3f+flake.depth*.5f)*power
                if(flake.depth>.75f) {
                    rotate(flake.angle*57.2958f,Offset(flake.x,flake.y)) {
                        repeat(3) {i->
                            val a=i*PI.toFloat()/3
                            val v=Offset(cos(a)*r,sin(a)*r)
                            drawLine(Color(0xFFF2F6FF).copy(alpha=alpha),Offset(flake.x,flake.y)-v,Offset(flake.x,flake.y)+v,.5f,StrokeCap.Round)
                        }
                    }
                } else drawCircle(Color(0xFFE5EEFA).copy(alpha=alpha),r,Offset(flake.x,flake.y))
            }
        }
        "sunny" -> {
            val source=Offset(width*.82f,-height*.06f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD58D).copy(alpha=.19f*power),Color.Transparent),source,width*.95f),width*.95f,source)
            repeat(5) {i->
                val angle=1.65f+i*.19f+sin(t*.08f)*.025f
                val length=height*1.4f
                val path=Path().apply {
                    moveTo(source.x,source.y)
                    lineTo(source.x+cos(angle-.022f)*length,source.y+sin(angle-.022f)*length)
                    lineTo(source.x+cos(angle+.022f)*length,source.y+sin(angle+.022f)*length);close()
                }
                drawPath(path,Brush.radialGradient(listOf(Color(0xFFFFECC1).copy(alpha=.085f*power),Color.Transparent),source,length))
            }
            repeat(24) {i->
                val x=((i*.618034f+t*.0015f)%1f)*width
                val y=((i*.381966f-t*.003f)%1f+1f)%1f*height
                drawCircle(Color(0xFFFFE9B1).copy(alpha=(.12f+.09f*sin(t*.35f+i))*power),.45f+(i%3)*.25f,Offset(x,y))
            }
        }
        "fog","storm","lightning" -> {
            val fog=scene.mode=="fog"
            // Wide, feathered ribbons; no opaque grey rectangle over labels.
            repeat(if(fog)5 else 2) {i->
                val center=height*(.17f+i*(if(fog).19f else .55f))+sin(t*.07f+i*1.8f)*height*.05f
                val breadth=height*(if(fog).17f else .09f)
                val ribbon=Path().apply {
                    moveTo(-width*.3f,center)
                    cubicTo(width*.15f,center-breadth,width*.6f,center+breadth*.5f,width*1.3f,center-breadth*.5f)
                    lineTo(width*1.3f,center+breadth)
                    cubicTo(width*.65f,center+breadth*1.3f,width*.25f,center-breadth*.2f,-width*.3f,center+breadth*.8f);close()
                }
                drawPath(ribbon,Brush.verticalGradient(listOf(Color.Transparent,Color(if(fog)0xFFB8C6D0 else 0xFF233044).copy(alpha=(if(fog).10f else .12f)*power),Color.Transparent),center-breadth,center+breadth*1.4f))
            }
            if(scene.mode=="storm") repeat(8) {i->
                val x=((t*(.12f+scene.gust()*.2f)+i*.137f)%1.4f-.2f)*width
                val y=((i*.271f+t*.015f)%1f)*height+sin(t*2+i)*4
                drawLine(Color(0xFFC5BCA6).copy(alpha=.24f*power),Offset(x,y),Offset(x+3f,y+1.5f),.6f,StrokeCap.Round)
            }
            if(scene.mode!="fog" && scene.flash>0 && power>0) {
                val path=Path()
                scene.bolt.forEachIndexed {i,p-> if(i==0)path.moveTo(p.x*width,p.y*height) else path.lineTo(p.x*width,p.y*height)}
                drawPath(path,Color(0xFFC8D9F2).copy(alpha=scene.flash*.16f*power),style=Stroke(3f,cap=StrokeCap.Round))
                drawPath(path,Color(0xFFF1F4FF).copy(alpha=scene.flash*.46f*power),style=Stroke(.65f,cap=StrokeCap.Round))
                if(scene.bolt.size>7) {
                    val p=scene.bolt[5];val q=scene.bolt[7]
                    drawLine(Color(0xFFD5E5F8).copy(alpha=scene.flash*.22f*power),Offset(p.x*width,p.y*height),Offset((q.x+.12f)*width,q.y*height),.65f)
                }
                if(light)drawRect(Color(0xFFD3DEFF).copy(alpha=scene.flash*.045f*power),size=androidx.compose.ui.geometry.Size(width,height))
            }
        }
    }
}
