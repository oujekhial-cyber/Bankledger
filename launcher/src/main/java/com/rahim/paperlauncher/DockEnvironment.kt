package com.rahim.paperlauncher

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

internal data class DockEnvironment(val motion:Boolean,val touchExploration:Boolean)
@Composable
internal fun rememberDockEnvironment():DockEnvironment {
    val context=LocalContext.current
    val accessibility=remember(context) {context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager}
    val scales=listOf(Settings.Global.ANIMATOR_DURATION_SCALE,Settings.Global.TRANSITION_ANIMATION_SCALE,Settings.Global.WINDOW_ANIMATION_SCALE)
    fun motionEnabled()=scales.all {Settings.Global.getFloat(context.contentResolver,it,1f)>0f}
    var motion by remember {mutableStateOf(motionEnabled())}
    var exploration by remember {mutableStateOf(accessibility.isTouchExplorationEnabled)}
    DisposableEffect(context) {
        val observer=object:ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange:Boolean) {motion=motionEnabled()}
        }
        val listener=AccessibilityManager.TouchExplorationStateChangeListener {exploration=it}
        scales.forEach {context.contentResolver.registerContentObserver(Settings.Global.getUriFor(it),false,observer)}
        accessibility.addTouchExplorationStateChangeListener(listener)
        onDispose {context.contentResolver.unregisterContentObserver(observer);accessibility.removeTouchExplorationStateChangeListener(listener)}
    }
    return DockEnvironment(motion,exploration)
}
