package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test

/** Source only; not executed while APK/build work is prohibited. */
class HomeGestureSettingsTest {
    @Test fun defaultsRequestTheThreeOwnerActionsWithoutGrantingAnyCapability() {
        val s=LauncherSettings()
        assertEquals("apps",s.swipeUp)
        assertEquals("notifications",s.swipeDown)
        assertEquals("lock",s.doubleTap)
        assertTrue(gestureActions.containsAll(listOf("lock","notifications")))
        assertEquals(gestureActions.toSet(),actionLabels.keys)
    }
    @Test fun oldDefaultPairMigratesButCustomizedPairIsRetained() {
        val legacy=LauncherSettingsStore.decode("""{"swipeDown":"search","doubleTap":"none"}""")
        assertEquals("notifications",legacy.swipeDown);assertEquals("lock",legacy.doubleTap)
        val custom=LauncherSettingsStore.decode("""{"swipeDown":"settings","doubleTap":"search"}""")
        assertEquals("settings",custom.swipeDown);assertEquals("search",custom.doubleTap)
    }
    @Test fun newExplicitSearchAndNoneSurviveSaveAndReload() {
        val custom=LauncherSettings(swipeDown="search",doubleTap="none")
        val decoded=LauncherSettingsStore.decode(LauncherSettingsStore.encode(custom))
        assertEquals(custom,decoded)
    }
}
