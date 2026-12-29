package com.rahim.paperlauncher

import kotlin.math.floor

internal object DrawerGeometry {
    /** Fit real touchable cells; a stored desktop-sized grid must remain usable in a narrow window. */
    fun columns(requested:Int,widthDp:Float,gap:Int,rail:Boolean,list:Boolean):Int {
        if(list)return 1
        val width=if(widthDp.isFinite())widthDp.coerceAtLeast(0f) else 0f
        val spacing=gap.coerceIn(4,20)
        val available=(width-28f-(if(rail)40f else 0f)).coerceAtLeast(0f)
        val fitting=floor((available+spacing)/(56f+spacing)).toInt().coerceAtLeast(1)
        return requested.coerceIn(2,8).coerceAtMost(fitting)
    }
}
