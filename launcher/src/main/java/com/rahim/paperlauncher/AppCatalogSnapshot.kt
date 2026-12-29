package com.rahim.paperlauncher

/** Bounded in-process warm start only; never persists stale package information to disk. */
internal object AppCatalogSnapshot {
    private var pack:String?=null
    private var configuration:IconSettings?=null
    private var entries:List<AppEntry> = emptyList()
    @Synchronized fun peek(iconPack:String,icons:IconSettings):List<AppEntry> = if(pack==iconPack && configuration==icons)entries else emptyList()
    @Synchronized fun store(iconPack:String,icons:IconSettings,apps:List<AppEntry>,priority:Set<String>) {
        pack=iconPack;configuration=icons
        entries=apps.sortedBy {if(it.component.flattenToString() in priority)0 else 1}.take(128)
    }
    @Synchronized fun clear() {pack=null;configuration=null;entries=emptyList()}
}
