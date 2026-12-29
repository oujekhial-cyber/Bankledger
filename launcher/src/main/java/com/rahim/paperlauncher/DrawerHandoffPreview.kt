package com.rahim.paperlauncher

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Stable launcher-level preview survives disposal of the Drawer, preserving exact source/grab geometry. */
@Composable
internal fun BoxScope.DrawerHandoffPreview(drag:DrawerDragController,apps:List<AppEntry>,s:LauncherSettings,
    rootOrigin:Offset,home:Boolean,surfaces:MutableMap<String,RainSurface>) {
    val item=drag.item ?: return
    val app=apps.firstOrNull {it.component.flattenToString()==item.target.id} ?: return
    val rect=drag.preview() ?: return
    val density=LocalDensity.current.density
    val d=s.drawer
    val presentation=s.copy(iconSize=d.iconSize,labelSize=d.labelSize,showLabels=d.showLabels || d.layout=="list",cardHeight=(rect.height/density).roundToInt())
    val privateSurfaces=remember {mutableMapOf<String,RainSurface>()}
    val surface=if(home)"home:handoff" else "drawer:handoff"
    DisposableEffect(surface) {onDispose {surfaces.remove(surface)}}
    Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset {
        val point=drag.preview()?.topLeft ?: rect.topLeft
        IntOffset((point.x-rootOrigin.x).roundToInt(),(point.y-rootOrigin.y).roundToInt())
    }.size((rect.width/density).dp,(rect.height/density).dp)
        .onGloballyPositioned {val r=it.boundsInRoot();surfaces[surface]=RainSurface(surface,r.left/density,r.top/density,r.right/density,r.bottom/density,s.corner.toFloat())}
        .testTag("drawer-handoff-preview").clearAndSetSemantics { }) {
        AppCard(app,presentation,privateSurfaces,{},{},allowMenu=false)
    }
}
