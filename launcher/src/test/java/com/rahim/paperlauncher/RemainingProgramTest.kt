package com.rahim.paperlauncher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class RemainingProgramTest {
    @Test fun settingsSearchSupportsPersianArabicAndEnglishTerms() {
        assertEquals(4,SmartCatalog.settings("forecast").single().section)
        assertTrue(SmartCatalog.settings("يادداشت").any {it.section==11})
        assertTrue(SmartCatalog.settings("ر").isEmpty())
        assertEquals(12,SmartCatalog.destinations.map {it.section}.toSet().size)
    }
    @Test fun notesSearchFindsTextWithoutModifyingIt() {
        val notes=HomeNotes(listOf(HomeNote("a",text="شماره ۱۲۳"),HomeNote("b",title="یادداشت کار")))
        assertEquals("a",SmartCatalog.notes(notes,"123").single().id)
        assertEquals("b",SmartCatalog.notes(notes,"كار").single().id)
        assertTrue(SmartCatalog.notes(notes,"").isEmpty())
    }
    @Test fun suggestionsExcludeHiddenMissingUnlaunchedAndFutureData() {
        val u=mapOf("a" to DrawerUsage(100,1),"b" to DrawerUsage(200,5),"hidden" to DrawerUsage(300,8),"missing" to DrawerUsage(400,1),"future" to DrawerUsage(9999,1))
        assertEquals(listOf("b","a"),SmartCatalog.suggestions(listOf("a","b","hidden","none","future","a"),setOf("hidden"),u,1000))
    }
    @Test fun forecastRoundTripsAlongsideLegacyCurrentCache() {
        val old=WeatherReading(20.0,0,"2026-12-10T12:00",1000,true)
        assertTrue(WeatherReading.decode(old.encode()).forecast.isEmpty())
        val next=old.copy(forecast=listOf(WeatherDay("2026-12-10",10.0,20.0,3),WeatherDay("2026-12-11",5.0,12.0,61)))
        assertEquals(next,WeatherReading.decode(next.encode()))
        assertFalse(WeatherDay("2026-02-30",1.0,2.0,0).valid())
        assertFalse(WeatherDay("2026-12-10",30.0,20.0,0).valid())
    }
    @Test fun dailyProviderRejectsMismatchedArraysUnitsAndRepeatedDates() {
        val json="""{"daily_units":{"temperature_2m_min":"°C","temperature_2m_max":"°C"},"daily":{"time":["2026-12-10"],"temperature_2m_min":[10],"temperature_2m_max":[20],"weather_code":[61]}}"""
        assertEquals(1,WeatherDay.provider(JSONObject(json)).size)
        assertTrue(runCatching {WeatherDay.provider(JSONObject(json.replace("[20]","[]")))}.isFailure)
        assertTrue(runCatching {WeatherDay.provider(JSONObject(json.replace("°C","°F")))}.isFailure)
        val day=WeatherDay("2026-12-10",10.0,20.0,0)
        assertTrue(runCatching {WeatherDay.cached(org.json.JSONArray().put(day.encode()).put(day.encode()))}.isFailure)
    }
    @Test fun smartPanelSettingRoundTripsWithoutEnablingOnUpgrade() {
        assertFalse(LauncherSettingsStore.decode("{}").smartPanel)
        assertTrue(LauncherSettingsStore.decode(LauncherSettingsStore.encode(LauncherSettings(smartPanel=true))).smartPanel)
    }
}
