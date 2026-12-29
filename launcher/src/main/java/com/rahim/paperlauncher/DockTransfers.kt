package com.rahim.paperlauncher

import java.util.UUID

internal data class DockTransferPlan(val settings:LauncherSettings,val workspace:WorkspaceSnapshot)
/** Validate capacity before changing either container. Plans can be durably journaled as one operation. */
internal object DockTransfers {
    fun toHome(s:LauncherSettings,w:WorkspaceSnapshot,id:String,page:Int,folderId:String=UUID.randomUUID().toString()):DockTransferPlan? {
        if(s.homeLocked || s.dock.locked || id !in w.dock)return null
        val content=DockContent(w.dock,w.dockFolders)
        val folder=content.folder(id)
        val members=folder?.members ?: listOf(id)
        val pins=(s.pinned+members).distinct()
        if(pins.size>64 || (folder!=null && w.folders.size>=30))return null
        val next=content.remove(id)
        val targetPage=page.coerceIn(0,w.pages-1)
        val folders=if(folder!=null)w.folders.map {it.copy(members=it.members-members.toSet())}+
            HomeFolder(folderId,folder.name,targetPage,members) else w.folders.map {it.copy(members=it.members-id)}
        val assignments=if(folder==null)w.assignments+(id to targetPage) else w.assignments
        return DockTransferPlan(s.copy(pinned=pins).validated(),w.copy(assignments=assignments,folders=folders,dock=next.items,dockFolders=next.folders))
    }
    fun toDock(s:LauncherSettings,w:WorkspaceSnapshot,id:String,target:String?,folderId:String=UUID.randomUUID().toString()):DockTransferPlan? {
        if(s.homeLocked || s.dock.locked)return null
        val content=DockContent(w.dock,w.dockFolders)
        val sourceFolder=if(id.startsWith("home-folder:"))w.folders.firstOrNull {it.id==id.removePrefix("home-folder:")} ?: return null else null
        val members=sourceFolder?.members ?: listOf(id)
        if(sourceFolder==null && id !in s.pinned)return null
        val targetFolder=target?.let(content::folder)
        if(targetFolder==null && id !in content.items && content.items.size>=DockAdmission.limit(s.dock))return null
        var next=content
        if(sourceFolder!=null) {
            if(targetFolder!=null) {
                if((targetFolder.members+members).distinct().size>64)return null
                members.forEach {next=next.addMember(targetFolder.key,it)}
            } else {
                if(content.items.size>=DockLayout.CAPACITY)return null
                next=next.createFolder(folderId,sourceFolder.name,emptyList())
                val key=DOCK_FOLDER_PREFIX+folderId
                if(key !in next.items)return null
                members.forEach {next=next.addMember(key,it)}
            }
        } else if(targetFolder!=null) {
            if(id !in targetFolder.members && targetFolder.members.size>=64)return null
            next=next.addMember(targetFolder.key,id)
        } else {
            next=next.insert(id,content.items.indexOf(target).takeIf {it>=0} ?: content.items.size)
            if(id !in next.items)return null
        }
        val folders=w.folders.filterNot {it.id==sourceFolder?.id}.map {it.copy(members=it.members-members.toSet())}
        return DockTransferPlan(s.copy(pinned=s.pinned-members.toSet()).validated(),
            w.copy(folders=folders,dock=next.items,dockFolders=next.folders))
    }
}
