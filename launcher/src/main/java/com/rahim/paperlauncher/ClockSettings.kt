package com.rahim.paperlauncher

import org.json.JSONObject
import java.util.TimeZone

internal data class ClockSettings(val style:String="digital",val zone:String="system",val calendar:String="gregorian",val language:String="system") {
    fun validated()=copy(style=style.takeIf {it in listOf("digital","analog")} ?: "digital",zone=zone.takeIf {it=="system" || it in zones} ?: "system",
        calendar=calendar.takeIf {it in listOf("gregorian","persian")} ?: "gregorian",language=language.takeIf {it in listOf("system","fa","en")} ?: "system")
    fun encode()=validated().let {JSONObject().put("style",it.style).put("zone",it.zone).put("calendar",it.calendar).put("language",it.language)}
    companion object {
        val zones:Set<String> by lazy {TimeZone.getAvailableIDs().toSet()}
        fun decode(j:JSONObject?)=if(j==null)ClockSettings() else ClockSettings(j.optString("style","digital"),j.optString("zone","system"),j.optString("calendar","gregorian"),j.optString("language","system")).validated()
    }
}
