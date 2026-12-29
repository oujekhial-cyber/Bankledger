package com.rahim.paperlauncher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Explicit menu motion obeys launcher/system/power-save policy, including zero-duration entry. */
@Composable
internal fun HomeMenuDialog(onDismissRequest:()->Unit,content:@Composable ()->Unit) {
    val policy=LocalLauncherMotion.current
    val duration=policy.duration(200,policy.settings.folders)
    var closing by remember {mutableStateOf(false)}
    val progress=remember {Animatable(if(duration>0)0f else 1f)}
    val dismiss by rememberUpdatedState(onDismissRequest)
    LaunchedEffect(closing,duration) {
        val target=if(closing)0f else 1f
        if(duration>0)progress.animateTo(target,tween(duration)) else progress.snapTo(target)
        if(closing)dismiss()
    }
    Dialog(onDismissRequest={closing=true},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.matchParentSize().clickable(remember {MutableInteractionSource()},indication=null) {closing=true})
            Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .heightIn(max=(LocalConfiguration.current.screenHeightDp*.82f).dp)
                .navigationBarsPadding().graphicsLayer {
                    alpha=progress.value;translationY=24.dp.toPx()*(1f-progress.value)
                },shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp),color=Color(0xFF1C202C)) {
                content()
            }
        }
    }
}
