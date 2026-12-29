package com.rahim.paperlauncher

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeatherControllerAndroidTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private val city=WeatherCity("Test city","Fixture",35.0,51.0)
    private class FakeClient:WeatherClient {
        var searches=0;var reads=0;var fail=false
        override fun search(city:String):List<WeatherCity> {searches++;return listOf(WeatherCity("Test city","Fixture",35.0,51.0))}
        override fun current(city:WeatherCity,now:Long):WeatherReading {reads++;if(fail)error("offline");return WeatherReading(18.0,61,"2026-12-10T12:00",now)}
    }
    @Before @After fun clear() {
        org.junit.Assume.assumeTrue(android.os.Build.HARDWARE.contains("ranchu") || android.os.Build.HARDWARE.contains("goldfish") || android.os.Build.MODEL.contains("sdk"))
        context.getSharedPreferences("online_weather",Context.MODE_PRIVATE).edit().clear().commit()}
    @Test fun manualAndMissingConsentNeverCallService()=runBlocking {
        val client=FakeClient();val c=WeatherController(context,client)
        c.search("Tehran");c.refresh();assertEquals(0,client.searches)
        c.source(true);c.search("Tehran");assertEquals(0,client.searches)
        c.allow(true);c.search("Tehran");assertEquals(1,client.searches)
        c.select(city);c.source(false);c.refresh();assertEquals(0,client.reads)
        assertTrue(c.manualEffects);assertNull(c.effect(1000))
    }
    @Test fun cacheSurvivesFailureButStaleCacheNeverDrivesEffects()=runBlocking {
        val client=FakeClient();val c=WeatherController(context,client)
        c.source(true);c.allow(true);c.search("Tehran");c.select(city);c.refresh(1000)
        assertNull(c.effect(1001)) // Manual test override is on by default.
        c.manual(false);assertEquals("rain",c.effect(1001))
        client.fail=true;c.refresh(2000)
        assertNotNull(c.error);assertEquals(1000L,c.reading!!.fetchedAt)
        assertNull(c.effect(3_602_000))
        val restored=WeatherController(context,client)
        assertEquals(c.city,restored.city);assertEquals(c.reading,restored.reading)
        c.allow(false);assertNull(c.city);assertNull(c.reading)
        assertNull(WeatherController(context,client).city)
    }
}
