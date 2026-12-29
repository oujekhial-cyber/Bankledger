package com.rahim.paperlauncher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Stable local page/folder metadata. App membership itself remains in settings.pinned for backup. */
internal class WorkspaceStore(context:Context) {
    private val prefs=context.getSharedPreferences("workspace",Context.MODE_PRIVATE)
    var pages by mutableStateOf(prefs.getInt("pages",1).coerceIn(1,5)); private set
    var page by mutableStateOf(0); private set
    var folders by mutableStateOf(readFolders()); private set
    private var assignments by mutableStateOf(readAssignments())
    private var dockContent by mutableStateOf(readDockContent())
    val dock get()=dockContent.items
    val dockFolders get()=dockContent.folders
    private val dockUndo=java.util.ArrayDeque<DockContent>()
    private val dockRedo=java.util.ArrayDeque<DockContent>()
    var dockHistoryRevision by mutableStateOf(0); private set
    val canUndoDock get()=dockHistoryRevision>=0 && dockUndo.isNotEmpty()
    val canRedoDock get()=dockHistoryRevision>=0 && dockRedo.isNotEmpty()
    private fun setDock(next:DockContent,record:Boolean=true) {
        val normalized=next.normalized()
        if(normalized==dockContent)return
        if(record) {
            dockUndo.addLast(dockContent);while(dockUndo.size>20)dockUndo.removeFirst()
            dockRedo.clear()
        }
        dockContent=normalized;dockHistoryRevision++;persist()
    }
    fun clearDockHistory() {dockUndo.clear();dockRedo.clear();dockHistoryRevision++}
    fun undoDock() {if(dockUndo.isNotEmpty()) {dockRedo.addLast(dockContent);setDock(dockUndo.removeLast(),false)}}
    fun redoDock() {if(dockRedo.isNotEmpty()) {dockUndo.addLast(dockContent);setDock(dockRedo.removeLast(),false)}}
    fun addToDock(id:String) {addToDock(id,DockLayout.CAPACITY)}
    fun addToDock(id:String,limit:Int) {if(id in dock || dock.size<limit.coerceIn(1,DockLayout.CAPACITY))setDock(dockContent.insert(id))}
    fun insertInDock(id:String,index:Int) {setDock(dockContent.insert(id,index))}
    fun removeFromDock(id:String) {setDock(dockContent.remove(id))}
    fun hideFromDock(id:String) {setDock(dockContent.hideApp(id))}
    fun moveInDock(id:String,offset:Int) {setDock(dockContent.copy(items=DockLayout.move(dock,id,offset)))}
    fun createDockFolder(name:String,selected:List<String> = emptyList()):String? {
        val id=UUID.randomUUID().toString()
        setDock(dockContent.createFolder(id,name,selected))
        return dockFolders.firstOrNull {it.id==id}?.key
    }
    fun editDockFolder(key:String,name:String,cover:String) {
        setDock(dockContent.copy(folders=dockFolders.map {if(it.key==key)it.copy(name=name,cover=cover) else it}))
    }
    fun addToDockFolder(key:String,app:String) {setDock(dockContent.addMember(key,app))}
    fun extractFromDockFolder(key:String,app:String) {setDock(dockContent.extractMember(key,app))}
    fun removeDockMember(key:String,app:String) {
        setDock(dockContent.copy(folders=dockFolders.map {if(it.key==key)it.copy(members=it.members-app) else it}))
    }
    private fun readDockContent()=runCatching {
        val snapshot=WorkspaceCodec.decode(JSONObject().put("dock",JSONArray(prefs.getString("dock","[]")!!))
            .put("dockFolders",JSONArray(prefs.getString("dockFolders","[]")!!)))
        DockContent(snapshot.dock,snapshot.dockFolders)
    }.getOrDefault(DockContent())
    fun select(index:Int) {page=index.coerceIn(0,pages-1)}
    fun addPage() {if(pages<5) {pages++;page=pages-1;persist()}}
    fun removeLastPage() {
        if(pages<=1)return
        pages--;page=page.coerceAtMost(pages-1)
        assignments=assignments.mapValues {it.value.coerceAtMost(pages-1)}
        folders=folders.map {it.copy(page=it.page.coerceAtMost(pages-1))};persist()
    }
    fun pageOf(id:String)= (assignments[id] ?: 0).coerceIn(0,pages-1)
    fun moveApp(id:String,target:Int) {
        folders=folders.map {it.copy(members=it.members-id)}
        assignments=assignments+(id to target.coerceIn(0,pages-1));persist()
    }
    fun moveWidget(id:Int,target:Int) {assignments=assignments+("widget:$id" to target.coerceIn(0,pages-1));persist()}
    fun createFolder(name:String):HomeFolder {
        val folder=HomeFolder(UUID.randomUUID().toString(),name.trim().take(30).ifEmpty {"پوشه"},page,emptyList())
        folders=folders+folder;persist();return folder
    }
    fun moveFolder(id:String,target:Int) {folders=folders.map {if(it.id==id)it.copy(page=target.coerceIn(0,pages-1)) else it};persist()}
    fun renameFolder(id:String,name:String) {folders=folders.map {if(it.id==id)it.copy(name=name.trim().take(30).ifEmpty {"پوشه"}) else it};persist()}
    fun deleteFolder(id:String) {
        val f=folders.firstOrNull {it.id==id} ?: return
        assignments=assignments+f.members.associateWith {f.page}
        folders=folders.filterNot {it.id==id};persist()
    }
    fun addToFolder(app:String,folderId:String) {
        if(folders.none {it.id==folderId})return
        folders=folders.map {it.copy(members=if(it.id==folderId)(it.members+app).distinct().take(64) else it.members-app)}
        persist()
    }
    fun removeFromFolder(app:String) {
        val folder=folders.firstOrNull {app in it.members}
        folders=folders.map {it.copy(members=it.members-app)}
        if(folder!=null)assignments=assignments+(app to folder.page)
        persist()
    }
    fun prunePinned(pinned:List<String>) {
        val updated=folders.map {it.copy(members=it.members.filter {id->id in pinned})}
        if(updated!=folders) {folders=updated;persist()}
    }
    fun snapshot()=WorkspaceSnapshot(pages,assignments,folders,dock,dockFolders)
    fun exportJson(includeWidgets:Boolean=true):JSONObject =
        WorkspaceCodec.encode(snapshot(),includeWidgets)
    fun importJson(json:JSONObject) {
        // Decode the entire document first: unknown versions must not partially mutate live state.
        val snapshot=WorkspaceCodec.decode(json)
        pages=snapshot.pages;page=0
        assignments=snapshot.assignments
        folders=snapshot.folders;dockContent=DockContent(snapshot.dock,snapshot.dockFolders)
        dockUndo.clear();dockRedo.clear();dockHistoryRevision++;persist()
    }
    private fun readAssignments()=runCatching {
        WorkspaceCodec.decode(JSONObject().put("pages",pages)
            .put("assignments",JSONObject(prefs.getString("assignments","{}")!!))).assignments
    }.getOrDefault(emptyMap())
    private fun readFolders()=runCatching {
        WorkspaceCodec.decode(JSONObject().put("pages",pages)
            .put("folders",JSONArray(prefs.getString("folders","[]")!!))).folders
    }.getOrDefault(emptyList())
    fun flush():Boolean = writeState().commit()
    private fun persist() {writeState().apply()}
    private fun writeState() = prefs.edit().putInt("pages",pages).putString("assignments",JSONObject(assignments).toString())
            .putString("folders",exportJson().getJSONArray("folders").toString())
            .putString("dock",JSONArray(dock).toString())
            .putString("dockFolders",exportJson().getJSONArray("dockFolders").toString())
}
