package com.rahim.paperlauncher

internal sealed interface HomeEdit {
    data class Page(val members:List<String>,val page:Int):HomeEdit
    data class Folder(val members:List<String>,val folder:String):HomeEdit
    data class Group(val members:List<String>,val id:String,val name:String):HomeEdit
    data class Remove(val members:List<String>):HomeEdit
    data object RemoveLastPage:HomeEdit
}
internal object HomeEdits {
    /** The complete plan is checked before either settings or workspace can be mutated. */
    fun plan(s:LauncherSettings,w:WorkspaceSnapshot,edit:HomeEdit):DockTransferPlan? {
        if(s.homeLocked)return null
        if(edit==HomeEdit.RemoveLastPage) {
            if(w.pages<=1)return null
            val pages=w.pages-1
            return DockTransferPlan(s.copy(notes=s.notes.copy(items=s.notes.items.map {it.copy(page=it.page.coerceAtMost(pages-1))})),
                w.copy(pages=pages,assignments=w.assignments.mapValues {it.value.coerceAtMost(pages-1)},folders=w.folders.map {it.copy(page=it.page.coerceAtMost(pages-1))}))
        }
        val selected=when(edit) {
            is HomeEdit.Page->edit.members;is HomeEdit.Folder->edit.members;is HomeEdit.Group->edit.members;is HomeEdit.Remove->edit.members
            else->emptyList()
        }.distinct()
        if(selected.isEmpty() || selected.any {it !in s.pinned || it in s.hidden})return null
        val ids=selected.toSet()
        val detached=w.folders.map {it.copy(members=it.members-ids)}
        return when(edit) {
            is HomeEdit.Page -> {
                if(edit.page !in 0 until w.pages)return null
                DockTransferPlan(s,w.copy(assignments=w.assignments+selected.associateWith {edit.page},folders=detached))
            }
            is HomeEdit.Folder -> {
                val destination=w.folders.firstOrNull {it.id==edit.folder} ?: return null
                if((destination.members+selected).distinct().size>64)return null
                DockTransferPlan(s,w.copy(assignments=w.assignments+selected.associateWith {destination.page},folders=detached.map {
                    if(it.id==destination.id)it.copy(members=(destination.members+selected).distinct()) else it
                }))
            }
            is HomeEdit.Group -> {
                if(w.folders.size>=30 || edit.id.length !in 1..80 || w.folders.any {it.id==edit.id})return null
                val page=(w.folders.firstOrNull {selected.first() in it.members}?.page ?: w.assignments[selected.first()] ?: 0).coerceIn(0,w.pages-1)
                val folder=HomeFolder(edit.id,edit.name.trim().take(30).ifEmpty {"پوشه"},page,selected)
                DockTransferPlan(s,w.copy(assignments=w.assignments+selected.associateWith {page},folders=detached+folder))
            }
            is HomeEdit.Remove -> DockTransferPlan(s.copy(pinned=s.pinned-ids),w.copy(assignments=w.assignments.filterKeys {it !in ids},folders=detached))
            else -> null
        }
    }
}
