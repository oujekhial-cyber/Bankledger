package com.rahim.paperlauncher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class DockSettingsTest {
    @Test fun oldSettingsKeepDockDefaults() {
        assertEquals(DockSettings(),LauncherSettingsStore.decode("{}").dock)
    }
    @Test fun independentSettingsRoundTrip() {
        val settings=LauncherSettings(columns=4,iconSize=40,gap=12,
            dock=DockSettings(false,3,48,88,80,16,75,.45f,24,visibleColumns=3,background="glass",backgroundColor=0xff334455.toInt(),backgroundOpacity=.4f,panelCorner=32,blur=22,autoHide=true,hideSeconds=12,animationMs=140,locked=true,showLabels=true,language="en"))
        assertEquals(settings,LauncherSettingsStore.decode(LauncherSettingsStore.encode(settings)))
        assertEquals(40,settings.iconSize)
        assertEquals(12,settings.gap)
    }
    @Test fun untrustedGeometryAndNonFiniteOpacityAreClamped() {
        val settings=DockSettings(rows=99,iconSize=-1,cellWidth=1,cellHeight=999,gap=-20,
            widthPercent=1,opacity=Float.NaN,corner=99).validated()
        assertEquals(DockSettings(true,3,24,56,96,4,50,1f,28),settings)
        assertEquals(1f,DockSettings(opacity=Float.POSITIVE_INFINITY).validated().opacity,0f)
        assertEquals(.15f,DockSettings(opacity=-5f).validated().opacity,0f)
    }
    @Test fun partialSettingsUseDefaultsAndClamp() {
        val settings=DockSettings.decode(JSONObject("""{"rows":-3,"iconSize":999,"enabled":false}"""))
        assertEquals(DockSettings(enabled=false,iconSize=56),settings)
    }
    @Test fun restoringDockDefaultsDoesNotChangeOtherSettings() {
        val original=LauncherSettings(columns=5,iconSize=48,pinned=listOf("app"),dock=DockSettings(rows=3))
        val reset=original.copy(dock=DockSettings())
        assertEquals(original.copy(dock=DockSettings()),reset)
        assertEquals(original.pinned,reset.pinned)
        assertEquals(original.columns,reset.columns)
    }
}
