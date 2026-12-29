package com.rahim.paperlauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.abs

internal object HomePaging {
    val transitions=listOf("slide","fade","zoom","depth","none")
    fun weight(position:Float,page:Int):Float=if(position.isFinite())(1f-abs(position-page)).coerceIn(0f,1f) else 0f
    fun scale(style:String,distance:Float):Float {
        val d=abs(distance).coerceIn(0f,1f)
        return when(style) {"zoom"->1f-.08f*d;"depth"->1f-.06f*d;else->1f}
    }
    fun opacity(style:String,distance:Float):Float {
        val d=abs(distance).coerceIn(0f,1f)
        return when(style) {"fade"->1f-.5f*d;"depth"->1f-.3f*d;else->1f}
    }
}

/** Observe only: suppress pager interception on interactive child regions, never consume their input. */
internal fun Modifier.homePagerGate(excluded:(Offset)->Boolean,onAllowed:(Boolean)->Unit):Modifier=composed {
    var origin by remember {mutableStateOf(Offset.Zero)}
    val excludes by rememberUpdatedState(excluded)
    val allow by rememberUpdatedState(onAllowed)
    onGloballyPositioned {origin=it.positionInRoot()}.pointerInput(Unit) {
        try {
            awaitEachGesture {
                val down=awaitFirstDown(false,PointerEventPass.Initial)
                allow(!excludes(origin+down.position))
                while(true) {
                    val event=awaitPointerEvent(PointerEventPass.Initial)
                    if(event.changes.count {it.pressed}>1)allow(false)
                    if(event.changes.none {it.pressed})break
                }
                allow(true)
            }
        } finally {allow(true)}
    }
}

/** Fractional pager position is the single animation clock: dots never lag behind the finger. */
@Composable
internal fun HomePageDots(pager:PagerState,motion:LauncherMotion,onSelect:(Int)->Unit) {
    val position=if(motion.duration(200)>0)pager.currentPage+pager.currentPageOffsetFraction else pager.settledPage.toFloat()
    Row(Modifier.testTag("home-page-dots").semantics {
        customActions=(0 until pager.pageCount).map {page ->CustomAccessibilityAction("صفحهٔ ${page+1}") {onSelect(page);true}}
    },horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
        repeat(pager.pageCount) {page ->
            val weight=HomePaging.weight(position,page)
            Box(Modifier.width(20.dp).height(36.dp).selectable(selected=pager.settledPage==page,role=Role.Tab,onClick={onSelect(page)})
                .semantics {contentDescription="صفحهٔ ${page+1} از ${pager.pageCount}"}.testTag("home-page-dot-$page"),contentAlignment=Alignment.Center) {
                Box(Modifier.size(6.dp).graphicsLayer {
                    scaleX=1f+weight*.5f;scaleY=scaleX;alpha=.35f+.65f*weight
                }.background(Color.White,CircleShape))
            }
        }
    }
}

/** Visible pages publish measured collision surfaces; repeated panels get page-local identities. */
@Composable
internal fun HomePageSurfaces(page:Int,visible:Boolean,target:MutableMap<String,RainSurface>,owners:MutableMap<String,Any>,content:@Composable (MutableMap<String,RainSurface>)->Unit) {
    val local=remember {mutableStateMapOf<String,RainSurface>()}
    val published=remember {mutableSetOf<String>()}
    val token=remember {Any()}
    fun release(id:String) {if(owners[id]===token) {owners.remove(id);target.remove(id)}}
    val snapshot=local.toMap().map { (id,surface) ->
        val key=if(id=="home:smart-panel")"home:smart-panel:$page" else id
        key to surface.copy(id=key)
    }.toMap()
    SideEffect {
        published.filter { !visible || it !in snapshot }.forEach(::release)
        published.clear()
        if(visible) {
            snapshot.forEach {(id,surface) -> owners[id]=token;target[id]=surface}
            published.addAll(snapshot.keys)
        }
    }
    DisposableEffect(target,owners) {onDispose {published.forEach(::release);published.clear()}}
    content(local)
}
