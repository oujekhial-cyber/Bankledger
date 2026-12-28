package com.rahim.paperlauncher
import org.junit.Assert.*
import org.junit.Test
class InteractionTest {
    @Test fun sectionNormalizationHandlesPersianAndSymbols() {
        assertEquals("ی",appSection("يادداشت"));assertEquals("ک",appSection("كتاب"));assertEquals("#",appSection("123"));assertEquals("F",appSection(" fasa"))
    }
    @Test fun alphabetMappingAndHeaderOffsetsStayWithinSections() {
        assertEquals(0,alphabetIndex(-30f,500f,26))
        assertEquals(25,alphabetIndex(600f,500f,26))
        assertEquals(13,alphabetIndex(250f,500f,26))
        assertEquals(0,alphabetIndex(Float.NaN,0f,0))
        assertEquals(listOf(0,2,6),sectionOffsets(listOf(2,7,1),3))
    }
    @Test fun widgetReorderingAndWidthAreBounded() {
        assertEquals(2,widgetReorderTarget(0,300f,120,3))
        assertEquals(0,widgetReorderTarget(2,-1000f,120,3))
        assertEquals(1,widgetReorderTarget(1,20f,120,3))
        assertEquals(1f,widgetWidth(Float.NaN),.001f)
        assertEquals(.35f,widgetWidth(-3f),.001f)
    }
}
