package com.rahim.paperlauncher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

internal class WallpaperStore(private val context:Context) {
    private val file=File(context.filesDir,"launcher-wallpaper")
    var revision by mutableIntStateOf(0); private set
    suspend fun importImage(uri:Uri) = withContext(Dispatchers.IO) {
        val temp=File(context.filesDir,"launcher-wallpaper.tmp")
        try {
            context.contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input)
                temp.outputStream().use { output ->
                    val buffer=ByteArray(8192);var total=0
                    while(true) {
                        val n=input.read(buffer);if(n<0) break
                        total+=n;require(total<=20*1024*1024) { "Image too large" };output.write(buffer,0,n)
                    }
                }
            }
            // Verify a bounded decode before replacing the previous valid wallpaper.
            decode(temp)?.recycle() ?: error("Unsupported image")
            val atomic=android.util.AtomicFile(file)
            var output:java.io.FileOutputStream?=null
            try {
                output=atomic.startWrite()
                temp.inputStream().use {it.copyTo(output)}
                atomic.finishWrite(output)
            } catch(error:Exception) {atomic.failWrite(output);throw error}
            withContext(Dispatchers.Main) { revision++ }
        } finally { temp.delete() }
    }
    fun clear() { android.util.AtomicFile(file).delete();revision++ }
    suspend fun load():Bitmap?=withContext(Dispatchers.IO) {
        runCatching {
            // openRead recovers AtomicFile's previous committed image after an interrupted write.
            android.util.AtomicFile(file).openRead().use { }
            decode(file)
        }.getOrNull()
    }
    private fun decode(source:File):Bitmap? {
        if(Build.VERSION.SDK_INT>=28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(source)) { decoder, info, _ ->
                require(info.size.width in 1..30000 && info.size.height in 1..30000) {"Unsupported image dimensions"}
                val scale=(1440f/maxOf(info.size.width,info.size.height)).coerceAtMost(1f)
                decoder.setTargetSize((info.size.width*scale).roundToInt().coerceAtLeast(1),(info.size.height*scale).roundToInt().coerceAtLeast(1))
                decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val options=BitmapFactory.Options().apply { inJustDecodeBounds=true }
        BitmapFactory.decodeFile(source.path,options)
        require(options.outWidth in 1..30000 && options.outHeight in 1..30000) {"Unsupported image dimensions"}
        var sample=1
        while(maxOf(options.outWidth,options.outHeight)/sample>1440) sample*=2
        val bitmap=BitmapFactory.decodeFile(source.path,BitmapFactory.Options().apply { inSampleSize=sample }) ?: return null
        val orientation=runCatching { ExifInterface(source).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL) }.getOrDefault(1)
        val matrix=Matrix().apply {
            when(orientation) {
                2 -> setScale(-1f,1f);3 -> setRotate(180f);4 -> setScale(1f,-1f)
                5 -> {setRotate(90f);postScale(-1f,1f)};6 -> setRotate(90f)
                7 -> {setRotate(-90f);postScale(-1f,1f)};8 -> setRotate(-90f)
            }
        }
        return if(matrix.isIdentity) bitmap else Bitmap.createBitmap(bitmap,0,0,bitmap.width,bitmap.height,matrix,true).also { if(it!==bitmap) bitmap.recycle() }
    }
}

@Composable
internal fun WallpaperBackground(store:WallpaperStore,home:Boolean,s:LauncherSettings) {
    if(s.useSystemWallpaper) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=if(home)s.homeDim else s.drawerDim)))
        return
    }
    val frame=LocalDockWallpaper.current
    var standalone by remember(store) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(store.revision,frame) {standalone=store.load()}
    val original=frame?.original ?: standalone
    val radius=if(home) 0 else s.drawerBlur
    var blurred by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(original,radius) {
        blurred=null
        val photo=original
        if(photo!=null && radius>0) {
            delay(140) // Slider changes do not queue unbounded full-image blur jobs.
            blurred=withContext(Dispatchers.Default) {
                val scale=(384f/maxOf(photo.width,photo.height)).coerceAtMost(1f)
                val small=Bitmap.createScaledBitmap(photo,(photo.width*scale).toInt().coerceAtLeast(1),(photo.height*scale).toInt().coerceAtLeast(1),true)
                val pixels=IntArray(small.width*small.height)
                small.getPixels(pixels,0,small.width,0,0,small.width,small.height)
                val result=Bitmap.createBitmap(blurPixels(pixels,small.width,small.height,radius),small.width,small.height,Bitmap.Config.ARGB_8888)
                if(small!==photo) small.recycle()
                result
            }
        }
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned {frame?.bounds=it.boundsInRoot()}.background(Brush.linearGradient(listOf(Color(0xFF301323),Color(0xFF100D16),Color(0xFF230F1A))))) {
        if(original==null && s.reference) Canvas(Modifier.fillMaxSize()) {
            // Subdued photographic-style light falloff, behind content, never over labels.
            val lights=listOf(Triple(.13f,.22f,.22f),Triple(.81f,.43f,.15f),Triple(.24f,.77f,.13f),Triple(.65f,.08f,.23f))
            lights.forEachIndexed {i,(x,y,r)->
                val center=androidx.compose.ui.geometry.Offset(size.width*x,size.height*y)
                val color=if(i%2==0)Color(0xFFE98545) else Color(0xFFAC4C43)
                drawCircle(Brush.radialGradient(listOf(color.copy(alpha=.19f),color.copy(alpha=.04f),Color.Transparent),center,size.width*r),size.width*r,center)
            }
        }
        val photo=if(radius>0) blurred ?: original else original
        if(photo!=null) Image(photo.asImageBitmap(),contentDescription=null,contentScale=ContentScale.Crop,modifier=Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=if(home)s.homeDim else s.drawerDim)))
    }
}


@Composable
internal fun WallpaperPreview(store:WallpaperStore) {
    var bitmap by remember(store) {mutableStateOf<Bitmap?>(null)}
    LaunchedEffect(store.revision) {bitmap=store.load()}
    val image=bitmap
    androidx.compose.material3.Text(if(image==null)"پس‌زمینهٔ پیش‌فرض فعال است" else "تصویر شخصی ذخیره شده؛ پس از انتخاب، خانه باز می‌شود.")
    if(image!=null)Image(image.asImageBitmap(),"پیش‌نمایش پس‌زمینه",modifier=Modifier.fillMaxWidth().height(160.dp),contentScale=ContentScale.Crop)
}
