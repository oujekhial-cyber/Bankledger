package com.rahim.paperlauncher
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
/** Real RemoteViews provider shipped only in the test APK, never the launcher. */
class TestWidgetProvider:AppWidgetProvider() {
    override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray) {
        ids.forEach {id->val views=RemoteViews("android",android.R.layout.simple_list_item_1);views.setTextViewText(android.R.id.text1,"Fasa touch widget");manager.updateAppWidget(id,views)}
    }
}
