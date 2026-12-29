package com.rahim.paperlauncher
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
/** Real RemoteViews provider shipped only in the test APK, never the launcher. */
class TestWidgetProvider:AppWidgetProvider() {
    override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray) {
        ids.forEach {id->val layout=context.resources.getIdentifier("test_remote_widget","layout",context.packageName);val text=context.resources.getIdentifier("widget_text","id",context.packageName);val views=RemoteViews(context.packageName,layout);views.setTextViewText(text,"Fasa touch widget");manager.updateAppWidget(id,views)}
    }
}
