package com.rahim.paperlauncher

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import kotlin.math.hypot

/** Leaves normal RemoteViews clicks/scrolling alone until a stationary long press succeeds. */
internal class TouchWidgetHost(context:Context,id:Int):AppWidgetHost(context,id) {
    override fun onCreateView(context:Context,appWidgetId:Int,appWidget:AppWidgetProviderInfo):AppWidgetHostView = TouchWidgetView(context)
}
internal class TouchWidgetView(context:Context):AppWidgetHostView(context) {
    // Own an otherwise unhandled DOWN so the home blank-area recognizer cannot
    // mistake a non-clickable RemoteViews surface for empty wallpaper.
    init {isClickable=true}
    var onEdit:()->Unit = {}
    private var downX=0f;private var downY=0f
    private var editing=false
    private val slop=ViewConfiguration.get(context).scaledTouchSlop
    private val hold=Runnable {
        if(isAttachedToWindow) {
            editing=true;performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            parent?.requestDisallowInterceptTouchEvent(true);onEdit()
        }
    }
    override fun onInterceptTouchEvent(event:MotionEvent):Boolean {
        when(event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                editing=false;downX=event.x;downY=event.y
                removeCallbacks(hold);postDelayed(hold,ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> if(hypot(event.x-downX,event.y-downY)>slop)removeCallbacks(hold)
            MotionEvent.ACTION_POINTER_DOWN -> removeCallbacks(hold)
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL -> removeCallbacks(hold)
        }
        return editing || super.onInterceptTouchEvent(event)
    }
    override fun onTouchEvent(event:MotionEvent):Boolean {
        if(editing) {
            if(event.actionMasked==MotionEvent.ACTION_UP || event.actionMasked==MotionEvent.ACTION_CANCEL) {
                editing=false;parent?.requestDisallowInterceptTouchEvent(false)
            }
            return true
        }
        return super.onTouchEvent(event)
    }
    override fun onDetachedFromWindow() {removeCallbacks(hold);super.onDetachedFromWindow()}
}

internal fun widgetReorderTarget(index:Int,deltaDp:Float,heightDp:Int,count:Int):Int =
    (index+(deltaDp/(heightDp+14).coerceAtLeast(94)).toInt()).coerceIn(0,(count-1).coerceAtLeast(0))
internal fun widgetWidth(value:Float):Float = if(value.isFinite())value.coerceIn(.35f,1f) else 1f
