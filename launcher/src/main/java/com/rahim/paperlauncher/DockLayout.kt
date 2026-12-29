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
