package com.rahim.paperlauncher

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Stable same-window destinations: pointer ownership never crosses a dialog or screen switch. */
@Composable
internal fun DrawerDropTargets(drag:DrawerDragController,s:LauncherSettings,count:Int) {
    Row(Modifier.fillMaxWidth().height(72.dp).padding(horizontal=12.dp,vertical=4.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf(DrawerTargetKind.HOME,DrawerTargetKind.DOCK).forEach {kind ->
            val target=DrawerTarget(kind,"destination")
            val unavailable=if(kind==DrawerTargetKind.HOME)s.homeLocked else s.dock.locked || !s.dock.enabled || count>=DockAdmission.limit(s.dock)
            val title=if(kind==DrawerTargetKind.HOME)"افزودن به صفحهٔ خانه" else if(count>=DockAdmission.limit(s.dock))"داک پر است ($count/${DockAdmission.limit(s.dock)})" else "افزودن به داک ($count/${DockAdmission.limit(s.dock)})"
            Surface(modifier=Modifier.weight(1f).fillMaxHeight().testTag(if(kind==DrawerTargetKind.HOME)"drawer-drop-home" else "drawer-drop-dock")
                .drawerTarget(drag,target).drawerDragFeedback(drag,target,true)
                .border(1.dp,if(unavailable)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,RoundedCornerShape(12.dp)),shape=RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(6.dp),verticalArrangement=Arrangement.Center) {
                    Text(title,style=MaterialTheme.typography.labelMedium)
                    Text(if(unavailable)"قفل یا ظرفیت تکمیل است" else "برنامه را نگه دارید، بکشید و اینجا رها کنید",style=MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
