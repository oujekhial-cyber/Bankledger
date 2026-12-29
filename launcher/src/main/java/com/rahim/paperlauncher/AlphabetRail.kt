package com.rahim.paperlauncher

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

internal fun alphabetIndex(y:Float,height:Float,count:Int):Int =
    if(count<=1 || height<=0 || !y.isFinite())0 else floor(y/height*count).toInt().coerceIn(0,count-1)
internal fun sectionOffsets(counts:List<Int>,columns:Int):List<Int> {
    var cursor=0
    return counts.map {count->val index=cursor;cursor+=1+(count+columns.coerceAtLeast(1)-1)/columns.coerceAtLeast(1);index}
}

@Composable
internal fun AlphabetRail(letters:List<String>,onSelect:(Int)->Unit) {
    var selected by remember {mutableStateOf<Int?>(null)}
    val currentCount by rememberUpdatedState(letters.size)
    var height by remember {mutableIntStateOf(1)}
    val currentSelect by rememberUpdatedState(onSelect)
    Box(Modifier.fillMaxHeight(.92f).width(40.dp).testTag("alphabet-rail").onSizeChanged {height=it.height}
        .pointerInput(Unit) {
            awaitEachGesture {
                val down=awaitFirstDown(requireUnconsumed=false)
                fun choose(y:Float) {if(currentCount<=0)return;val index=alphabetIndex(y,size.height.toFloat(),currentCount);if(selected!=index) {selected=index;currentSelect(index)}}
                choose(down.position.y);down.consume()
                do {
                    val event=awaitPointerEvent()
                    val change=event.changes.firstOrNull {it.id==down.id} ?: break
                    if(change.pressed)choose(change.position.y)
                    change.consume()
                } while(event.changes.any {it.pressed})
                selected=null
            }
        }) {
        Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally) {
            letters.forEachIndexed {i,letter->
                val distance=abs((selected ?: -100)-i)
                val scale by animateFloatAsState(if(distance==0)1.8f else if(distance==1)1.3f else 1f,label="alphabet-magnification")
                Box(Modifier.weight(1f).fillMaxWidth().testTag("alphabet:$letter")
                    .semantics {contentDescription="رفتن به حرف $letter"}
                    .clickable {currentSelect(i)},contentAlignment=Alignment.Center) {
                    Text(letter,fontSize=11.sp,color=if(distance<=1)Color(0xFFD6E6FF) else Color(0xFFAAB2C5),modifier=Modifier.graphicsLayer {scaleX=scale;scaleY=scale;translationX=if(distance==0)-6.dp.toPx() else 0f})
                }
            }
        }
        selected?.takeIf {letters.isNotEmpty()}?.coerceIn(0,letters.lastIndex.coerceAtLeast(0))?.let {index->
            Surface(color=Color(0xEE416596),shape=RoundedCornerShape(18.dp),modifier=Modifier.testTag("alphabet-bubble").absoluteOffset(x=(-60).dp,y=with(androidx.compose.ui.platform.LocalDensity.current){(height.toFloat()*(index+.5f)/letters.size).toDp()-24.dp}).size(48.dp)) {
                Box(contentAlignment=Alignment.Center){Text(letters[index],fontSize=27.sp,color=Color.White)}
            }
        }
    }
}
