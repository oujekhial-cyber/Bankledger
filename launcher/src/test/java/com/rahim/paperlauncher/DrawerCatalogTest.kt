package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test

class DrawerCatalogTest {
    @Test fun persianArabicVariantsDigitsAndDiacriticsMatch() {
        assertTrue(DrawerCatalog.matches(DrawerItem("pkg/.A","ديجی‌كالا ۱۲"),"دیجیکالا ١٢"))
        assertTrue(DrawerCatalog.matches(DrawerItem("pkg/.A","ألبُوم"),"البوم"))
        assertTrue(DrawerCatalog.matches(DrawerItem("org.Example/.Camera","دوربین"),"example camera"))
        assertFalse(DrawerCatalog.matches(DrawerItem("pkg/.A","تقویم"),"دوربین"))
    }
    @Test fun searchIsCaseInsensitiveAndAllTokensMustMatch() {
        assertTrue(DrawerCatalog.matches(DrawerItem("x","Google Camera"),"CAMERA google"))
        assertFalse(DrawerCatalog.matches(DrawerItem("x","Google Camera"),"Google notes"))
    }
    @Test fun hiddenAppsNeverAppearEvenWhenQueryMatches() {
        val app=DrawerItem("hidden","Camera")
        assertTrue(DrawerCatalog.select(listOf(app),setOf("hidden"),"camera",DrawerSettings(),emptyMap()).isEmpty())
    }
    @Test fun categoryUsesAndroidMetadataAndUnknownGoesToOther() {
        assertEquals("games",DrawerCatalog.category(0));assertEquals("accessibility",DrawerCatalog.category(8))
        assertEquals("other",DrawerCatalog.category(-1));assertEquals("other",DrawerCatalog.category(999))
    }
    @Test fun searchBypassesCategoryAndQuickFiltersButNotPrivacy() {
        val apps=listOf(DrawerItem("chat","Chat",category=4),DrawerItem("game","Game",category=0))
        assertEquals(listOf("game"),DrawerCatalog.select(apps,emptySet(),"",DrawerSettings(),emptyMap(),"games").map {it.id})
        assertEquals(listOf("chat"),DrawerCatalog.select(apps,emptySet(),"chat",DrawerSettings(),emptyMap(),"games","recent").map {it.id})
    }
    @Test fun installSortingIsDescendingAndStableOnEqualDates() {
        val apps=listOf(DrawerItem("b","Beta",100),DrawerItem("a","Alpha",100),DrawerItem("n","New",200),DrawerItem("u","Unknown",0))
        assertEquals(listOf("n","a","b","u"),DrawerCatalog.select(apps,emptySet(),"",DrawerSettings(sort="install",language="en"),emptyMap()).map {it.id})
    }
    @Test fun recentAndFrequentAreDistinctAndDoNotInventUsage() {
        val apps=listOf(DrawerItem("a","A"),DrawerItem("b","B"),DrawerItem("c","C"))
        val usage=mapOf("a" to DrawerUsage(100,5),"b" to DrawerUsage(200,2))
        assertEquals(listOf("b","a"),DrawerCatalog.select(apps,emptySet(),"",DrawerSettings(),usage,quick="recent").map {it.id})
        assertEquals(listOf("a","b"),DrawerCatalog.select(apps,emptySet(),"",DrawerSettings(),usage,quick="frequent").map {it.id})
        assertEquals(3,DrawerCatalog.select(apps,emptySet(),"",DrawerSettings(),usage).size)
    }
    @Test fun duplicateComponentsDoNotDuplicateResults() {
        val item=DrawerItem("a","Alpha")
        assertEquals(listOf(item),DrawerCatalog.select(listOf(item,item),emptySet(),"",DrawerSettings(),emptyMap()))
    }
    @Test fun geometryRetainsTouchableCellsInNarrowWindows() {
        assertEquals(4,DrawerGeometry.columns(8,360f,8,true,false))
        assertEquals(8,DrawerGeometry.columns(8,800f,8,true,false))
        assertEquals(1,DrawerGeometry.columns(8,360f,8,true,true))
        assertEquals(1,DrawerGeometry.columns(8,Float.NaN,8,true,false))
        assertEquals(1,DrawerGeometry.columns(8,50f,8,true,false))
    }
}
