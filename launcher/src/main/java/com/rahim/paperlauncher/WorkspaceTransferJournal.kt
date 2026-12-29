package com.rahim.paperlauncher

import android.content.Context
import org.json.JSONObject

/** Small write-ahead journal for transfers touching both settings and workspace preferences.
 * Replay is idempotent. No private signing keys or external data are journaled.
 */
internal object WorkspaceTransferJournal {
    private const val PREFS="workspace_transfer_journal"
    fun execute(context:Context,settings:LauncherSettingsStore,workspace:WorkspaceStore,plan:DockTransferPlan):Boolean {
        val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        if(prefs.contains("settings") || prefs.contains("workspace"))return false
        val settingsJson=LauncherSettingsStore.encode(plan.settings.validated())
        val workspaceJson=WorkspaceCodec.encode(plan.workspace).toString()
        // Persist the complete destination first. If a process dies after this point, startup finishes it.
        if(!prefs.edit().putString("settings",settingsJson).putString("workspace",workspaceJson).commit())return false
        settings.update(plan.settings)
        val page=workspace.page
        workspace.importJson(JSONObject(workspaceJson))
        workspace.select(page)
        if(!settings.flush() || !workspace.flush())return false
        return prefs.edit().clear().commit()
    }
    fun recover(context:Context):Boolean {
        val journal=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        if(!journal.contains("settings") && !journal.contains("workspace"))return true
        return runCatching {
            val settings=LauncherSettingsStore.decode(requireNotNull(journal.getString("settings",null)))
            val w=WorkspaceCodec.decode(JSONObject(requireNotNull(journal.getString("workspace",null))))
            val encoded=WorkspaceCodec.encode(w)
            val savedSettings=context.getSharedPreferences("launcher_settings",Context.MODE_PRIVATE).edit()
                .putString("json",LauncherSettingsStore.encode(settings)).commit()
            val savedWorkspace=context.getSharedPreferences("workspace",Context.MODE_PRIVATE).edit()
                .putInt("pages",w.pages).putString("assignments",encoded.getJSONObject("assignments").toString())
                .putString("folders",encoded.getJSONArray("folders").toString()).putString("dock",encoded.getJSONArray("dock").toString())
                .putString("dockFolders",encoded.getJSONArray("dockFolders").toString()).commit()
            savedSettings && savedWorkspace && journal.edit().clear().commit()
        }.getOrDefault(false)
    }
}
