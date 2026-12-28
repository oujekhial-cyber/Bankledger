package com.rahim.paperlauncher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/** Shared textured water sprites on ALL supported Android versions, including API 31/32.
 * Prepared once with antialiased Canvas gradients, then composited by the hardware Canvas.
 * No RuntimeShader/API-33 dependency, no per-particle shader compilation, no silent weak fallback.
 */
internal class WaterPainter {
    private val sprite by lazy { createSprite().asImageBitmap() }
    fun begin() = Unit
    fun paint(scope: DrawScope, x: Float, y: Float, radius: Float, stretch: Float, alpha: Float) {
        if(radius < .15f || alpha<=0) return
        // Keep small beads perceptible in dp; never turn runoff into an opaque long line.
        val r=radius.coerceIn(.7f,2.6f)
        val ry=r*stretch.coerceIn(1f,1.65f)
        with(scope) {
            drawImage(sprite, dstOffset=IntOffset((x-r).roundToInt(),(y-ry).roundToInt()),
                dstSize=IntSize((r*2).roundToInt().coerceAtLeast(2),(ry*2).roundToInt().coerceAtLeast(2)),
                alpha=(alpha*1.1f).coerceIn(0f,.88f),filterQuality=FilterQuality.Medium)
        }
    }
    companion object {
        internal fun createSprite():Bitmap {
            val bitmap=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888)
            val canvas=Canvas(bitmap)
            val paint=Paint(Paint.ANTI_ALIAS_FLAG)
            paint.shader=RadialGradient(35f,28f,62f,
                intArrayOf(0x998EAFC4.toInt(),0x267293A9,0x59637E91,0x00637E91),
                floatArrayOf(0f,.48f,.88f,1f),Shader.TileMode.CLAMP)
            canvas.drawCircle(48f,48f,44f,paint)
            paint.shader=null
            paint.style=Paint.Style.STROKE;paint.strokeWidth=2f;paint.color=0x5AC5E5F1
            canvas.drawArc(RectF(6f,6f,90f,90f),20f,145f,false,paint)
            paint.strokeWidth=4.2f;paint.color=0xBCEBFAFF.toInt();paint.strokeCap=Paint.Cap.ROUND
            canvas.drawArc(RectF(15f,12f,77f,73f),207f,73f,false,paint)
            paint.style=Paint.Style.FILL;paint.color=AndroidColor.argb(205,246,253,255)
            canvas.drawOval(RectF(24f,21f,36f,29f),paint)
            return bitmap
        }
    }
}
