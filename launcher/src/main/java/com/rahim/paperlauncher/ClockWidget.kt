package com.rahim.paperlauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.icu.text.SimpleDateFormat
import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.composed
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Date
import java.util.Locale
import kotlin.math.*

internal data class ClockFace(val time:String,val date:String,val hour:Float,val minute:Float,val second:Float)
internal fun clockFace(millis:Long,s:LauncherSettings):ClockFace {
    val config=s.clock.validated()
    val language=if(config.language=="system")Locale.getDefault().language else config.language
    val locale=ULocale(language+"@calendar="+config.calendar)
    val zone=if(config.zone=="system")android.icu.util.TimeZone.getDefault() else android.icu.util.TimeZone.getTimeZone(config.zone)
    val hour=if(s.clock24)"HH" else "hh"
    val pattern=hour+(if(s.clock.theme=="stacked" || s.clock.theme=="plain" && s.stackedClock)"\n" else ":")+"mm"+(if(s.clockSeconds)":ss" else "")+(if(s.clock24)"" else " a")
    fun format(pattern:String)=SimpleDateFormat(pattern,locale).apply {timeZone=zone}.format(Date(millis))
    val calendar=Calendar.getInstance(zone,locale).apply {timeInMillis=millis}
    val second=calendar.get(Calendar.SECOND).toFloat()
    val minute=calendar.get(Calendar.MINUTE)+second/60f
    val hours=calendar.get(Calendar.HOUR)+minute/60f
    val datePattern=if(s.showDate) {if(config.showWeekday) {if(language=="fa")"EEEE، d MMMM yyyy" else "EEEE, d MMMM yyyy"} else "d MMMM yyyy"} else if(config.showWeekday)"EEEE" else ""
    return ClockFace(format(pattern),if(datePattern.isEmpty())"" else format(datePattern),hours,minute,second)
}

@Composable
internal fun ClockWidget(s:LauncherSettings,surfaces:MutableMap<String,RainSurface>?=null) {
    val context=LocalContext.current
    val active=LocalLauncherMotion.current.active
    var millis by remember {mutableLongStateOf(System.currentTimeMillis())}
    var revision by remember {mutableIntStateOf(0)}
    DisposableEffect(context) {
        val receiver=object:BroadcastReceiver() {override fun onReceive(context:Context?,intent:Intent?) {millis=System.currentTimeMillis();revision++}}
        androidx.core.content.ContextCompat.registerReceiver(context,receiver,IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED);addAction(Intent.ACTION_TIMEZONE_CHANGED);addAction(Intent.ACTION_LOCALE_CHANGED)
        },androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {context.unregisterReceiver(receiver)}
    }
    LaunchedEffect(active,s.showClock,s.showDate,s.clockSeconds,revision) {
        while(active && (s.showClock || s.showDate)) {
            millis=System.currentTimeMillis()
            val interval=if(s.showClock && s.clockSeconds)1000L else 60_000L
            delay(interval-System.currentTimeMillis().mod(interval))
        }
    }
    val face=remember(millis,s.clock,s.clock24,s.stackedClock,s.clockSeconds,s.showDate,revision) {clockFace(millis,s)}
    val accent=accentColor(s.palette)
    if(s.showClock) {
        if(s.clock.style=="analog") {
            Canvas(Modifier.size((s.clockSize*2).dp).testTag("analog-clock").clockCollision("home:clock-time",surfaces,true).semantics {contentDescription=face.time.replace('\n',':')}) {
                val radius=size.minDimension/2-4.dp.toPx();val center=Offset(size.width/2,size.height/2)
                if(s.clock.theme!="minimal")drawCircle(accent.copy(alpha=.6f),radius,center,style=Stroke(1.dp.toPx()))
                if(s.clock.theme=="dial")repeat(60) {i ->
                    val angle=i*PI/30-PI/2
                    drawLine(accent.copy(alpha=.45f),center+Offset((cos(angle)*radius*.96).toFloat(),(sin(angle)*radius*.96).toFloat()),
                        center+Offset((cos(angle)*radius*.91).toFloat(),(sin(angle)*radius*.91).toFloat()),1.dp.toPx())
                }
                repeat(if(s.clock.theme=="minimal")4 else 12) {index ->
                    val angle=index*PI/(if(s.clock.theme=="minimal")2 else 6)-PI/2
                    val outer=center+Offset((cos(angle)*radius*.93).toFloat(),(sin(angle)*radius*.93).toFloat())
                    val inner=center+Offset((cos(angle)*radius*.84).toFloat(),(sin(angle)*radius*.84).toFloat())
                    drawLine(accent,inner,outer,2.dp.toPx(),StrokeCap.Round)
                }
                fun hand(value:Float,units:Float,length:Float,width:Float) {
                    val angle=value/units*2*PI-PI/2
                    drawLine(accent,center,center+Offset((cos(angle)*radius*length).toFloat(),(sin(angle)*radius*length).toFloat()),width.dp.toPx(),StrokeCap.Round)
                }
                hand(face.hour,12f,.5f,3f);hand(face.minute,60f,.76f,2f)
                if(s.clockSeconds)hand(face.second,60f,.83f,1f)
                drawCircle(accent,3.dp.toPx(),center)
            }
        } else Text(face.time,fontSize=s.clockSize.sp,lineHeight=s.clockSize.sp,fontWeight=if(s.clock.theme=="panel")FontWeight.Medium else FontWeight.ExtraLight,fontFamily=if(s.clock.theme=="mono")androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default,color=accent,modifier=Modifier.testTag("digital-clock").clockCollision("home:clock-time",surfaces,false))
    }
    if(s.showDate || s.clock.showWeekday)Text(face.date,fontSize=12.sp,color=accent,modifier=Modifier.testTag("home-date").clockCollision("home:clock-date",surfaces,false))
}


private fun Modifier.clockCollision(id:String,surfaces:MutableMap<String,RainSurface>?,circle:Boolean):Modifier=composed {
    val density=androidx.compose.ui.platform.LocalDensity.current.density
    DisposableEffect(id,surfaces) {onDispose {surfaces?.remove(id)}}
    this.onGloballyPositioned {val b=it.boundsInRoot();surfaces?.set(id,RainSurface(id,b.left/density,b.top/density,b.right/density,b.bottom/density,if(circle)b.width/density/2 else 0f))}
}
