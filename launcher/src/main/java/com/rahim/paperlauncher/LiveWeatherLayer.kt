package com.rahim.paperlauncher

import androidx.compose.runtime.Composable

/** Keep rapidly changing measured geometry out of the Launcher/drawer recomposition scope. */
@Composable
internal fun LiveWeatherLayer(registry:Map<String,RainSurface>,home:Boolean,s:LauncherSettings,running:Boolean) {
    if(running)WithVisibleSurfaces(registry,home) {WeatherLayer(it,s,true)}
}

/** This restart boundary owns the snapshot read; callers must not pre-filter registry.values. */
@Composable
internal fun WithVisibleSurfaces(registry:Map<String,RainSurface>,home:Boolean,content:@Composable (List<RainSurface>)->Unit) {
    val visible=registry.values.filter {(it.id.startsWith("widget:") || it.id.startsWith("home:"))==home}
    content(visible)
}
