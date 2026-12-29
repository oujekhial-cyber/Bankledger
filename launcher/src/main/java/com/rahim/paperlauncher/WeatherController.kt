package com.rahim.paperlauncher

import android.content.Context
import androidx.compose.runtime.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Private opt-in state is deliberately excluded from layout backup/restore. No background jobs. */
internal class WeatherController(context:Context,private val client:WeatherClient=OpenMeteoClient()) {
    private val prefs=context.getSharedPreferences("online_weather",Context.MODE_PRIVATE)
    var online by mutableStateOf(prefs.getBoolean("online",false));private set
    var consent by mutableStateOf(prefs.getBoolean("consent",false));private set
    var manualEffects by mutableStateOf(prefs.getBoolean("manualEffects",true));private set
    var city by mutableStateOf(runCatching {WeatherCity.decode(JSONObject(prefs.getString("city",null) ?: ""))}.getOrNull());private set
    var reading by mutableStateOf(runCatching {WeatherReading.decode(JSONObject(prefs.getString("reading",null) ?: ""))}.getOrNull());private set
    var results by mutableStateOf(emptyList<WeatherCity>());private set
    var busy by mutableStateOf(false);private set
    var error by mutableStateOf<String?>(null);private set
    private var epoch=0
    private fun invalidate() {epoch++;busy=false;results=emptyList();error=null}
    fun source(value:Boolean) {invalidate();online=value;prefs.edit().putBoolean("online",value).apply()}
    fun allow(value:Boolean) {
        invalidate();consent=value
        if(!value) {city=null;reading=null;prefs.edit().remove("city").remove("reading").apply()}
        prefs.edit().putBoolean("consent",value).apply()
    }
    fun manual(value:Boolean) {manualEffects=value;prefs.edit().putBoolean("manualEffects",value).apply()}
    fun select(value:WeatherCity) {
        if(!online || !consent || !value.valid() || value !in results)return
        invalidate();city=value;reading=null
        prefs.edit().putString("city",value.encode().toString()).remove("reading").apply()
    }
    fun effect(now:Long):String?=if(online && consent && !manualEffects && city!=null && reading?.fresh(now)==true)reading?.effect() else null
    suspend fun search(query:String) {
        if(!online || !consent || busy)return
        if(query.trim().length !in 2..80) {error="نام شهر باید ۲ تا ۸۰ نویسه باشد.";return}
        val token=++epoch;busy=true;error=null;results=emptyList()
        try {
            val found=withContext(Dispatchers.IO) {client.search(query.trim())}
            if(token==epoch && online && consent) {results=found;if(found.isEmpty())error="شهری پیدا نشد؛ نام دقیق‌تر را امتحان کنید."}
        } catch(e:CancellationException) {throw e}
        catch(e:Exception) {if(token==epoch)error="جست‌وجو انجام نشد؛ اتصال یا سرویس را بررسی کنید."}
        finally {if(token==epoch)busy=false}
    }
    suspend fun refresh(now:Long=System.currentTimeMillis()) {
        val selected=city ?: return
        if(!online || !consent || busy)return
        val token=++epoch;busy=true;error=null
        try {
            val next=withContext(Dispatchers.IO) {client.current(selected,now)}
            if(token==epoch && online && consent && city==selected) {
                reading=next;prefs.edit().putString("reading",next.encode().toString()).apply()
            }
        } catch(e:CancellationException) {throw e}
        catch(e:Exception) {if(token==epoch)error="دریافت انجام نشد؛ دادهٔ قبلی (در صورت وجود) حفظ شد. برای تلاش دوباره دکمهٔ دریافت را بزنید."}
        finally {if(token==epoch)busy=false}
    }
}
