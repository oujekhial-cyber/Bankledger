package com.rahim.paperlauncher

import org.json.JSONArray
import org.json.JSONObject

internal data class HomeNote(val id:String,val title:String="",val text:String="",val page:Int=0,val widthPercent:Int=100,val height:Int=160)
internal data class HomeNotes(val items:List<HomeNote> = emptyList()) {
    fun validated():HomeNotes {
        val seen=mutableSetOf<String>()
        return copy(items=items.take(20).filter {it.id.length in 1..80 && seen.add(it.id)}.map {
            it.copy(title=it.title.filterNot {c->c.isISOControl()}.take(60),text=it.text.take(2000),page=it.page.coerceIn(0,4),widthPercent=it.widthPercent.coerceIn(35,100),height=it.height.coerceIn(96,360))
        })
    }
    fun save(note:HomeNote,locked:Boolean):HomeNotes? {
        if(note.id.length !in 1..80)return null
        val old=items.firstOrNull {it.id==note.id}
        if(locked && old==null)return null
        if(old==null && items.size>=20)return null
        val next=if(locked && old!=null)old.copy(title=note.title,text=note.text) else note
        return copy(items=if(old==null)items+next else items.map {if(it.id==note.id)next else it}).validated()
    }
    fun remove(id:String,locked:Boolean)=if(locked)this else copy(items=items.filterNot {it.id==id})
    fun move(id:String,offset:Int,locked:Boolean):HomeNotes {
        if(locked)return this
        val from=items.indexOfFirst {it.id==id};if(from<0)return this
        val to=(from+offset.coerceIn(-1,1)).coerceIn(0,items.lastIndex)
        val next=items.toMutableList();val item=next.removeAt(from);next.add(to,item)
        return copy(items=next)
    }
    fun encode():JSONArray=JSONArray(validated().items.map {
        JSONObject().put("id",it.id).put("title",it.title).put("text",it.text).put("page",it.page).put("widthPercent",it.widthPercent).put("height",it.height)
    })
    companion object {
        fun decode(a:JSONArray?):HomeNotes=HomeNotes((0 until (a?.length() ?: 0).coerceAtMost(20)).mapNotNull {
            val j=a?.optJSONObject(it) ?: return@mapNotNull null
            HomeNote(j.optString("id"),j.optString("title"),j.optString("text"),j.optInt("page",0),j.optInt("widthPercent",100),j.optInt("height",160))
        }).validated()
    }
}
