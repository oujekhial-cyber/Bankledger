package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test

class BlurTest {
    @Test fun zeroRadiusCopiesWithoutChangingInput() {
        val input=intArrayOf(-1,0xff000000.toInt())
        val result=blurPixels(input,2,1,0)
        assertArrayEquals(input,result);assertNotSame(input,result)
    }
    @Test fun uniformImageIsPreservedAtEdges() {
        val source=IntArray(35) {0xff446688.toInt()}
        assertArrayEquals(source,blurPixels(source,5,7,25))
    }
    @Test fun blurSpreadsLightAndPreservesOpaqueAlpha() {
        val input=IntArray(25) {0xff000000.toInt()}.apply {this[12]=-1}
        val output=blurPixels(input,5,5,1)
        assertTrue((output[11] and 255)>0)
        assertTrue((output[12] and 255)<255)
        assertTrue(output.all {it ushr 24==255})
        assertEquals(-1,input[12])
    }
    @Test(expected=IllegalArgumentException::class) fun invalidDimensionsAreRejected() {blurPixels(intArrayOf(1),2,2,1)}
}
