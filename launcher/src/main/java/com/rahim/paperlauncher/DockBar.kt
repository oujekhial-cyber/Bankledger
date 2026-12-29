package com.rahim.paperlauncher

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** First functional dock slice: existing visual tokens, own surfaces and persistent ordered shortcuts. */
@Composable
internal fun DockBar(apps:List<AppEntry>,settings:LauncherSettings,workspace:WorkspaceStore,
    surfaces:MutableMap<String,RainSurface>,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit) {
    val byId=remember(apps) {apps.associateBy {it.component.flattenToString()}}
    val entries=workspace.dock.filterNot {it in settings.hidden}.mapNotNull {byId[it]}
    // Keep unavailable apps in storage: loading or temporarily missing profiles must not destroy layout.
    if(entries.isEmpty()) return
    Row(Modifier.fillMaxWidth().testTag("home-dock").semantics {contentDescription="داک برنامه‌ها"}
        .horizontalScroll(rememberScrollState()).padding(horizontal=14.dp,vertical=8.dp),
        horizontalArrangement=Arrangement.spacedBy(settings.gap.dp)) {
        entries.forEach {app ->
            androidx.compose.runtime.key(app.component.flattenToString()) {
                Box(Modifier.width(64.dp)) {
                    AppCard(app,settings.copy(showLabels=false),surfaces,onOpen,onMenu,
                        home=true,surfacePrefix="home:dock:")
                }
            }
        }
    }
}
