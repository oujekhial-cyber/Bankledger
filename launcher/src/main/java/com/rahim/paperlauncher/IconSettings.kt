package com.rahim.paperlauncher

import org.json.JSONArray
import org.json.JSONObject

internal data class AppIconOverride(val component:String,val label:String="",val image:String="")
/** Embedded normalized PNGs are portable; paths/URI permissions never enter settings backups. */
internal data class IconSettings(val shape:String="system",val overrides:List<AppIconOverride> = emptyList()) {
    fun validated():IconSettings {
        var budget=0
        val seen=mutableSetOf<String>()
        return copy(shape=shape.takeIf {it in shapes} ?: "system",overrides=overrides.take(64).filter {
            it.component.length in 1..300 && seen.add(it.component)
        }.mapNotNull {item ->
            val label=item.label.filterNot {it.isISOControl()}.trim().take(60)
            val image=item.image.takeIf {it.length<=MAX_IMAGE_CHARS && it.matches(Regex("[A-Za-z0-9+/]*={0,2}")) && budget+it.length<=MAX_TOTAL_CHARS}.orEmpty()
            budget+=image.length
            item.copy(label=label,image=image).takeIf {label.isNotEmpty() || image.isNotEmpty()}
        })
    }
    /** Refuse a full budget instead of silently erasing a different app's custom image. */
    fun replacing(item:AppIconOverride):IconSettings? {
        val remaining=overrides.filterNot {it.component==item.component}
        if(item.component.length !in 1..300 || item.image.length>MAX_IMAGE_CHARS || remaining.sumOf {it.image.length}+item.image.length>MAX_TOTAL_CHARS)return null
        if(remaining.size>=64 && (item.label.isNotBlank() || item.image.isNotBlank()))return null
        return copy(overrides=remaining+item).validated()
    }
    fun encode():JSONObject {
        val s=validated()
        return JSONObject().put("shape",s.shape).put("overrides",JSONArray(s.overrides.map {
            JSONObject().put("component",it.component).put("label",it.label).put("image",it.image)
        }))
    }
    companion object {
        const val MAX_IMAGE_CHARS=90_000
        const val MAX_TOTAL_CHARS=360_000
        val shapes=listOf("system","circle","rounded","square")
        fun decode(j:JSONObject?):IconSettings {
            if(j==null)return IconSettings()
            val a=j.optJSONArray("overrides")
            return IconSettings(j.optString("shape","system"),(0 until (a?.length() ?: 0).coerceAtMost(64)).mapNotNull {
                val item=a?.optJSONObject(it) ?: return@mapNotNull null
                AppIconOverride(item.optString("component"),item.optString("label"),item.optString("image"))
            }).validated()
        }
    }
}
