package com.rahim.paperlauncher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class HomeFolder(val id:String,val name:String,val page:Int,val members:List<String>)
/** Stable local page/folder metadata. App membership itself remains in settings.pinned for backup. */
internal class WorkspaceStore(context:Context) {
    private val prefs=context.getSharedPreferences("workspace",Context.MODE_PRIVATE)
    var pages by mutableStateOf(prefs.getInt("pages",1).coerceIn(1,5)); private set
    var page by mutableStateOf(0); private set
    var folders by mutableStateOf(readFolders()); private set
    private var assignments by mutableStateOf(readAssignments())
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
    fun exportJson(includeWidgets:Boolean=true):JSONObject = JSONObject().put("pages",pages).put("assignments",JSONObject(if(includeWidgets)assignments else assignments.filterKeys {!it.startsWith("widget:")}))
        .put("folders",JSONArray(folders.map {JSONObject().put("id",it.id).put("name",it.name).put("page",it.page).put("members",JSONArray(it.members))}))
    fun importJson(json:JSONObject) {
        pages=json.optInt("pages",1).coerceIn(1,5);page=0
        assignments=parseAssignments(json.optJSONObject("assignments"))
        folders=parseFolders(json.optJSONArray("folders"));persist()
    }
    private fun readAssignments()=runCatching {parseAssignments(JSONObject(prefs.getString("assignments","{}")!!))}.getOrDefault(emptyMap())
    private fun parseAssignments(json:JSONObject?):Map<String,Int> = json?.keys()?.asSequence()?.take(500)?.filter {it.length<=300}
        ?.associateWith {json.optInt(it,0).coerceIn(0,pages-1)} ?: emptyMap()
    private fun readFolders()=runCatching {parseFolders(JSONArray(prefs.getString("folders","[]")!!))}.getOrDefault(emptyList())
    private fun parseFolders(array:JSONArray?):List<HomeFolder> {
        val seen=mutableSetOf<String>()
        return (0 until (array?.length() ?: 0).coerceAtMost(30)).mapNotNull {i->
            val j=array?.optJSONObject(i) ?: return@mapNotNull null
            val id=j.optString("id").take(80).ifEmpty {UUID.randomUUID().toString()}
            val members=j.optJSONArray("members")
            HomeFolder(id,j.optString("name","پوشه").take(30),j.optInt("page",0).coerceIn(0,pages-1),
                (0 until (members?.length() ?: 0).coerceAtMost(64)).mapNotNull {n->(members?.opt(n) as? String)?.takeIf {it.length<=300 && seen.add(it)}})
        }.distinctBy {it.id}
    }
    private fun persist() {
        prefs.edit().putInt("pages",pages).putString("assignments",JSONObject(assignments).toString())
            .putString("folders",exportJson().getJSONArray("folders").toString()).apply()
    }
}
