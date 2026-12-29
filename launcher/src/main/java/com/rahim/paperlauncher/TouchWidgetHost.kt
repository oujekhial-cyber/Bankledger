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
    var onEditDrag:(Float,Float)->Unit = {_,_->}
    var onEditDrop:()->Unit = {}
    var onEditCancel:()->Unit = {}
    private var rawX=0f;private var rawY=0f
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
                editing=false;downX=event.x;downY=event.y;rawX=event.rawX;rawY=event.rawY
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
            when(event.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    val x=event.rawX;val y=event.rawY
                    onEditDrag(x-rawX,y-rawY);rawX=x;rawY=y
                }
                MotionEvent.ACTION_UP -> {editing=false;parent?.requestDisallowInterceptTouchEvent(false);onEditDrop()}
                MotionEvent.ACTION_CANCEL -> {editing=false;parent?.requestDisallowInterceptTouchEvent(false);onEditCancel()}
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
