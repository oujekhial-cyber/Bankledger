package com.rahim.paperlauncher

import org.junit.Assert.*
import org.junit.Test

class LauncherSettingsTest {
    @Test fun defaultsRoundTrip() {
        val settings=LauncherSettings()
        assertEquals(settings,LauncherSettingsStore.decode(LauncherSettingsStore.encode(settings)))
    }
    @Test fun changedSettingsRoundTrip() {
        val settings=LauncherSettings(columns=5,iconSize=48,drawerBlur=24,hidden=setOf("pkg/.A"),pinned=listOf("pkg/.B"),
            swipeUp="settings",clock24=false,showLabels=false,slant=-.18f,palette="forest").validated()
        assertEquals(settings,LauncherSettingsStore.decode(LauncherSettingsStore.encode(settings)))
    }
    @Test fun extremeValuesAreClampedAndPinnedAppsStayUniqueVisible() {
        val settings=LauncherSettings(columns=-4,iconSize=999,drawerBlur=999,intensity=Float.NaN,
            speed=Float.POSITIVE_INFINITY,slant=-999f,hidden=setOf("hidden"),pinned=listOf("a","a","hidden"),
            swipeUp="unsafe",palette="unknown").validated()
        assertEquals(2,settings.columns)
        assertEquals(56,settings.iconSize)
        assertEquals(25,settings.drawerBlur)
        assertEquals(.6f,settings.intensity,.001f)
        assertEquals(1f,settings.speed,.001f)
        assertEquals(-.35f,settings.slant,.001f)
        assertEquals(listOf("a"),settings.pinned)
        assertEquals("apps",settings.swipeUp)
        assertEquals("rose",settings.palette)
    }
    @Test fun incompleteBackupUsesDefaults() {
        assertEquals(LauncherSettings(),LauncherSettingsStore.decode("{}"))
    }
    @Test(expected=IllegalArgumentException::class) fun rejectsUnknownVersion() {
        LauncherSettingsStore.decode("{\"version\":999}")
    }
    @Test fun backupSupportsMoreThanEightPinnedApps() {
        assertEquals(9,LauncherSettingsStore.decode("{\"pinned\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\",\"7\",\"8\",\"9\"]}").pinned.size)
    }
    @Test fun largerWorkspaceStillHasBoundedShortcutsAndContrast() {
        val settings=LauncherSettings(pinned=List(100){"pkg/.A$it"},rainContrast=Float.NaN,iconPack="../../bad").validated()
        assertEquals(64,settings.pinned.size)
        assertEquals(1.25f,settings.rainContrast,.001f)
        assertEquals("",settings.iconPack)
    }

    @Test fun capsuleIsDefaultForNewAndExistingSettings() {
        assertEquals("capsule",LauncherSettings().visualStyle)
        assertEquals("capsule",LauncherSettingsStore.decode("{\"columns\":5}").visualStyle)
        assertEquals("capsule",LauncherSettings(visualStyle="unknown").validated().visualStyle)
    }
    @Test fun classicSelectionPersistsAndItsLayoutIsNotOverwritten() {
        val saved=LauncherSettings(visualStyle="classic",columns=5,cardHeight=80,iconSize=40)
        val restored=LauncherSettingsStore.decode(LauncherSettingsStore.encode(saved))
        assertEquals(saved,restored)
        assertEquals(saved,saved.cardPresentation())
        val capsule=saved.copy(visualStyle="capsule").cardPresentation()
        assertEquals(1,capsule.columns)
        assertEquals(48,capsule.cardHeight)
        assertEquals(24,capsule.corner)
        assertEquals(5,saved.copy(visualStyle="capsule").copy(visualStyle="classic").columns)
    }

}
