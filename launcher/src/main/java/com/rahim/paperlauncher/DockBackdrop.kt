package com.rahim.paperlauncher

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal class DockWallpaperFrame {
    var original by mutableStateOf<Bitmap?>(null)
    var bounds by mutableStateOf(Rect.Zero)
}
internal val LocalDockWallpaper=staticCompositionLocalOf<DockWallpaperFrame?> {null}

/** Blur only the aligned wallpaper layer, never icons/text. Does not capture private screen content. */
@Composable
internal fun BoxScope.DockBackdrop(config:DockSettings,bounds:Rect,reference:Boolean,dim:Float,systemWallpaper:Boolean=false) {
    if(config.background=="none")return
    val source=LocalDockWallpaper.current
    val shape=RoundedCornerShape(config.panelCorner.dp)
    Box(Modifier.matchParentSize().clip(shape)) {
        if(config.background=="glass" && !systemWallpaper) {
            Canvas(Modifier.matchParentSize().blur(config.blur.dp,BlurredEdgeTreatment.Unbounded)) {
                val viewport=source?.bounds?.takeIf {it.width>0f && it.height>0f}
                    ?: Rect(0f,0f,size.width,size.height)
                withTransform({translate(viewport.left-bounds.left,viewport.top-bounds.top)}) {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF301323),Color(0xFF100D16),Color(0xFF230F1A)),
                        start=Offset.Zero,end=Offset(viewport.width,viewport.height)),size=androidx.compose.ui.geometry.Size(viewport.width,viewport.height))
                    val bitmap=source?.original
                    if(bitmap!=null) {
                        val scale=maxOf(viewport.width/bitmap.width,viewport.height/bitmap.height)
                        val width=(bitmap.width*scale).roundToInt().coerceAtLeast(1)
                        val height=(bitmap.height*scale).roundToInt().coerceAtLeast(1)
                        drawImage(bitmap.asImageBitmap(),dstOffset=IntOffset(((viewport.width-width)/2).roundToInt(),((viewport.height-height)/2).roundToInt()),
                            dstSize=IntSize(width,height))
                    } else if(reference) {
                        listOf(Triple(.13f,.22f,.22f),Triple(.81f,.43f,.15f),Triple(.24f,.77f,.13f),Triple(.65f,.08f,.23f)).forEachIndexed {i,(x,y,r) ->
                            val center=Offset(viewport.width*x,viewport.height*y)
                            val color=if(i%2==0)Color(0xFFE98545) else Color(0xFFAC4C43)
                            drawCircle(Brush.radialGradient(listOf(color.copy(alpha=.19f),color.copy(alpha=.04f),Color.Transparent),center,viewport.width*r),viewport.width*r,center)
                        }
                    }
                    drawRect(Color.Black.copy(alpha=dim),size=androidx.compose.ui.geometry.Size(viewport.width,viewport.height))
                }
            }
        }
        Box(Modifier.matchParentSize().background(Color(config.backgroundColor).copy(alpha=config.backgroundOpacity)))
    }
}
