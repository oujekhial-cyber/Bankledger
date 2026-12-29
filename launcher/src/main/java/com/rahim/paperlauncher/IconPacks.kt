package com.rahim.paperlauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Xml
import org.xmlpull.v1.XmlPullParser

/** Common appfilter.xml icon packs. Unsupported masks/backplates fall back to actual app icons. */
internal object IconPacks {
    val actions=listOf("org.adw.launcher.THEMES","com.gau.go.launcherex.theme","com.anddoes.launcher.THEME")
    fun installed(context:Context):Map<String,String> {
        val pm=context.packageManager
        return actions.flatMap {action->
            pm.queryIntentActivities(Intent(action),PackageManager.GET_META_DATA)+
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(action),PackageManager.GET_META_DATA)
        }.distinctBy {it.activityInfo.packageName}.associate {it.activityInfo.packageName to it.loadLabel(pm).toString()}
    }
    internal class Pack(private val resources:Resources,private val packageName:String,private val mapping:Map<String,String>) {
        fun icon(component:ComponentName):Drawable? = runCatching {
            val name=mapping[component.flattenToString()] ?: mapping[component.flattenToShortString()] ?: return null
            val id=resources.getIdentifier(name,"drawable",packageName)
            if(id==0)null else resources.getDrawable(id,null)
        }.getOrNull()
    }
    fun load(context:Context,name:String):Pack? {
        if(name.isBlank() || name !in installed(context))return null
        return runCatching {
            val resources=context.packageManager.getResourcesForApplication(name)
            val mapping=mutableMapOf<String,String>()
            fun parse(parser:XmlPullParser) {
                var event=parser.eventType;var events=0
                while(event!=XmlPullParser.END_DOCUMENT && events++<50000) {
                    if(event==XmlPullParser.START_TAG && parser.name=="item") {
                        val component=parser.getAttributeValue(null,"component")?.removePrefix("ComponentInfo{")?.removeSuffix("}")
                        val drawable=parser.getAttributeValue(null,"drawable")
                        if(component!=null && drawable!=null && component.length<=300 && drawable.matches(Regex("[a-zA-Z0-9_]+"))) mapping[component]=drawable
                    }
                    event=parser.next()
                }
            }
            val id=resources.getIdentifier("appfilter","xml",name)
            if(id!=0) resources.getXml(id).use {parse(it)}
            else resources.assets.open("appfilter.xml").use {stream->parse(Xml.newPullParser().apply {setInput(stream,"UTF-8")})}
            Pack(resources,name,mapping)
        }.getOrNull()
    }
}
