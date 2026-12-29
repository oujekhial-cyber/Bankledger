package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class OnlineWeatherTest {
    @Test fun cityParsingIsBoundedAndRejectsInvalidCoordinates() {
        val json="""{"results":[{"name":"Tehran","country":"Iran","latitude":35.7,"longitude":51.4},{"name":"bad","latitude":999,"longitude":0}]}"""
        val cities=OpenMeteoCodec.cities(json)
        assertEquals(1,cities.size);assertEquals("Tehran",cities.single().name)
        assertEquals(cities.single(),WeatherCity.decode(cities.single().encode()))
        assertTrue(OpenMeteoCodec.cities("{}").isEmpty())
    }
    @Test fun realCurrentFieldsAndUnitsAreRequired() {
        val data="""{"current_units":{"temperature_2m":"°C"},"current":{"temperature_2m":18.5,"weather_code":61,"is_day":1,"time":"2026-12-10T12:15"}}"""
        val reading=OpenMeteoCodec.reading(data,100)
        assertEquals(18.5,reading.temperature,0.0);assertEquals("rain",reading.effect())
        assertEquals(reading,WeatherReading.decode(reading.encode()))
        assertTrue(runCatching {OpenMeteoCodec.reading(data.replace("°C","°F"),100)}.isFailure)
        assertTrue(runCatching {OpenMeteoCodec.reading("{}",100)}.isFailure)
        assertTrue(runCatching {OpenMeteoCodec.reading(data.replace(":61",":999"),100)}.isFailure)
    }
    @Test fun staleFutureAndCloudyConditionsNeverPretendToBeCurrentSunshine() {
        val r=WeatherReading(20.0,3,"2026-12-10T12:00",1000)
        assertNull(r.copy(code=0,day=false).effect());assertEquals("sunny",r.copy(code=0,day=true).effect())
        assertNull(r.effect());assertFalse(r.fresh(999));assertFalse(r.fresh(3_602_000));assertTrue(r.fresh(1001))
        assertEquals("snow",r.copy(code=75).effect());assertEquals("storm",r.copy(code=95).effect())
        assertTrue(runCatching {WeatherReading.decode(JSONObject("""{"temperature":1000,"code":0,"observed":"bad","fetchedAt":1}"""))}.isFailure)
    }
}
