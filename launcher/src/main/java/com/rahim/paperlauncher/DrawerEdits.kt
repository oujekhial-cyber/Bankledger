package com.rahim.paperlauncher

/** Folder edits never affect installed apps, Home pins, Dock content or hidden-app policy. */
internal sealed interface DrawerEdit {
    data class Assign(val member:String,val folder:String):DrawerEdit
    data class Extract(val member:String,val folder:String):DrawerEdit
    data class ReorderMember(val folder:String,val member:String,val target:String):DrawerEdit
    data class ReorderFolder(val folder:String,val target:String):DrawerEdit
    data class Group(val member:String,val target:String,val folderId:String,val name:String):DrawerEdit
}
internal data class DrawerEditResult(val settings:DrawerSettings,val error:String?=null)
internal object DrawerEdits {
    fun apply(settings:DrawerSettings,edit:DrawerEdit,available:Set<String>,hidden:Set<String>):DrawerEditResult {
        fun refused(message:String)=DrawerEditResult(settings,message)
        fun usable(id:String)=id in available && id !in hidden && id.length in 1..300
        val folders=settings.folders
        val changed=when(edit) {
            is DrawerEdit.Assign -> {
                val folder=folders.firstOrNull {it.id==edit.folder} ?: return refused("پوشه دیگر موجود نیست")
                if(!usable(edit.member))return refused("برنامه در دسترس نیست")
                if(edit.member in folder.members)return DrawerEditResult(settings)
                if(folder.members.size>=64)return refused("پوشه پر است (۶۴ برنامه)")
                settings.withFolderMembers(folder.id,folder.members+edit.member)
            }
            is DrawerEdit.Extract -> {
                val folder=folders.firstOrNull {it.id==edit.folder} ?: return refused("پوشه دیگر موجود نیست")
                if(edit.member !in folder.members)return refused("عضو پوشه تغییر کرده است")
                settings.copy(folders=folders.map {if(it.id==folder.id)it.copy(members=it.members-edit.member) else it})
            }
            is DrawerEdit.ReorderMember -> {
                val folder=folders.firstOrNull {it.id==edit.folder} ?: return refused("پوشه دیگر موجود نیست")
                if(!usable(edit.member))return refused("برنامه در دسترس نیست")
                if(edit.member !in folder.members || edit.target !in folder.members)return refused("عضو پوشه تغییر کرده است")
                val members=folder.members.toMutableList()
                val to=members.indexOf(edit.target)
                members.remove(edit.member);members.add(to,edit.member)
                settings.copy(folders=folders.map {if(it.id==folder.id)it.copy(members=members) else it})
            }
            is DrawerEdit.ReorderFolder -> {
                if(folders.none {it.id==edit.folder} || folders.none {it.id==edit.target})return refused("پوشه دیگر موجود نیست")
                val items=folders.toMutableList();val to=items.indexOfFirst {it.id==edit.target}
                val item=items.first {it.id==edit.folder};items.remove(item);items.add(to,item)
                settings.copy(folders=items)
            }
            is DrawerEdit.Group -> {
                if(!usable(edit.member) || !usable(edit.target))return refused("برنامه در دسترس نیست")
                if(edit.member==edit.target)return DrawerEditResult(settings)
                if(folders.size>=20)return refused("حداکثر ۲۰ پوشه")
                if(edit.folderId.length !in 1..80 || folders.any {it.id==edit.folderId})return refused("پوشه دیگر موجود نیست")
                // Grouping is for two top-level apps, not stale search results from another folder.
                if(folders.any {edit.member in it.members || edit.target in it.members})return refused("عضو پوشه تغییر کرده است")
                settings.copy(folders=folders+DrawerFolder(edit.folderId,edit.name,listOf(edit.target,edit.member)))
            }
        }
        return DrawerEditResult(changed.validated())
    }
}
