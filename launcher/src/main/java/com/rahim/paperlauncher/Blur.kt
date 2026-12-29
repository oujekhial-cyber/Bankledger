package com.rahim.paperlauncher

/** Bounded separable box blur. O(width*height) per pass, not O(radius^2) per pixel. */
internal fun blurPixels(source: IntArray, width: Int, height: Int, radius: Int): IntArray {
    require(width > 0 && height > 0 && source.size == width*height)
    val r=radius.coerceIn(0,25)
    if(r==0) return source.copyOf()
    var input=source.copyOf()
    repeat(3) {
        val horizontal=IntArray(input.size)
        fun pass(src:IntArray,dst:IntArray,lines:Int,length:Int,horizontalPass:Boolean) {
            fun index(line:Int,pos:Int)=if(horizontalPass) line*width+pos else pos*width+line
            for(line in 0 until lines) {
                var a=0;var red=0;var green=0;var blue=0
                fun accumulate(pos:Int,sign:Int) {
                    val pixel=src[index(line,pos.coerceIn(0,length-1))]
                    a+=(pixel ushr 24 and 255)*sign;red+=(pixel ushr 16 and 255)*sign
                    green+=(pixel ushr 8 and 255)*sign;blue+=(pixel and 255)*sign
                }
                for(k in -r..r) accumulate(k,1)
                val count=r*2+1
                for(pos in 0 until length) {
                    dst[index(line,pos)]=((a/count) shl 24) or ((red/count) shl 16) or ((green/count) shl 8) or (blue/count)
                    accumulate(pos-r,-1);accumulate(pos+r+1,1)
                }
            }
        }
        pass(input,horizontal,height,width,true)
        val output=IntArray(input.size)
        pass(horizontal,output,width,height,false)
        input=output
    }
    return input
}
