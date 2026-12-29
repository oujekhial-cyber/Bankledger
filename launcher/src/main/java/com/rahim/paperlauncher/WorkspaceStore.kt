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
    var dock by mutableStateOf(readDock()); private set
    fun addToDock(id:String) {dock=DockLayout.add(dock,id);persist()}
    fun removeFromDock(id:String) {dock=dock-id;persist()}
    fun moveInDock(id:String,offset:Int) {dock=DockLayout.move(dock,id,offset);persist()}
    private fun readDock()=runCatching {
        WorkspaceCodec.decode(JSONObject().put("dock",JSONArray(prefs.getString("dock","[]")!!))).dock
    }.getOrDefault(emptyList())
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
    fun exportJson(includeWidgets:Boolean=true):JSONObject =
        WorkspaceCodec.encode(WorkspaceSnapshot(pages,assignments,folders,dock),includeWidgets)
    fun importJson(json:JSONObject) {
        // Decode the entire document first: unknown versions must not partially mutate live state.
        val snapshot=WorkspaceCodec.decode(json)
        pages=snapshot.pages;page=0
        assignments=snapshot.assignments
        folders=snapshot.folders;dock=snapshot.dock;persist()
    }
    private fun readAssignments()=runCatching {
        WorkspaceCodec.decode(JSONObject().put("pages",pages)
            .put("assignments",JSONObject(prefs.getString("assignments","{}")!!))).assignments
    }.getOrDefault(emptyMap())
    private fun readFolders()=runCatching {
        WorkspaceCodec.decode(JSONObject().put("pages",pages)
            .put("folders",JSONArray(prefs.getString("folders","[]")!!))).folders
    }.getOrDefault(emptyList())
    private fun persist() {
        prefs.edit().putInt("pages",pages).putString("assignments",JSONObject(assignments).toString())
            .putString("folders",exportJson().getJSONArray("folders").toString())
            .putString("dock",JSONArray(dock).toString()).apply()
    }
}
