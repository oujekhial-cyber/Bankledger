package com.rahim.paperlauncher

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
internal fun SettingsTheme(s:LauncherSettings,content:@Composable ()->Unit) {
    val dark=when(s.settingsTheme) {"dark"->true;"light"->false;else->isSystemInDarkTheme()}
    val accent=accentColor(s.palette)
    val primary=if(dark)accent else Color(accent.red*.64f,accent.green*.64f,accent.blue*.64f)
    MaterialTheme(colorScheme=if(dark)darkColorScheme(primary=primary) else lightColorScheme(primary=primary),typography=s.typography.styles()) {
        Surface(color=MaterialTheme.colorScheme.background,content=content)
    }
}
