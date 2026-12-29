package com.rahim.paperlauncher

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import org.json.JSONObject
import kotlin.math.roundToInt

internal data class MotionSettings(val speedPercent:Int=100,val style:String="fade",val folders:Boolean=true,
    val press:Boolean=true,val placement:Boolean=true,val reduceOnPowerSave:Boolean=true,val homeTransition:String="slide") {
    fun validated()=copy(speedPercent=speedPercent.coerceIn(50,200),style=style.takeIf {it in listOf("fade","slide","none")} ?: "fade",homeTransition=homeTransition.takeIf {it in HomePaging.transitions} ?: "slide")
    fun encode()=validated().let {JSONObject().put("speedPercent",it.speedPercent).put("style",it.style).put("folders",it.folders)
        .put("press",it.press).put("placement",it.placement).put("reduceOnPowerSave",it.reduceOnPowerSave).put("homeTransition",it.homeTransition)}
    companion object {
        fun decode(j:JSONObject?):MotionSettings=if(j==null)MotionSettings() else MotionSettings(j.optInt("speedPercent",100),j.optString("style","fade"),
            j.optBoolean("folders",true),j.optBoolean("press",true),j.optBoolean("placement",true),j.optBoolean("reduceOnPowerSave",true),j.optString("homeTransition","slide")).validated()
    }
}
/** No capability to override system animation settings or Android's app/Recents transitions. */
internal data class LauncherMotion(val settings:MotionSettings=MotionSettings(),val enabled:Boolean=true,
    val systemEnabled:Boolean=false,val active:Boolean=true,val savingPower:Boolean=false) {
    fun duration(base:Int,effect:Boolean=true):Int {
        if(!enabled || !systemEnabled || !active || !effect || settings.style=="none" || (savingPower && settings.reduceOnPowerSave))return 0
        return (base.coerceIn(0,1000)*100f/settings.speedPercent.coerceIn(50,200)).roundToInt().coerceIn(0,1200)
    }
}
internal val LocalLauncherMotion=staticCompositionLocalOf {LauncherMotion()}

@Composable
internal fun <T> LauncherScene(target:T,modifier:Modifier=Modifier,baseDuration:Int=180,content:@Composable (T)->Unit) {
    val motion=LocalLauncherMotion.current
    val duration=motion.duration(baseDuration)
    AnimatedContent(targetState=target,modifier=modifier,transitionSpec={
        if(motion.settings.style=="slide")
            (fadeIn(tween(duration))+slideInVertically(tween(duration)) {it/12}) togetherWith
                (fadeOut(tween(duration))+slideOutVertically(tween(duration)) {-it/12})
        else fadeIn(tween(duration)) togetherWith fadeOut(tween(duration))
    },label="launcher scene") {content(it)}
}

internal fun Modifier.launcherFolderEntry(key:Any):Modifier=launcherEntry(key,false)
/** A placement fade, not a claim of spatial/physics-based dragging. */
internal fun Modifier.launcherPlacementEntry(key:Any):Modifier=launcherEntry(key,true)
private fun Modifier.launcherEntry(key:Any,placement:Boolean):Modifier=composed {
    val policy=LocalLauncherMotion.current
    val effect=if(placement)policy.settings.placement else policy.settings.folders
    val duration=policy.duration(if(placement)120 else 180,effect)
    val progress=remember(key) {Animatable(if(duration>0)0f else 1f)}
    LaunchedEffect(key,duration) {if(duration>0)progress.animateTo(1f,tween(duration)) else progress.snapTo(1f)}
    graphicsLayer {
        alpha=if(placement).75f+.25f*progress.value else progress.value
        scaleX=if(placement)1f else .96f+.04f*progress.value;scaleY=scaleX
    }
}
@Composable
internal fun launcherPressScale(source:MutableInteractionSource):Float {
    val pressed by source.collectIsPressedAsState()
    val policy=LocalLauncherMotion.current
    val duration=policy.duration(90,policy.settings.press)
    val value by animateFloatAsState(if(pressed && duration>0).96f else 1f,tween(duration),label="launcher press")
    return value
}
