package com.rahim.paperlauncher

import android.content.Context
import android.graphics.*
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import java.io.ByteArrayOutputStream

internal object LauncherIcons {
    private const val SIZE=120
    private const val MAX_INPUT=2*1024*1024
    private data class Key(val component:String,val pack:String,val shape:String,val image:String,val revision:String)
    private val cache=object:LruCache<Key,Bitmap>(4*1024*1024) {
        override fun sizeOf(key:Key,value:Bitmap)=value.allocationByteCount
    }
    fun clearCache()=cache.evictAll() // Do not recycle: a visible AppEntry may still own a bitmap.
    fun cachedBytes()=cache.size()
    /** Called from IO dispatcher, with a provider URI chosen by the owner. */
    fun importImage(context:Context,uri:Uri):String {
        val bytes=requireNotNull(context.contentResolver.openInputStream(uri)).use {input ->
            val out=ByteArrayOutputStream();val buffer=ByteArray(8192);var total=0
            while(true) {val n=input.read(buffer);if(n<0)break;total+=n;require(total<=MAX_INPUT);out.write(buffer,0,n)}
            out.toByteArray()
        }
        val bitmap=requireNotNull(decode(bytes)) {"Unsupported image"}
        val out=ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG,100,out)
        val encoded=Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP)
        require(encoded.length<=IconSettings.MAX_IMAGE_CHARS)
        return encoded
    }
    /** Decode bounds before pixels; imported backup images get the same pixel/memory guard. */
    private fun decode(bytes:ByteArray):Bitmap? {
        if(bytes.size>MAX_INPUT)return null
        val bounds=BitmapFactory.Options().apply {inJustDecodeBounds=true}
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
        if(bounds.outWidth !in 1..16384 || bounds.outHeight !in 1..16384)return null
        var sample=1
        while(maxOf(bounds.outWidth,bounds.outHeight)/sample>256)sample*=2
        val image=BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply {inSampleSize=sample;inPreferredConfig=Bitmap.Config.ARGB_8888}) ?: return null
        val orientation=runCatching {androidx.exifinterface.media.ExifInterface(bytes.inputStream()).getAttributeInt(androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION,1)}.getOrDefault(1)
        val matrix=Matrix().apply {
            when(orientation) {
                2->setScale(-1f,1f);3->setRotate(180f);4->setScale(1f,-1f)
                5->{setRotate(90f);postScale(-1f,1f)};6->setRotate(90f)
                7->{setRotate(-90f);postScale(-1f,1f)};8->setRotate(-90f)
            }
        }
        val upright=if(matrix.isIdentity)image else Bitmap.createBitmap(image,0,0,image.width,image.height,matrix,true).also {if(it!==image)image.recycle()}
        val output=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888)
        // Center-crop consistently rather than stretching non-square pictures.
        val side=minOf(upright.width,upright.height)
        Canvas(output).drawBitmap(upright,Rect((upright.width-side)/2,(upright.height-side)/2,(upright.width+side)/2,(upright.height+side)/2),Rect(0,0,SIZE,SIZE),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        upright.recycle()
        return output
    }
    fun render(component:String,pack:String,settings:IconSettings,revision:String="",source:()->Bitmap):Bitmap {
        val image=settings.overrides.firstOrNull {it.component==component}?.image.orEmpty()
        val key=Key(component,pack,settings.shape,image,revision)
        cache.get(key)?.let {return it}
        val custom=if(image.isNotEmpty())runCatching {decode(Base64.decode(image,Base64.DEFAULT))}.getOrNull() else null
        val original=custom ?: source()
        val output=if(settings.shape=="system")original else Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888).also {bitmap ->
            val canvas=Canvas(bitmap)
            val path=Path()
            when(settings.shape) {
                "circle"->path.addCircle(SIZE/2f,SIZE/2f,SIZE/2f,Path.Direction.CW)
                "rounded"->path.addRoundRect(0f,0f,SIZE.toFloat(),SIZE.toFloat(),SIZE*.23f,SIZE*.23f,Path.Direction.CW)
                else->path.addRect(0f,0f,SIZE.toFloat(),SIZE.toFloat(),Path.Direction.CW)
            }
            canvas.clipPath(path)
            canvas.drawBitmap(original,null,Rect(0,0,SIZE,SIZE),Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
        cache.put(key,output)
        return output
    }
}
