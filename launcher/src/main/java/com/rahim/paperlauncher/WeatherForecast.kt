package com.rahim.paperlauncher

import org.json.JSONArray
import org.json.JSONObject

internal data class WeatherDay(val date:String,val minimum:Double,val maximum:Double,val code:Int) {
    fun valid():Boolean {
        if(!date.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) || !minimum.isFinite() || !maximum.isFinite() || minimum !in -100.0..70.0 || maximum !in -100.0..70.0 || minimum>maximum)return false
        return runCatching {
            val p=date.split('-').map {it.toInt()}
            java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC")).apply {
                isLenient=false;clear();set(p[0],p[1]-1,p[2]);timeInMillis
            }
            WeatherReading.decode(JSONObject().put("temperature",minimum).put("code",code).put("observed",date+"T12:00").put("fetchedAt",0))
        }.isSuccess
    }
    fun encode()=JSONObject().put("date",date).put("min",minimum).put("max",maximum).put("code",code)
    fun description()=WeatherReading(minimum,code,date+"T12:00",0,true).description()
    companion object {
        fun decode(j:JSONObject)=WeatherDay(j.getString("date"),j.getDouble("min"),j.getDouble("max"),j.getInt("code")).also {require(it.valid())}
        fun cached(array:JSONArray?):List<WeatherDay> {
            if(array==null)return emptyList()
            require(array.length()<=5)
            val result=(0 until array.length()).map {decode(array.getJSONObject(it))}
            require(result.map {it.date}.distinct().size==result.size && result.zipWithNext().all {it.first.date<it.second.date})
            return result
        }
        fun provider(root:JSONObject):List<WeatherDay> {
            val daily=root.optJSONObject("daily") ?: return emptyList()
            val units=root.getJSONObject("daily_units")
            require(units.getString("temperature_2m_min")=="°C" && units.getString("temperature_2m_max")=="°C")
            val dates=daily.getJSONArray("time");val low=daily.getJSONArray("temperature_2m_min")
            val high=daily.getJSONArray("temperature_2m_max");val codes=daily.getJSONArray("weather_code")
            require(dates.length() in 1..5 && listOf(low,high,codes).all {it.length()==dates.length()})
            val result=JSONArray()
            repeat(dates.length()) {i ->result.put(WeatherDay(dates.getString(i),low.getDouble(i),high.getDouble(i),codes.getInt(i)).encode())}
            return cached(result)
        }
    }
}
