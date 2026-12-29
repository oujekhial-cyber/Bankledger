package com.rahim.paperlauncher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import java.util.WeakHashMap
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Measures drawable alpha only, including bitmap-backed widget skins; never captures the screen or retains pixels. */
internal class WidgetBackgroundInk {
    private data class Entry(val width:Int,val height:Int,val state:Int,val level:Int,val alpha:Int,val bounds:RectF?)
    private val cache=WeakHashMap<Drawable,Entry>()
    fun bounds(drawable:Drawable,width:Int,height:Int):RectF? {
        val state=drawable.state.contentHashCode()
        cache[drawable]?.takeIf {it.width==width && it.height==height && it.state==state && it.level==drawable.level && it.alpha==drawable.alpha}?.let {return it.bounds?.let(::RectF)}
        if(width<=0 || height<=0)return null
        val scale=minOf(1f,256f/maxOf(width,height))
        val w=(width*scale).roundToInt().coerceAtLeast(1);val h=(height*scale).roundToInt().coerceAtLeast(1)
        val previous=Rect(drawable.bounds)
        val bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
        val result=try {
            val canvas=Canvas(bitmap);canvas.scale(w.toFloat()/width,h.toFloat()/height)
            drawable.setBounds(0,0,width,height);drawable.draw(canvas)
            val pixels=IntArray(w*h);bitmap.getPixels(pixels,0,w,0,0,w,h)
            var left=w;var top=h;var right=-1;var bottom=-1
            for(y in 0 until h)for(x in 0 until w)if((pixels[y*w+x] ushr 24)>=8) {
                left=minOf(left,x);right=maxOf(right,x);top=minOf(top,y);bottom=maxOf(bottom,y)
            }
            if(right<left)null else RectF(left.toFloat()*width/w,top.toFloat()*height/h,ceil((right+1f)*width/w),ceil((bottom+1f)*height/h))
        } catch(_:Exception) {RectF(0f,0f,width.toFloat(),height.toFloat())}
        finally {drawable.bounds=previous;bitmap.recycle()}
        cache[drawable]=Entry(width,height,state,drawable.level,drawable.alpha,result)
        return result?.let(::RectF)
    }
}
