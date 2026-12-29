package com.rahim.paperlauncher

internal object TouchScroll {
    /** Physical edge penetration sets speed; elapsed seconds makes 60/90/120Hz equivalent. */
    fun delta(position:Float,start:Float,end:Float,edge:Float,speed:Float,seconds:Float):Float {
        if(listOf(position,start,end,edge,speed,seconds).any {!it.isFinite()} || end<=start || edge<=0 || seconds<=0 || position !in start..end)return 0f
        val band=minOf(edge,(end-start)/3)
        val factor=when {position<start+band -> -(start+band-position)/band;position>end-band -> (position-end+band)/band;else->0f}
        return factor.coerceIn(-1f,1f)*speed.coerceAtLeast(0f)*seconds.coerceAtMost(.032f)
    }
}

/** Native vsync, independent of Compose's animation test clock. Cancellation removes the callback. */
internal suspend fun awaitTouchFrame():Long=kotlinx.coroutines.suspendCancellableCoroutine {continuation ->
    val scheduler=android.view.Choreographer.getInstance()
    val callback=android.view.Choreographer.FrameCallback {time ->if(continuation.isActive)continuation.resumeWith(Result.success(time))}
    continuation.invokeOnCancellation {scheduler.removeFrameCallback(callback)}
    scheduler.postFrameCallback(callback)
}
