package com.rahim.paperlauncher

import org.json.JSONObject

internal data class HomeGridSettings(val enabled:Boolean=false,val columns:Int=4,val rows:Int=4,val positions:Map<String,Int> = emptyMap(),val freePositions:Map<String,HomePoint> = emptyMap(),val alignCards:Boolean=true) {
    fun validated()=copy(columns=columns.coerceIn(2,8),rows=rows.coerceIn(1,12),positions=positions.entries.take(128)
        .filter {it.key.length in 1..320 && it.value in 0 until 192}.associate {it.key to it.value},freePositions=freePositions.entries.take(128).filter {it.key.length in 1..320 && it.value.valid()}.associate {it.key to it.value.clamped()})
    fun encode()=validated().let {JSONObject().put("alignCards",it.alignCards).put("enabled",it.enabled).put("columns",it.columns).put("rows",it.rows).put("positions",JSONObject(it.positions)).put("freePositions",JSONObject().apply {it.freePositions.forEach {(id,p)->put(id,JSONObject().put("x",p.x).put("y",p.y))}})}
    companion object {
        fun decode(j:JSONObject?):HomeGridSettings {
            if(j==null)return HomeGridSettings()
            val p=j.optJSONObject("positions")
            val free=j.optJSONObject("freePositions")
            val coordinates=free?.keys()?.asSequence()?.take(128)?.mapNotNull {id ->
                free.optJSONObject(id)?.let {point -> HomePoint(point.optDouble("x",Double.NaN).toFloat(),point.optDouble("y",Double.NaN).toFloat()).takeIf {it.valid()}?.let {id to it}}
            }?.toMap() ?: emptyMap()
            return HomeGridSettings(j.optBoolean("enabled",false),j.optInt("columns",4),j.optInt("rows",4),p?.keys()?.asSequence()?.take(128)?.associateWith {p.optInt(it,-1)} ?: emptyMap(),coordinates,j.optBoolean("alignCards",true)).validated()
        }
    }
}
internal object HomeGrid {
    /** Preserve requested holes; only colliding/unplaced items consume the first available cells. */
    fun resolve(items:List<String>,positions:Map<String,Int>):Map<String,Int> {
        val unique=items.distinct().take(128);val result=linkedMapOf<String,Int>();val used=mutableSetOf<Int>()
        unique.forEach {id -> positions[id]?.takeIf {it in 0 until 192 && used.add(it)}?.let {result[id]=it}}
        unique.filterNot {it in result}.forEach {id ->
            val slot=(0 until 192).first {it !in used};used.add(slot);result[id]=slot
        }
        return result
    }
    fun move(settings:HomeGridSettings,items:List<String>,id:String,slot:Int,locked:Boolean):HomeGridSettings? {
        if(locked || id !in items || slot !in 0 until 192)return null
        val resolved=resolve(items,settings.positions).toMutableMap()
        val old=resolved[id] ?: return null
        val other=resolved.entries.firstOrNull {it.value==slot}?.key
        if(other!=null)resolved[other]=old
        resolved[id]=slot
        return settings.copy(positions=settings.positions+resolved,freePositions=settings.freePositions-id).validated()
    }
}
