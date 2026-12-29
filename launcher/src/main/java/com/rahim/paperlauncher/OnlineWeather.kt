package com.rahim.paperlauncher

import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

internal data class WeatherCity(val name:String,val region:String,val latitude:Double,val longitude:Double) {
    fun valid()=name.isNotBlank() && name.length<=120 && region.length<=200 && latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0
    fun encode()=JSONObject().put("name",name).put("region",region).put("lat",latitude).put("lon",longitude)
    companion object {
        fun decode(j:JSONObject):WeatherCity=WeatherCity(j.getString("name"),j.optString("region"),j.getDouble("lat"),j.getDouble("lon")).also {require(it.valid())}
    }
}
internal data class WeatherReading(val temperature:Double,val code:Int,val observed:String,val fetchedAt:Long,val day:Boolean=false,val forecast:List<WeatherDay> = emptyList()) {
    fun fresh(now:Long)=fetchedAt<=now && now-fetchedAt<=60*60*1000L
    fun description():String=when(code) {
        0 -> "صاف";1 -> "عمدتاً صاف";2 -> "نیمه‌ابری";3 -> "ابری"
        45,48 -> "مه";51,53,55 -> "نم‌نم باران";56,57,66,67 -> "بارش یخ‌زن"
        61,63,65,80,81,82 -> "باران";71,73,75,77,85,86 -> "برف"
        95,96,99 -> "رعدوبرق";else -> "وضعیت پشتیبانی‌نشده"
    }
    fun effect():String?=when(code) {
        0,1 -> if(day)"sunny" else null
        45,48 -> "fog"
        51,53,55,56,57,61,63,65,66,67,80,81,82 -> "rain"
        71,73,75,77,85,86 -> "snow"
        95,96,99 -> "storm"
        else -> null
    }
    fun encode()=JSONObject().put("temperature",temperature).put("code",code).put("observed",observed).put("fetchedAt",fetchedAt).put("day",day).put("forecast",JSONArray().also {a -> forecast.forEach {a.put(it.encode())}})
    companion object {
        fun decode(j:JSONObject):WeatherReading=WeatherReading(j.getDouble("temperature"),j.getInt("code"),j.getString("observed"),j.getLong("fetchedAt"),j.optBoolean("day",false),WeatherDay.cached(j.optJSONArray("forecast"))).also {
            require(it.temperature.isFinite() && it.temperature in -100.0..70.0 && it.code in setOf(0,1,2,3,45,48,51,53,55,56,57,61,63,65,66,67,71,73,75,77,80,81,82,85,86,95,96,99) && it.observed.matches(Regex("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}(:\\d{2})?")) && it.fetchedAt>=0)
        }
    }
}
internal object OpenMeteoCodec {
    fun cities(text:String):List<WeatherCity> {
        val list=JSONObject(text).optJSONArray("results") ?: JSONArray()
        return (0 until minOf(list.length(),5)).mapNotNull {i ->runCatching {
            val j=list.getJSONObject(i)
            WeatherCity(j.getString("name").take(120),listOf(j.optString("admin1"),j.optString("country")).filter {it.isNotBlank()}.joinToString(", ").take(200),j.getDouble("latitude"),j.getDouble("longitude")).also {require(it.valid())}
        }.getOrNull()}
    }
    fun reading(text:String,now:Long):WeatherReading {
        val root=JSONObject(text)
        require(root.getJSONObject("current_units").getString("temperature_2m")=="°C")
        val c=root.getJSONObject("current")
        require(c.getInt("is_day") in 0..1)
        return WeatherReading.decode(JSONObject().put("forecast",JSONArray().also {a -> WeatherDay.provider(root).forEach {a.put(it.encode())}}).put("temperature",c.getDouble("temperature_2m")).put("code",c.getInt("weather_code")).put("observed",c.getString("time")).put("fetchedAt",now).put("day",c.getInt("is_day")==1))
    }
}
internal interface WeatherClient {
    fun search(city:String):List<WeatherCity>
    fun current(city:WeatherCity,now:Long):WeatherReading
}
/** Fixed HTTPS endpoints, redirects refused, finite response/time budgets; never requests GPS. */
internal class OpenMeteoClient:WeatherClient {
    override fun search(city:String):List<WeatherCity> {
        require(city.trim().length in 2..80)
        return OpenMeteoCodec.cities(get("https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(city.trim(),"UTF-8")}&count=5&language=fa&format=json"))
    }
    override fun current(city:WeatherCity,now:Long):WeatherReading {
        require(city.valid())
        return OpenMeteoCodec.reading(get("https://api.open-meteo.com/v1/forecast?latitude=${city.latitude}&longitude=${city.longitude}&current=temperature_2m,weather_code,is_day&daily=temperature_2m_min,temperature_2m_max,weather_code&timezone=auto&forecast_days=5"),now)
    }
    private fun get(address:String):String {
        val url=URL(address)
        require(url.protocol=="https" && url.host in setOf("api.open-meteo.com","geocoding-api.open-meteo.com"))
        val c=url.openConnection() as HttpsURLConnection
        c.connectTimeout=8000;c.readTimeout=8000;c.instanceFollowRedirects=false
        try {
            require(c.responseCode==200) {"Weather service unavailable"}
            require(c.contentLengthLong<=256*1024) {"Weather response too large"}
            return c.inputStream.use {input ->
                val output=java.io.ByteArrayOutputStream();val buffer=ByteArray(4096)
                val deadline=System.nanoTime()+12_000_000_000L
                while(true) {
                    require(System.nanoTime()<deadline) {"Weather response timed out"}
                    val n=input.read(buffer);if(n<0)break
                    require(output.size()+n<=256*1024) {"Weather response too large"};output.write(buffer,0,n)
                }
                output.toString("UTF-8")
            }
        } finally {c.disconnect()}
    }
}
