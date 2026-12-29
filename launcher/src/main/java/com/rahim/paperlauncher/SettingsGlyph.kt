package com.rahim.paperlauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import kotlin.math.*

/** Consistent in-house outline pictograms; no copied Microsoft artwork. */
@Composable internal fun SettingsGlyph(index:Int,color:Color,modifier:Modifier=Modifier) {
    Canvas(modifier.size(24.dp)) {
        scale(size.minDimension/24f,pivot=Offset.Zero) {
            val pen=Stroke(1.5f,cap=StrokeCap.Round)
            fun line(x1:Float,y1:Float,x2:Float,y2:Float)=drawLine(color,Offset(x1,y1),Offset(x2,y2),1.5f,StrokeCap.Round)
            when(index) {
                0 -> repeat(4){i->drawRoundRect(color,Offset(3f+(i%2)*11,3f+(i/2)*11),Size(7f,7f),CornerRadius(2f),style=pen)}
                1 -> {
                    drawRoundRect(color,Offset(2f,3f),Size(20f,18f),CornerRadius(3f),style=pen)
                    drawCircle(color,2f,Offset(8f,8f),style=pen)
                    val path=Path().apply {moveTo(3f,18f);lineTo(10f,12f);lineTo(14f,16f);lineTo(18f,12f);lineTo(22f,16f)}
                    drawPath(path,color,style=pen)
                }
                2 -> {drawCircle(color,9f,Offset(12f,12f),style=pen);line(12f,6f,12f,12f);line(12f,12f,16f,14f)}
                3 -> {
                    val hand=Path().apply {moveTo(8f,13f);lineTo(8f,6f);cubicTo(8f,3f,12f,3f,12f,6f);lineTo(12f,11f);cubicTo(17f,8f,21f,11f,20f,15f);lineTo(18f,21f);lineTo(10f,21f);lineTo(4f,15f);cubicTo(2f,12f,6f,10f,8f,13f)}
                    drawPath(hand,color,style=pen)
                }
                4 -> {drawCircle(color,4f,Offset(12f,12f),style=pen);repeat(8){i->val a=i*PI.toFloat()/4;line(12+cos(a)*7,12+sin(a)*7,12+cos(a)*10,12+sin(a)*10)}}
                5 -> {repeat(6){i->drawRoundRect(color,Offset(3f+(i%3)*7,5f+(i/3)*9),Size(4f,5f),CornerRadius(1f),style=pen)}}
                else -> {drawCircle(color,6f,Offset(12f,12f),style=pen);drawCircle(color,2f,Offset(12f,12f),style=pen);repeat(8){i->val a=i*PI.toFloat()/4;line(12+cos(a)*7,12+sin(a)*7,12+cos(a)*9,12+sin(a)*9)}}
            }
        }
    }
}
