package com.rahim.paperlauncher

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

internal data class DrawerItem(val id:String,val label:String,val installedAt:Long=0,val category:Int=-1,val alias:String="")
internal data class DrawerUsage(val lastLaunch:Long=0,val launches:Long=0)
internal object DrawerCatalog {
    val categories=listOf("all","games","audio","video","photos","social","news","maps","productivity","accessibility","other")
    fun category(value:Int)=when(value) {0->"games";1->"audio";2->"video";3->"photos";4->"social";5->"news";6->"maps";7->"productivity";8->"accessibility";else->"other"}
    fun normalize(text:String):String = Normalizer.normalize(text,Normalizer.Form.NFKD)
        .replace(Regex("\\p{M}+"),"").map {c -> when(c) {
            'ي','ى','ئ' -> 'ی';'ك' -> 'ک';'ة' -> 'ه';'ؤ' -> 'و';'\u200c','\u200d' -> ' '
            in '٠'..'٩' -> '0'+(c-'٠');in '۰'..'۹' -> '0'+(c-'۰');else->c
        }}.joinToString("").lowercase(Locale.ROOT).trim().replace(Regex("\\s+")," ")
    fun matches(item:DrawerItem,query:String):Boolean {
        val tokens=normalize(query).split(' ').filter {it.isNotEmpty()}
        val label=normalize(item.label+" "+item.alias).replace(" ","")
        val id=normalize(item.id).replace(" ","")
        return tokens.all {it in label || it in id}
    }
    fun select(items:List<DrawerItem>,hidden:Set<String>,query:String,settings:DrawerSettings,
        usage:Map<String,DrawerUsage>,category:String="all",quick:String="all"):List<DrawerItem> {
        val searching=query.isNotBlank()
        val filtered=items.distinctBy {it.id}.filter {
            it.id !in hidden && matches(it,query) && (searching || category=="all" || DrawerCatalog.category(it.category)==category) &&
                (searching || when(quick) {"recent"->(usage[it.id]?.lastLaunch ?: 0)>0;"frequent"->(usage[it.id]?.launches ?: 0)>0;else->true})
        }
        val collator=Collator.getInstance(Locale(settings.language))
        val byName=Comparator<DrawerItem> {a,b -> val order=collator.compare(normalize(a.label),normalize(b.label));if(order==0)a.id.compareTo(b.id) else order}
        val sort=if(searching)settings.sort else when(quick) {"recent"->"recent";"frequent"->"frequent";else->settings.sort}
        return when(sort) {
            "install"->filtered.sortedWith(compareByDescending<DrawerItem> {it.installedAt.coerceAtLeast(0)}.then(byName))
            "recent"->filtered.sortedWith(compareByDescending<DrawerItem> {usage[it.id]?.lastLaunch ?: 0}.then(byName))
            "frequent"->filtered.sortedWith(compareByDescending<DrawerItem> {usage[it.id]?.launches ?: 0}.thenByDescending {usage[it.id]?.lastLaunch ?: 0}.then(byName))
            else->filtered.sortedWith(byName)
        }
    }
}
