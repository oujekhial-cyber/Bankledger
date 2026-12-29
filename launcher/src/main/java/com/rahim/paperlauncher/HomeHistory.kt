package com.rahim.paperlauncher

internal data class HomeProjection(val pins:List<String>,val pages:Int,val assignments:Map<String,Int>,val folders:List<HomeFolder>,val notePages:Map<String,Int>,val gridPositions:Map<String,Int>,val freePositions:Map<String,HomePoint> = emptyMap()) {
    companion object {
        fun of(s:LauncherSettings,w:WorkspaceSnapshot)=HomeProjection(s.pinned,w.pages,w.assignments,w.folders,s.notes.items.associate {it.id to it.page},s.homeGrid.positions,s.homeGrid.freePositions)
    }
    fun merge(s:LauncherSettings,w:WorkspaceSnapshot)=DockTransferPlan(s.copy(pinned=pins,homeGrid=s.homeGrid.copy(positions=gridPositions,freePositions=freePositions),notes=s.notes.copy(items=s.notes.items.map {it.copy(page=notePages[it.id] ?: it.page)})),
        w.copy(pages=pages,assignments=assignments,folders=folders))
}
internal class HomeHistory {
    private data class Entry(val before:HomeProjection,val after:HomeProjection)
    private val undo=java.util.ArrayDeque<Entry>()
    private val redo=java.util.ArrayDeque<Entry>()
    fun clear() {undo.clear();redo.clear()}
    fun record(before:DockTransferPlan,after:DockTransferPlan) {
        val a=HomeProjection.of(before.settings,before.workspace);val b=HomeProjection.of(after.settings,after.workspace)
        if(before.workspace.dock!=after.workspace.dock || before.workspace.dockFolders!=after.workspace.dockFolders) {clear();return}
        if(a==b)return
        if(undo.peekLast()?.after?.let {it!=a}==true)clear()
        undo.addLast(Entry(a,b));while(undo.size>20)undo.removeFirst();redo.clear()
    }
    fun canUndo(s:LauncherSettings,w:WorkspaceSnapshot)=!s.homeLocked && undo.peekLast()?.after==HomeProjection.of(s,w)
    fun canRedo(s:LauncherSettings,w:WorkspaceSnapshot)=!s.homeLocked && redo.peekLast()?.before==HomeProjection.of(s,w)
    /** Advance stacks only after persistence succeeds. */
    fun apply(s:LauncherSettings,w:WorkspaceSnapshot,backwards:Boolean,commit:(DockTransferPlan)->Boolean):Boolean {
        if(if(backwards)!canUndo(s,w) else !canRedo(s,w))return false
        val entry=if(backwards)undo.peekLast() else redo.peekLast()
        val projection=if(backwards)entry.before else entry.after
        // A hidden app must not be re-pinned by an old history entry.
        if(projection.pins.any {it in s.hidden})return false
        if(!commit(projection.merge(s,w)))return false
        if(backwards) {undo.removeLast();redo.addLast(entry)} else {redo.removeLast();undo.addLast(entry)}
        return true
    }
}
