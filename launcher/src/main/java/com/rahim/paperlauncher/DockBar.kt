package com.rahim.paperlauncher

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Uses the same renderer in Home and settings; preview surfaces never enter the weather registry. */
@Composable
internal fun DockBar(apps:List<AppEntry>,settings:LauncherSettings,workspace:WorkspaceStore,
    surfaces:MutableMap<String,RainSurface>,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,preview:Boolean=false) {
    val config=settings.dock.validated()
    val byId=remember(apps) {apps.associateBy {it.component.flattenToString()}}
    val entries=workspace.dock.filterNot {it in settings.hidden}.mapNotNull {byId[it]}
    // Keep unavailable apps in storage: loading or temporarily missing profiles must not destroy layout.
    if(!config.enabled || entries.isEmpty()) {
        if(preview) Text(if(!config.enabled)"داک مخفی است؛ میان‌برها محفوظ‌اند." else "داک هنوز میان‌بر قابل‌نمایش ندارد.",
            style=MaterialTheme.typography.bodySmall,modifier=Modifier.testTag("dock-preview-empty"))
        return
    }
    val presentation=settings.copy(showLabels=false,iconSize=config.iconSize,cardHeight=config.cellHeight,
        cardOpacity=config.opacity,corner=config.corner,gap=config.gap)
    Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
        Row(Modifier.fillMaxWidth(config.widthPercent/100f).testTag(if(preview)"dock-preview" else "home-dock")
            .semantics {contentDescription=if(preview)"پیش‌نمایش داک" else "داک برنامه‌ها"}
            .horizontalScroll(rememberScrollState()).padding(horizontal=14.dp,vertical=8.dp),
            horizontalArrangement=Arrangement.spacedBy(config.gap.dp)) {
            entries.chunked(config.rows).forEach {column ->
                Column(verticalArrangement=Arrangement.spacedBy(config.gap.dp)) {
                    column.forEach {app ->
                        androidx.compose.runtime.key(app.component.flattenToString()) {
                            Box(Modifier.width(config.cellWidth.dp)) {
                                AppCard(app,presentation,surfaces,onOpen,onMenu,home=true,
                                    surfacePrefix="home:dock:")
                            }
                        }
                    }
                }
            }
        }
    }
}
