package com.rahim.paperlauncher

internal sealed interface HomeEdit {
    data class FreePlace(val id:String,val position:HomePoint):HomeEdit
    data class AddFree(val id:String,val page:Int,val position:HomePoint):HomeEdit
    data class Swap(val id:String,val target:String):HomeEdit
    data class Place(val id:String,val slot:Int,val visibleIds:List<String>):HomeEdit
    data class Page(val members:List<String>,val page:Int):HomeEdit
    data class Folder(val members:List<String>,val folder:String):HomeEdit
    data class Group(val members:List<String>,val id:String,val name:String,val position:HomePoint?=null):HomeEdit
    data class Remove(val members:List<String>):HomeEdit
    data object RemoveLastPage:HomeEdit
}
internal object HomeEdits {
    /** The complete plan is checked before either settings or workspace can be mutated. */
    fun plan(s:LauncherSettings,w:WorkspaceSnapshot,edit:HomeEdit):DockTransferPlan? {
        if(s.homeLocked)return null
        if(edit is HomeEdit.FreePlace) {
            val folder=edit.id.startsWith("home-folder:") && w.folders.any {"home-folder:${it.id}"==edit.id}
            if((edit.id !in s.pinned && !folder) || edit.id in s.hidden || !edit.position.valid() || w.folders.any {edit.id in it.members})return null
            return DockTransferPlan(s.copy(homeGrid=s.homeGrid.copy(freePositions=s.homeGrid.freePositions+(edit.id to edit.position.clamped()))),w)
        }
        if(edit is HomeEdit.AddFree) {
            if(!edit.position.valid() || edit.id.length !in 1..300 || edit.id in s.hidden || edit.id.startsWith(DOCK_FOLDER_PREFIX) || edit.id.startsWith("widget:") || edit.page !in 0 until w.pages || (edit.id !in s.pinned && s.pinned.size>=64))return null
            return DockTransferPlan(s.copy(pinned=(s.pinned+edit.id).distinct(),homeGrid=s.homeGrid.copy(freePositions=s.homeGrid.freePositions+(edit.id to edit.position.clamped()))),
                w.copy(assignments=w.assignments+(edit.id to edit.page),folders=w.folders.map {it.copy(members=it.members-edit.id)}))
        }
        if(edit is HomeEdit.Swap) {
            val ids=listOf(edit.id,edit.target)
            if(ids.any {it !in s.pinned || it in s.hidden || w.folders.any {f->it in f.members}})return null
            if((w.assignments[edit.id] ?: 0)!=(w.assignments[edit.target] ?: 0))return null
            val pins=s.pinned.toMutableList()
            java.util.Collections.swap(pins,pins.indexOf(edit.id),pins.indexOf(edit.target))
            return DockTransferPlan(s.copy(pinned=pins),w)
        }
        if(edit is HomeEdit.Place) {
            if(!s.homeGrid.enabled || edit.visibleIds.isEmpty() || edit.visibleIds.size>64 || edit.id !in edit.visibleIds)return null
            val page=w.assignments[edit.id] ?: 0
            val folderMembers=w.folders.flatMap {it.members}.toSet()
            if(edit.visibleIds.any {it !in s.pinned || it in s.hidden || it in folderMembers || (w.assignments[it] ?: 0)!=page})return null
            val grid=HomeGrid.move(s.homeGrid,edit.visibleIds,edit.id,edit.slot,s.homeLocked) ?: return null
            return DockTransferPlan(s.copy(homeGrid=grid),w)
        }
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
                if(edit.position!=null && !edit.position.valid())return null
                val settings=if(edit.position==null)s else s.copy(homeGrid=s.homeGrid.copy(freePositions=(s.homeGrid.freePositions-ids)+("home-folder:${edit.id}" to edit.position.clamped())))
                DockTransferPlan(settings,w.copy(assignments=w.assignments+selected.associateWith {page},folders=detached+folder))
            }
            is HomeEdit.Remove -> DockTransferPlan(s.copy(pinned=s.pinned-ids,homeGrid=s.homeGrid.copy(freePositions=s.homeGrid.freePositions-ids)),w.copy(assignments=w.assignments.filterKeys {it !in ids},folders=detached))
            else -> null
        }
    }
}
