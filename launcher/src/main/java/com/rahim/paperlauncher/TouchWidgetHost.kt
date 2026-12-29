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
    var onVisualBounds:(android.graphics.RectF?)->Unit = {}
    private val backgroundInk=WidgetBackgroundInk()
    private var lastVisual:android.graphics.RectF?=null
    private val visualListener=android.view.ViewTreeObserver.OnPreDrawListener {
        val next=visualBounds()
        if(next!=lastVisual) {lastVisual=next?.let {android.graphics.RectF(it)};onVisualBounds(next)}
        true
    }
    override fun onAttachedToWindow() {
        super.onAttachedToWindow();lastVisual=null
        viewTreeObserver.addOnPreDrawListener(visualListener)
    }
    /** Provider content, not host touch padding. Drawable alpha only; no screen capture, text recognition or retained pixels. */
    internal fun visualBounds():android.graphics.RectF? {
        val result=android.graphics.RectF();var visited=0
        fun visit(view:android.view.View) {
            if(++visited>128 || view.visibility!=VISIBLE || view.alpha<=.01f || view.width<=0 || view.height<=0)return
            val background=view.background
            val backgroundBounds=background?.takeIf {it.alpha>0}?.let {backgroundInk.bounds(it,view.width,view.height)}
            val imageBounds=(view as? android.widget.ImageView)?.let {image ->image.drawable?.let {drawable ->
                val d=drawable.bounds
                backgroundInk.bounds(drawable,d.width().coerceAtLeast(1),d.height().coerceAtLeast(1))?.apply {
                    offset(d.left.toFloat(),d.top.toFloat());image.imageMatrix.mapRect(this)
                    offset(image.paddingLeft.toFloat(),image.paddingTop.toFloat())
                }?.takeIf {it.intersect(0f,0f,view.width.toFloat(),view.height.toFloat())}
            }}
            val ink=backgroundBounds?.apply {imageBounds?.let {union(it)}} ?: imageBounds
            if(view is android.widget.ImageView && ink==null)return
            val group=view as? android.view.ViewGroup
            if(ink!=null || group==null) {
                if(view is android.widget.Space)return
                val rect=android.graphics.Rect(0,0,view.width,view.height)
                offsetDescendantRectToMyCoords(view,rect)
                val measured=ink?.let {android.graphics.RectF(it).apply {offset(rect.left.toFloat(),rect.top.toFloat())}} ?: android.graphics.RectF(rect)
                if(!measured.isEmpty)result.union(measured)
            } else for(i in 0 until group.childCount)visit(group.getChildAt(i))
        }
        for(i in 0 until childCount)visit(getChildAt(i))
        if(!result.intersect(paddingLeft.toFloat(),paddingTop.toFloat(),(width-paddingRight).toFloat(),(height-paddingBottom).toFloat()))return null
        return result.takeUnless {it.isEmpty}
    }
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
    override fun onDetachedFromWindow() {removeCallbacks(hold);if(viewTreeObserver.isAlive)viewTreeObserver.removeOnPreDrawListener(visualListener);onVisualBounds(null);super.onDetachedFromWindow()}
}

internal fun widgetReorderTarget(index:Int,deltaDp:Float,heightDp:Int,count:Int):Int =
    (index+(deltaDp/(heightDp+14).coerceAtLeast(94)).toInt()).coerceIn(0,(count-1).coerceAtLeast(0))
internal fun widgetWidth(value:Float):Float = if(value.isFinite())value.coerceIn(.35f,1f) else 1f
