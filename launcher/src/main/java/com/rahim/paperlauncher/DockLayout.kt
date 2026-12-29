package com.rahim.paperlauncher

/** Ordered shortcut container. Independent of Home pins: removing a shortcut never uninstalls an app. */
internal object DockLayout {
    const val CAPACITY = 12
    fun normalize(ids:List<String>):List<String> =
        ids.filter {it.length in 1..300 && !it.startsWith("widget:")}.distinct().take(CAPACITY)
    fun add(ids:List<String>,id:String):List<String> = normalize(ids + id)
    fun move(ids:List<String>,id:String,offset:Int):List<String> {
        val result=normalize(ids).toMutableList()
        val index=result.indexOf(id)
        if(index<0) return result
        val target=(index.toLong()+offset.toLong()).coerceIn(0L,result.lastIndex.toLong()).toInt()
        result.removeAt(index);result.add(target,id)
        return result
    }
}


/** Five complete visible slots on ordinary phones; never shrink below a 48dp touch target. */
internal data class DockViewportSpec(val cellWidth:Float,val padding:Float,val gap:Float)
internal object DockViewport {
    fun resolve(panelWidth:Float,columns:Int,requested:Int,gap:Int):DockViewportSpec {
        val width=if(panelWidth.isFinite())panelWidth.coerceAtLeast(0f) else 0f
        val count=columns.coerceIn(1,8)
        val spacing=if(count==1)0f else minOf(gap.coerceIn(4,20).toFloat(),((width-count*48)/(count-1)).coerceAtLeast(0f))
        val padding=minOf(14f,((width-count*48-(count-1)*spacing)/2).coerceAtLeast(0f))
        val cell=minOf(requested.coerceIn(56,100).toFloat(),((width-2*padding-(count-1)*spacing)/count).coerceAtLeast(48f))
        return DockViewportSpec(cell,padding,spacing)
    }
}
