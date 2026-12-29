package com.rahim.paperlauncher

import kotlin.math.ceil

/** Monotonic, refresh-rate-independent budget. No catch-up burst after pause/resume. */
internal class WeatherFrameBudget(fps:Int) {
    private val interval=1_000_000_000L/fps.coerceIn(30,60)
    private var previous:Long?=null
    fun advance(now:Long):List<Float> {
        val before=previous
        if(before==null || now<=before) {previous=now;return emptyList()}
        val elapsed=now-before
        if(elapsed>150_000_000L) {previous=now;return emptyList()}
        // Small tolerance avoids halving rendering on clocks rounded to nanoseconds.
        if(elapsed+500_000L<interval)return emptyList()
        previous=now
        val dt=elapsed/1_000_000_000f
        val count=ceil(dt/(1f/60f)).toInt().coerceIn(1,4)
        return List(count) {dt.coerceAtMost(4f/60f)/count}
    }
}
