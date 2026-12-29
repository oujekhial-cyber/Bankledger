package com.rahim.paperlauncher

import org.json.JSONObject

/** Independent, bounded presentation. Geometry changes never truncate stored shortcuts or folders. */
internal data class DockSettings(
    val enabled:Boolean=true,val rows:Int=1,val iconSize:Int=34,val cellWidth:Int=64,
    val cellHeight:Int=60,val gap:Int=8,val widthPercent:Int=100,val opacity:Float=1f,val corner:Int=14,
    val visibleColumns:Int=5,val background:String="none",val backgroundColor:Int=0xff1c202c.toInt(),
    val backgroundOpacity:Float=.65f,val panelCorner:Int=24,val blur:Int=16,
    val autoHide:Boolean=false,val hideSeconds:Int=8,val animationMs:Int=220,val locked:Boolean=false,
    val showLabels:Boolean=false,val language:String="fa"
) {
    fun validated()=copy(language=language.takeIf {it in listOf("fa","en")} ?: "fa",rows=rows.coerceIn(1,3),iconSize=iconSize.coerceIn(24,56),
        cellWidth=cellWidth.coerceIn(56,100),cellHeight=cellHeight.coerceIn(52,96),gap=gap.coerceIn(4,20),
        widthPercent=widthPercent.coerceIn(50,100),opacity=opacity.safe(1f,.15f,1f),corner=corner.coerceIn(0,28),
        visibleColumns=visibleColumns.coerceIn(1,8),background=background.takeIf {it in listOf("none","color","glass")} ?: "none",
        backgroundOpacity=backgroundOpacity.safe(.65f,0f,1f),panelCorner=panelCorner.coerceIn(0,48),blur=blur.coerceIn(0,25),
        hideSeconds=hideSeconds.coerceIn(3,30),animationMs=animationMs.coerceIn(0,600))
    fun encode():JSONObject {
        val s=validated()
        return JSONObject().put("bottomPreset",1).put("enabled",s.enabled).put("rows",s.rows).put("iconSize",s.iconSize)
            .put("cellWidth",s.cellWidth).put("cellHeight",s.cellHeight).put("gap",s.gap)
            .put("widthPercent",s.widthPercent).put("opacity",s.opacity).put("corner",s.corner)
            .put("visibleColumns",s.visibleColumns).put("background",s.background).put("backgroundColor",s.backgroundColor)
            .put("backgroundOpacity",s.backgroundOpacity).put("panelCorner",s.panelCorner).put("blur",s.blur)
            .put("autoHide",s.autoHide).put("hideSeconds",s.hideSeconds).put("animationMs",s.animationMs)
            .put("locked",s.locked).put("showLabels",s.showLabels).put("language",s.language)
    }
    companion object {
        fun decode(json:JSONObject?):DockSettings {
            if(json==null)return DockSettings()
            val d=DockSettings()
            val parsed=DockSettings(enabled=json.optBoolean("enabled",true),rows=json.optInt("rows",1),
                iconSize=json.optInt("iconSize",34),cellWidth=json.optInt("cellWidth",64),cellHeight=json.optInt("cellHeight",60),
                gap=json.optInt("gap",8),widthPercent=json.optInt("widthPercent",100),opacity=json.optDouble("opacity",1.0).toFloat(),
                corner=json.optInt("corner",14),visibleColumns=json.optInt("visibleColumns",5),background=json.optString("background","none"),
                backgroundColor=json.optInt("backgroundColor",d.backgroundColor),backgroundOpacity=json.optDouble("backgroundOpacity",.65).toFloat(),
                panelCorner=json.optInt("panelCorner",24),blur=json.optInt("blur",16),autoHide=json.optBoolean("autoHide",false),
                hideSeconds=json.optInt("hideSeconds",8),animationMs=json.optInt("animationMs",220),locked=json.optBoolean("locked",false),
                showLabels=json.optBoolean("showLabels",false),language=json.optString("language","fa")).validated()
            return if(json.optInt("bottomPreset",0)<1)parsed.copy(rows=1,visibleColumns=5,widthPercent=100) else parsed
        }
    }
}
private fun Float.safe(default:Float,min:Float,max:Float)=if(isFinite())coerceIn(min,max) else default
