package com.rahim.paperlauncher

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs

/** Pure rotation mapping, in screen coordinates (+Y down), with bounded dead zone. */
internal fun screenGravity(x:Float,y:Float,rotation:Int):Offset {
    // Android gravity/accelerometer readings are support acceleration: negate them for downhill.
    val g=when(rotation) {
        Surface.ROTATION_90 -> Offset(y,x)
        Surface.ROTATION_180 -> Offset(x,-y)
        Surface.ROTATION_270 -> Offset(-y,-x)
        else -> Offset(-x,y)
    } / SensorManager.GRAVITY_EARTH
    fun clean(v:Float)=if(!v.isFinite() || abs(v)<.055f)0f else v.coerceIn(-1f,1f)
    return Offset(clean(g.x),clean(g.y))
}

/** No permission, wakelock or background worker. Disposal and inactive scenes unsubscribe. */
@Composable
internal fun rememberRunoffGravity(enabled:Boolean):Offset {
    val context=LocalContext.current
    var gravity by remember {mutableStateOf(Offset(0f,1f))}
    DisposableEffect(context,enabled) {
        val manager=context.getSystemService(SensorManager::class.java)
        val sensor=manager?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var listener:SensorEventListener?=null
        gravity=Offset(0f,1f)
        if(enabled && manager!=null && sensor!=null) {
            var filtered:Offset?=null
            var lastRotation=-1
            val windows=context.getSystemService(WindowManager::class.java)
            listener=object:SensorEventListener {
                override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int) {}
                @Suppress("DEPRECATION")
                override fun onSensorChanged(event:SensorEvent) {
                    val rotation=windows.defaultDisplay.rotation
                    val sample=screenGravity(event.values[0],event.values[1],rotation)
                    val old=filtered
                    val next=if(old==null || rotation!=lastRotation)sample else old+(sample-old)*.16f
                    filtered=next;lastRotation=rotation
                    if((next-gravity).getDistance()>.012f)gravity=next
                }
            }
            if(!manager.registerListener(listener,sensor,SensorManager.SENSOR_DELAY_UI))gravity=Offset(0f,1f)
        }
        onDispose {listener?.let {manager?.unregisterListener(it)}}
    }
    return if(enabled)gravity else Offset(0f,1f)
}
