package com.rahim.paperlauncher

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Owns real Android widget IDs and the bind/configure/cancel lifecycle. No fake widgets. */
internal class WidgetController(private val activity: ComponentActivity) {
    var onAdded:(Int)->Unit = {}
    private val prefs = activity.getSharedPreferences("widgets", Activity.MODE_PRIVATE)
    private val manager = AppWidgetManager.getInstance(activity)
    private val host = TouchWidgetHost(activity, 4301)
    var ids by mutableStateOf(prefs.getString("ids", "")!!.split(',').mapNotNull { it.toIntOrNull() })
        private set
    private var pending: Int
        get() = prefs.getInt("pending", -1)
        set(value) { prefs.edit().putInt("pending",value).apply() }
    private val configureResult = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) complete() else cancel()
    }
    private val bindResult = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && manager.getAppWidgetInfo(pending) != null) configure() else cancel()
    }
    private val editResult = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    fun start() { try { host.startListening() } catch (_: RuntimeException) { message("ارتباط با سرویس ویجت برقرار نشد") } }
    fun stop() { try { host.stopListening() } catch (_: RuntimeException) { } }
    fun providers(): List<AppWidgetProviderInfo> = manager.installedProviders.sortedBy { it.loadLabel(activity.packageManager).toString() }
    fun add(provider: AppWidgetProviderInfo) {
        cancel()
        pending = host.allocateAppWidgetId()
        try {
            if (manager.bindAppWidgetIdIfAllowed(pending, provider.profile, provider.provider, null)) configure()
            else bindResult.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pending)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,provider.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE,provider.profile))
        } catch (_: RuntimeException) { cancel(); message("امکان افزودن این ویجت وجود ندارد") }
    }
    private fun configure() {
        val info = manager.getAppWidgetInfo(pending)
        if (info == null) { cancel(); return }
        val component = info.configure
        if (component == null) { complete(); return }
        try {
            configureResult.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                .setComponent(component).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pending))
        } catch (_: RuntimeException) { cancel(); message("تنظیمات این ویجت باز نشد") }
    }
    private fun complete() {
        val id = pending
        if (id != -1 && manager.getAppWidgetInfo(id) != null) {
            ids = (ids + id).distinct(); persist(); onAdded(id)
        }
        pending = -1
    }
    private fun cancel() {
        if (pending != -1) host.deleteAppWidgetId(pending)
        pending = -1
    }
    fun info(id: Int): AppWidgetProviderInfo? = manager.getAppWidgetInfo(id)
    fun createView(id: Int): AppWidgetHostView = host.createView(activity,id,manager.getAppWidgetInfo(id))
    fun remove(id: Int) {
        host.deleteAppWidgetId(id); ids = ids-id; persist()
        prefs.edit().remove("height:$id").remove("width:$id").apply()
    }
    fun height(id: Int): Int = prefs.getInt("height:$id", maxOf(120, ((info(id)?.minHeight ?: 120)/activity.resources.displayMetrics.density).toInt())).coerceIn(80,480)
    fun resize(id: Int, height: Int) { prefs.edit().putInt("height:$id",height.coerceIn(80,480)).apply() }
    fun width(id:Int):Float=widgetWidth(prefs.getFloat("width:$id",1f))
    fun resizeWidth(id:Int,fraction:Float) {prefs.edit().putFloat("width:$id",widgetWidth(fraction)).apply()}
    fun moveUp(id:Int)=moveTo(id,ids.indexOf(id)-1)
    fun moveTo(id:Int,index:Int) {
        if(id !in ids)return
        val list=ids.toMutableList();list.remove(id);list.add(index.coerceIn(0,list.size),id);ids=list;persist()
    }
    fun edit(id:Int) {
        val configure=info(id)?.configure ?: return message("این ویجت تنظیمات جداگانه ندارد")
        try {editResult.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).setComponent(configure).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id))}
        catch(_:RuntimeException) {message("تنظیمات این ویجت در دسترس نیست")}
    }
    fun setSize(view: AppWidgetHostView, width: Int, height: Int) {
        view.updateAppWidgetSize(Bundle(),width,height,width,height)
    }
    private fun persist() { prefs.edit().putString("ids",ids.joinToString(",")).apply() }
    private fun message(text: String) { Toast.makeText(activity,text,Toast.LENGTH_LONG).show() }
}
