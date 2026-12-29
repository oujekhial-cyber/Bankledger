package com.rahim.paperlauncher

import org.json.JSONObject
import java.util.TimeZone

internal data class ClockSettings(val style:String="digital",val zone:String="system",val calendar:String="gregorian",val language:String="system",val theme:String="plain",val position:HomePoint=HomePoint(.5f,0f),val page:Int=0,val widthPercent:Int=90,val heightDp:Int=190,val showWeekday:Boolean=true) {
    fun validated()=copy(style=style.takeIf {it in listOf("digital","analog")} ?: "digital",zone=zone.takeIf {it=="system" || it in zones} ?: "system",
        calendar=calendar.takeIf {it in listOf("gregorian","persian")} ?: "gregorian",language=language.takeIf {it in listOf("system","fa","en")} ?: "system",
        theme=theme.takeIf {it in themes(if(style=="analog")"analog" else "digital")} ?: themes(if(style=="analog")"analog" else "digital").first(),position=position.takeIf {it.valid()}?.clamped() ?: HomePoint(.5f,0f),
        page=page.coerceIn(0,4),widthPercent=widthPercent.coerceIn(35,100),heightDp=heightDp.coerceIn(100,400))
    fun encode()=validated().let {JSONObject().put("style",it.style).put("zone",it.zone).put("calendar",it.calendar).put("language",it.language).put("theme",it.theme).put("x",it.position.x).put("y",it.position.y).put("page",it.page).put("widthPercent",it.widthPercent).put("heightDp",it.heightDp).put("showWeekday",it.showWeekday)}
    companion object {
        fun themes(style:String)=if(style=="analog")listOf("classic","minimal","dial") else listOf("plain","stacked","panel","mono")
        val themeLabels=mapOf("plain" to "دیجیتال ساده","stacked" to "دیجیتال ستونی","panel" to "دیجیتال پنلی","mono" to "دیجیتال مینیمال","classic" to "عقربه‌ای کلاسیک","minimal" to "عقربه‌ای خلوت","dial" to "عقربه‌ای با صفحهٔ مدرج")
        val zones:Set<String> by lazy {TimeZone.getAvailableIDs().toSet()}
        fun decode(j:JSONObject?)=if(j==null)ClockSettings() else ClockSettings(j.optString("style","digital"),j.optString("zone","system"),j.optString("calendar","gregorian"),j.optString("language","system"),j.optString("theme","plain"),HomePoint(j.optDouble("x",.5).toFloat(),j.optDouble("y",0.0).toFloat()),j.optInt("page",0),j.optInt("widthPercent",90),j.optInt("heightDp",190),j.optBoolean("showWeekday",true)).validated()
    }
}
