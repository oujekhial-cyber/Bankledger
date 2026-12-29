package com.rahim.paperlauncher

import org.json.JSONArray
import org.json.JSONObject

internal data class DrawerFolder(val id:String,val name:String,val members:List<String>)
internal data class DrawerSettings(
    val columns:Int=3,val iconSize:Int=34,val cardHeight:Int=60,val labelSize:Int=10,val gap:Int=8,
    val showLabels:Boolean=true,val layout:String="grid",val sort:String="name",val categories:Boolean=false,
    val alphabet:Boolean=true,val rail:Boolean=true,val searchBar:Boolean=true,val language:String="fa",
    val animationMs:Int=180,val folders:List<DrawerFolder> = emptyList()
) {
    fun validated():DrawerSettings {
        val ids=mutableSetOf<String>();val members=mutableSetOf<String>()
        return copy(columns=columns.coerceIn(2,8),iconSize=iconSize.coerceIn(24,64),cardHeight=cardHeight.coerceIn(52,110),
            labelSize=labelSize.coerceIn(9,20),gap=gap.coerceIn(4,20),layout=layout.takeIf {it in listOf("grid","list")} ?: "grid",
            sort=sort.takeIf {it in listOf("name","install","recent","frequent")} ?: "name",language=language.takeIf {it in listOf("fa","en")} ?: "fa",
            animationMs=animationMs.coerceIn(0,600),folders=folders.take(20).filter {it.id.length in 1..80 && ids.add(it.id)}.map {folder ->
                folder.copy(name=folder.name.trim().take(40).ifEmpty {"پوشه"},members=folder.members.filter {it.length in 1..300}.distinct().take(64).filter {members.add(it)})
            })
    }
    fun withFolderMembers(id:String,selected:List<String>):DrawerSettings {
        if(folders.none {it.id==id})return this
        val accepted=selected.filter {it.length in 1..300}.distinct().take(64)
        return copy(folders=folders.map {
            if(it.id==id)it.copy(members=accepted) else it.copy(members=it.members-accepted.toSet())
        }).validated()
    }
    fun encode():JSONObject {
        val d=validated()
        return JSONObject().put("columns",d.columns).put("iconSize",d.iconSize).put("cardHeight",d.cardHeight)
            .put("labelSize",d.labelSize).put("gap",d.gap).put("showLabels",d.showLabels).put("layout",d.layout)
            .put("sort",d.sort).put("categories",d.categories).put("alphabet",d.alphabet).put("rail",d.rail)
            .put("searchBar",d.searchBar).put("language",d.language).put("animationMs",d.animationMs)
            .put("folders",JSONArray(d.folders.map {JSONObject().put("id",it.id).put("name",it.name).put("members",JSONArray(it.members))}))
    }
    companion object {
        fun decode(j:JSONObject):DrawerSettings {
            val folders=j.optJSONArray("folders")
            return DrawerSettings(columns=j.optInt("columns",3),iconSize=j.optInt("iconSize",34),cardHeight=j.optInt("cardHeight",60),
                labelSize=j.optInt("labelSize",10),gap=j.optInt("gap",8),showLabels=j.optBoolean("showLabels",true),layout=j.optString("layout","grid"),
                sort=j.optString("sort","name"),categories=j.optBoolean("categories",false),alphabet=j.optBoolean("alphabet",true),
                rail=j.optBoolean("rail",true),searchBar=j.optBoolean("searchBar",true),language=j.optString("language","fa"),animationMs=j.optInt("animationMs",180),
                folders=(0 until (folders?.length() ?: 0).coerceAtMost(20)).mapNotNull {n ->
                    val f=folders?.optJSONObject(n) ?: return@mapNotNull null
                    val a=f.optJSONArray("members")
                    DrawerFolder(f.optString("id"),f.optString("name","پوشه"),(0 until (a?.length() ?: 0).coerceAtMost(64)).mapNotNull {a?.opt(it) as? String})
                }).validated()
        }
        /** Migrate shared legacy controls once. Subsequent drawer changes are independent of Home. */
        fun fromLegacy(j:JSONObject)=decode(JSONObject().put("columns",j.optInt("columns",3)).put("iconSize",j.optInt("iconSize",34))
            .put("cardHeight",j.optInt("cardHeight",60)).put("labelSize",j.optInt("labelSize",10)).put("gap",j.optInt("gap",8))
            .put("showLabels",j.optBoolean("showLabels",true)).put("alphabet",j.optBoolean("alphabet",true))
            .put("rail",j.optBoolean("alphabetRail",true)).put("searchBar",j.optBoolean("searchBar",true)).put("sort",j.optString("sort","name")))
    }
}
