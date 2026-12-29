package com.rahim.paperlauncher

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import kotlin.math.*

@Composable
internal fun EditableWidget(id:Int,widgets:WidgetController,workspace:WorkspaceStore,selected:Boolean,onSelect:()->Unit,onDone:()->Unit,surfaces:MutableMap<String,RainSurface>,locked:Boolean=false) {
    val density=LocalDensity.current.density
    val key="widget:$id"
    var anchor by remember(id) {mutableStateOf(androidx.compose.ui.geometry.Offset.Zero)}
    var visual by remember(id) {mutableStateOf<android.graphics.RectF?>(null)}
    fun publishSurface() {
        val b=visual
        if(b==null)surfaces.remove(key)
        else {
            val next=RainSurface(key,(anchor.x+b.left)/density,(anchor.y+b.top)/density,(anchor.x+b.right)/density,(anchor.y+b.bottom)/density,0f)
            if(surfaces[key]!=next)surfaces[key]=next
        }
    }
    val info=widgets.info(id)
    var height by remember(id){mutableIntStateOf(widgets.height(id))}
    var fraction by remember(id){mutableFloatStateOf(widgets.width(id))}
    var dx by remember {mutableFloatStateOf(0f)};var dy by remember {mutableFloatStateOf(0f)}
    var remove by remember {mutableStateOf(false)}
    val canX=info!=null && info.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL!=0
    val canY=info!=null && info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL!=0
    val minH=max(80,((info?.minResizeHeight?.takeIf {it>0} ?: info?.minHeight ?: 80)/density).roundToInt()).coerceAtMost(480)
    val minW=max(40,((info?.minResizeWidth?.takeIf {it>0} ?: info?.minWidth ?: 40)/density).roundToInt())
    val maxH=if(android.os.Build.VERSION.SDK_INT>=31 && (info?.maxResizeHeight ?: 0)>0)min(480,(info!!.maxResizeHeight/density).roundToInt()).coerceAtLeast(minH) else 480
    val finishMove:()->Unit = {
        if(!locked && abs(dx)+abs(dy)>4*density) {
            if(abs(dx)>100*density)workspace.moveWidget(id,workspace.page+if(dx>0)1 else -1)
            else {
                val visible=widgets.ids.filter {workspace.pageOf("widget:$it")==workspace.page}
                val target=widgetReorderTarget(visible.indexOf(id),dy/density,height,visible.size)
                visible.getOrNull(target)?.let {widgets.moveTo(id,widgets.ids.indexOf(it))}
            }
        }
        dx=0f;dy=0f
    }
    val currentSelect by rememberUpdatedState(onSelect)
    DisposableEffect(key){onDispose{surfaces.remove(key)}}
    Column(Modifier.fillMaxWidth().testTag("widget-editor:$id")) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val available=maxWidth.value
            val minFraction=(minW/available.coerceAtLeast(1f)).coerceIn(.35f,1f)
            val maxFraction=if(android.os.Build.VERSION.SDK_INT>=31 && (info?.maxResizeWidth ?: 0)>0)(info!!.maxResizeWidth/density/available.coerceAtLeast(1f)).coerceIn(minFraction,1f) else 1f
            Box(Modifier.align(Alignment.Center).fillMaxWidth(fraction.coerceIn(minFraction,maxFraction)).height(height.dp)
                .graphicsLayer {translationX=dx;translationY=dy}
                .border(if(selected)2.dp else 0.dp,if(selected)Color(0xFF88BCFF) else Color.Transparent,RoundedCornerShape(12.dp))
                .onGloballyPositioned {c->anchor=c.positionInRoot();publishSurface()}) {
                if(info!=null)AndroidView(factory={widgets.createView(id)},modifier=Modifier.fillMaxSize(),update={view->
                    (view as? TouchWidgetView)?.let {host->
                        host.onVisualBounds={bounds ->visual=bounds?.let {android.graphics.RectF(it)};publishSurface()}
                        publishSurface()
                        host.onEdit={if(!locked)currentSelect()}
                        host.onEditDrag={x,y->if(!locked) {dx=(dx+x).coerceIn(-300*density,300*density);dy=(dy+y).coerceIn(-800*density,800*density)}}
                        host.onEditDrop=finishMove
                        host.onEditCancel={dx=0f;dy=0f}
                    }
                    view.post {
                        val width=(view.width/density).toInt()
                        if(width>0 && view.tag!=Pair(width,height)) {widgets.setSize(view,width,height);view.tag=Pair(width,height)}
                    }
                }) else Text("این ویجت در دسترس نیست؛ نگه دارید تا حذف شود.",modifier=Modifier.padding(12.dp))
                if(!locked && (selected || info==null))Box(Modifier.fillMaxSize().testTag("widget-move:$id")
                    .pointerInput(id,selected,workspace.page) {
                        detectDragGestures(onDrag={change,drag->change.consume();dx=(dx+drag.x).coerceIn(-300*density,300*density);dy=(dy+drag.y).coerceIn(-800*density,800*density)},
                            onDragCancel={dx=0f;dy=0f},onDragEnd={
                                finishMove()
                            })
                    })
                if(!locked && selected && (canX || canY))Box(Modifier.align(Alignment.BottomEnd).size(48.dp).testTag("widget-resize:$id")
                    .background(Color(0xFF8EBEFF),RoundedCornerShape(topStart=16.dp,bottomEnd=12.dp))
                    .pointerInput(id,canX,canY,available,minFraction,maxFraction,minH,maxH) {
                        var resizeH=height.toFloat();var resizeW=fraction
                        detectDragGestures(onDragStart={resizeH=height.toFloat();resizeW=fraction},onDragCancel={height=widgets.height(id);fraction=widgets.width(id)},
                            onDrag={change,drag->change.consume()
                                if(canY) {resizeH=(resizeH+drag.y/density).coerceIn(minH.toFloat(),maxH.toFloat());height=resizeH.roundToInt()}
                                if(canX) {resizeW=(resizeW+drag.x/density/available).coerceIn(minFraction,maxFraction);fraction=resizeW}
                            },onDragEnd={widgets.resize(id,height);widgets.resizeWidth(id,fraction)})
                    },contentAlignment=Alignment.Center) {Text("↘",color=Color(0xFF102039))}
            }
        }
        if(selected && !locked) {
            Row(Modifier.fillMaxWidth().background(Color(0xE6222D43),RoundedCornerShape(12.dp)),verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick=onDone){Text("تمام")}
                if(info?.configure!=null)TextButton(onClick={widgets.edit(id)}){Text("تنظیم")}
                TextButton(onClick={remove=true}){Text("حذف")}
                Spacer(Modifier.weight(1f))
                Text("نگه‌دار و جابه‌جا کن",style=MaterialTheme.typography.labelSmall,modifier=Modifier.padding(6.dp))
            }
        }
        if(selected && !locked) {
            Text(if(canX || canY)"دستگیرهٔ گوشه: تغییر اندازه · کشیدن افقی بیش از ۱۰۰dp: انتقال به صفحهٔ کناری" else "سازندهٔ این ویجت تغییر اندازه را پشتیبانی نمی‌کند؛ جابه‌جایی همچنان فعال است.",style=MaterialTheme.typography.bodySmall)
            Row {repeat(workspace.pages){page->TextButton(onClick={workspace.moveWidget(id,page);onDone()}){Text("صفحه ${page+1}")}}}
        }
    }
    if(remove && !locked)AlertDialog(onDismissRequest={remove=false},title={Text("حذف ویجت از خانه؟")},text={Text("خود برنامه و داده‌هایش حذف نمی‌شود.")},confirmButton={TextButton(onClick={widgets.remove(id);onDone();remove=false}){Text("حذف")}},dismissButton={TextButton(onClick={remove=false}){Text("انصراف")}})
}
