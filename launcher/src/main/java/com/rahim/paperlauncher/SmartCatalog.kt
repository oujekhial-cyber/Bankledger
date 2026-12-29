package com.rahim.paperlauncher

/** Stable IDs match real SettingsScreen destinations. No permission-backed pseudo results. */
internal data class SettingsDestination(val section:Int,val title:String,val keywords:String)
internal object SmartCatalog {
    val destinations=listOf(
        SettingsDestination(0,"ظاهر برنامه‌ها","appearance theme font قلم رنگ تم"),
        SettingsDestination(1,"پس‌زمینه","wallpaper blur والپیپر تاری"),
        SettingsDestination(2,"خانه و ساعت","home clock calendar grid تقویم شبکه"),
        SettingsDestination(3,"حرکات لمسی","gestures swipe لمس"),
        SettingsDestination(4,"آب‌وهوا","weather rain forecast city باران برف شهر پیش‌بینی"),
        SettingsDestination(5,"برنامه‌های مخفی","hidden apps مخفی"),
        SettingsDestination(6,"سیستم و پشتیبان","system backup privacy export import حریم خصوصی پشتیبان رمز"),
        SettingsDestination(7,"داک","dock داک"),
        SettingsDestination(8,"فهرست برنامه‌ها","drawer search جستجو فهرست"),
        SettingsDestination(9,"آیکون‌های اختصاصی","icon icons name آیکن نام"),
        SettingsDestination(10,"حرکت و انیمیشن","motion animation انیمیشن"),
        SettingsDestination(11,"یادداشت‌های خانه","notes یادداشت"))
    fun settings(query:String):List<SettingsDestination> {
        if(DrawerCatalog.normalize(query).length<2)return emptyList()
        return destinations.filter {DrawerCatalog.matches(DrawerItem(it.section.toString(),it.title,alias=it.keywords),query)}.take(6)
    }
    fun notes(notes:HomeNotes,query:String):List<HomeNote> {
        if(DrawerCatalog.normalize(query).length<2)return emptyList()
        return notes.items.filter {DrawerCatalog.matches(DrawerItem(it.id,it.title,alias=it.text),query)}.take(8)
    }
    fun suggestions(ids:List<String>,hidden:Set<String>,usage:Map<String,DrawerUsage>,now:Long):List<String> = ids.distinct()
        .filter {it !in hidden && (usage[it]?.launches ?: 0)>0 && (usage[it]?.lastLaunch ?: 0) in 1..now}
        .sortedWith(compareByDescending<String> {usage[it]?.lastLaunch ?: 0}.thenByDescending {usage[it]?.launches ?: 0}.thenBy {it}).take(4)
}
