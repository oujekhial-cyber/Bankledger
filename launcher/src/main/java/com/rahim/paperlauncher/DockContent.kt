package com.rahim.paperlauncher

internal const val DOCK_FOLDER_PREFIX="dock-folder:"
internal data class DockFolder(val id:String,val name:String,val members:List<String> = emptyList(),val cover:String="") {
    val key get()=DOCK_FOLDER_PREFIX+id
}
internal data class DockContent(val items:List<String> = emptyList(),val folders:List<DockFolder> = emptyList()) {
    fun normalized():DockContent {
        val seen=mutableSetOf<String>()
        val valid=folders.take(12).filter {it.id.length in 1..80 && seen.add(it.id)}.map {
            val members=it.members.filter {id->id.length in 1..300 && !id.startsWith(DOCK_FOLDER_PREFIX) && !id.startsWith("widget:")}.distinct().take(64)
            it.copy(name=it.name.trim().take(30).ifEmpty {"پوشه"},members=members,cover=it.cover.takeIf {id->id in members} ?: "")
        }
        val keys=valid.map {it.key}.toSet()
        val ids=DockLayout.normalize(items).filter {!it.startsWith(DOCK_FOLDER_PREFIX) || it in keys}
        return DockContent(ids,valid.filter {it.key in ids})
    }
    fun insert(id:String,index:Int=items.size):DockContent {
        if(id !in items && items.size>=DockLayout.CAPACITY)return this
        val next=items.filterNot {it==id}.toMutableList()
        next.add(index.coerceIn(0,next.size),id)
        return copy(items=next).normalized()
    }
    fun remove(id:String)=copy(items=items-id,folders=folders.filterNot {it.key==id}).normalized()
    fun folder(id:String)=folders.firstOrNull {it.key==id}
    fun createFolder(id:String,name:String,selected:List<String>):DockContent {
        val members=selected.filter {it in items && !it.startsWith(DOCK_FOLDER_PREFIX)}.distinct()
        if(id.length !in 1..80 || folders.any {it.id==id} || (items.size>=DockLayout.CAPACITY && members.isEmpty()))return this
        val position=items.indexOfFirst {it in members}.takeIf {it>=0} ?: items.size
        val folder=DockFolder(id,name,members)
        val next=(items-members.toSet()).toMutableList()
        next.add(position.coerceAtMost(next.size),folder.key)
        return DockContent(next,folders+folder).normalized()
    }
    fun addMember(key:String,app:String):DockContent {
        val target=folder(key) ?: return this
        if(app.startsWith(DOCK_FOLDER_PREFIX) || app.startsWith("widget:") || app.isBlank() || app.length>300)return this
        if(app !in target.members && target.members.size>=64)return this
        return copy(items=items-app,folders=folders.map {if(it.key==key)it.copy(members=it.members+app) else it}).normalized()
    }
    fun extractMember(key:String,app:String):DockContent {
        val target=folder(key) ?: return this
        if(app !in target.members || (app !in items && items.size>=DockLayout.CAPACITY))return this
        return copy(items=(items+app).distinct(),folders=folders.map {if(it.key==key)it.copy(members=it.members-app) else it}).normalized()
    }
    fun hideApp(app:String)=copy(items=items-app,folders=folders.map {it.copy(members=it.members-app)}).normalized()
}
