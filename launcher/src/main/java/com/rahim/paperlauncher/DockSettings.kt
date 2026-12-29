package com.rahim.paperlauncher

import org.json.JSONObject

/** Separate presentation settings: never changes Home/Drawer geometry or stored dock membership. */
internal data class DockSettings(
    val enabled:Boolean=true,
    val rows:Int=1,
    val iconSize:Int=34,
    val cellWidth:Int=64,
    val cellHeight:Int=60,
    val gap:Int=8,
    val widthPercent:Int=100,
    val opacity:Float=1f,
    val corner:Int=14
) {
    fun validated()=copy(rows=rows.coerceIn(1,3),iconSize=iconSize.coerceIn(24,56),
        cellWidth=cellWidth.coerceIn(56,100),cellHeight=cellHeight.coerceIn(52,96),
        gap=gap.coerceIn(4,20),widthPercent=widthPercent.coerceIn(50,100),
        opacity=if(opacity.isFinite())opacity.coerceIn(.15f,1f) else 1f,corner=corner.coerceIn(0,28))
    fun encode():JSONObject {
        val s=validated()
        return JSONObject().put("enabled",s.enabled).put("rows",s.rows).put("iconSize",s.iconSize)
            .put("cellWidth",s.cellWidth).put("cellHeight",s.cellHeight).put("gap",s.gap)
            .put("widthPercent",s.widthPercent).put("opacity",s.opacity).put("corner",s.corner)
    }
    companion object {
        fun decode(json:JSONObject?):DockSettings {
            if(json==null)return DockSettings()
            return DockSettings(json.optBoolean("enabled",true),json.optInt("rows",1),
                json.optInt("iconSize",34),json.optInt("cellWidth",64),json.optInt("cellHeight",60),
                json.optInt("gap",8),json.optInt("widthPercent",100),json.optDouble("opacity",1.0).toFloat(),
                json.optInt("corner",14)).validated()
        }
    }
}
