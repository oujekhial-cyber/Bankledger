package com.rahim.paperlauncher

import org.json.JSONArray
import org.json.JSONObject

internal data class HomeFolder(val id:String,val name:String,val page:Int,val members:List<String>)
internal data class WorkspaceSnapshot(
    val pages:Int = 1,
    val assignments:Map<String,Int> = emptyMap(),
    val folders:List<HomeFolder> = emptyList(),
    val dock:List<String> = emptyList()
)

/** Pure schema boundary: no Context, persistence or UI mutations. Missing version is legacy v1. */
internal object WorkspaceCodec {
    const val VERSION = 1

    fun decode(json:JSONObject):WorkspaceSnapshot {
        require(!json.has("version") || json.get("version") == VERSION) { "Unsupported workspace version" }
        val pages = json.optInt("pages",1).coerceIn(1,5)
        val rawAssignments = json.optJSONObject("assignments")
        val assignments = rawAssignments?.keys()?.asSequence()?.take(500)
            ?.filter {it.length in 1..300}
            ?.associateWith {rawAssignments.optInt(it,0).coerceIn(0,pages-1)} ?: emptyMap()
        val array = json.optJSONArray("folders")
        val ids = mutableSetOf<String>()
        val membersSeen = mutableSetOf<String>()
        val folders = (0 until (array?.length() ?: 0).coerceAtMost(30)).mapNotNull {index ->
            val item = array?.optJSONObject(index) ?: return@mapNotNull null
            // Stable fallback avoids generating a different folder ID on each decode of legacy data.
            val id = item.optString("id").take(80).ifBlank {"legacy-folder-$index"}
            // Reject duplicate folders BEFORE consuming membership, so discarded data cannot hide apps.
            if(!ids.add(id)) return@mapNotNull null
            val members = item.optJSONArray("members")
            HomeFolder(id,item.optString("name","پوشه").trim().take(30).ifEmpty {"پوشه"},
                item.optInt("page",0).coerceIn(0,pages-1),
                (0 until (members?.length() ?: 0).coerceAtMost(64)).mapNotNull {n ->
                    (members?.opt(n) as? String)?.takeIf {it.length in 1..300 && membersSeen.add(it)}
                })
        }
        val dockArray=json.optJSONArray("dock")
        val dock=DockLayout.normalize((0 until (dockArray?.length() ?: 0).coerceAtMost(500))
            .mapNotNull {dockArray?.opt(it) as? String})
        return WorkspaceSnapshot(pages,assignments,folders,dock)
    }

    fun encode(snapshot:WorkspaceSnapshot,includeWidgets:Boolean = true):JSONObject {
        val assignments = if(includeWidgets) snapshot.assignments else
            snapshot.assignments.filterKeys {!it.startsWith("widget:")}
        return JSONObject().put("version",VERSION).put("pages",snapshot.pages)
            .put("assignments",JSONObject(assignments)).put("dock",JSONArray(DockLayout.normalize(snapshot.dock)))
            .put("folders",JSONArray(snapshot.folders.map {folder ->
                JSONObject().put("id",folder.id).put("name",folder.name).put("page",folder.page)
                    .put("members",JSONArray(folder.members))
            }))
    }
}
