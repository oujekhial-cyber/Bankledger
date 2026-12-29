package com.rahim.paperlauncher

internal object DockAdmission {
    fun limit(settings:DockSettings)=settings.validated().let {(it.rows*it.visibleColumns).coerceIn(1,DockLayout.CAPACITY)}
    fun canAdd(items:List<String>,id:String,settings:DockSettings)=id in items || items.size<limit(settings)
}
internal enum class DrawerDestination { HOME,DOCK }
/** Drawer additions copy shortcuts; they never remove an existing Home or Dock shortcut. */
internal object DrawerDrops {
    fun plan(s:LauncherSettings,w:WorkspaceSnapshot,id:String,destination:DrawerDestination,page:Int,available:Set<String>):DockTransferPlan? {
        if(id !in available || id in s.hidden || id.length !in 1..300 || id.startsWith(DOCK_FOLDER_PREFIX) || id.startsWith("widget:"))return null
        return when(destination) {
            DrawerDestination.HOME -> {
                if(s.homeLocked || page !in 0 until w.pages || (id !in s.pinned && s.pinned.size>=64))return null
                DockTransferPlan(s.copy(pinned=(s.pinned+id).distinct()).validated(),w.copy(assignments=w.assignments+(id to page),folders=w.folders.map {it.copy(members=it.members-id)}))
            }
            DrawerDestination.DOCK -> {
                if(s.dock.locked || !s.dock.enabled || !DockAdmission.canAdd(w.dock,id,s.dock))return null
                if(id in w.dock)return DockTransferPlan(s,w)
                val next=DockContent(w.dock,w.dockFolders).insert(id)
                if(id !in next.items)return null
                DockTransferPlan(s,w.copy(dock=next.items,dockFolders=next.folders))
            }
        }
    }
}
