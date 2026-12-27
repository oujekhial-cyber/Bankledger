package com.rahim.paperlauncher

import android.graphics.Paint
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas

/** Analytic GPU-lit water sprites on API 33+. Not a background-refraction/fluid solver. */
internal class WaterPainter {
    private val gpu = if (Build.VERSION.SDK_INT >= 33) GpuWater() else null
    private var index = 0
    fun begin() { index = 0 }
    fun paint(scope: DrawScope, x: Float, y: Float, radius: Float, stretch: Float, alpha: Float) {
        if (radius < .15f || alpha <= 0) return
        if (Build.VERSION.SDK_INT >= 33 && gpu != null) {
            gpu.draw(scope, index++, x, y, radius, stretch, alpha)
        } else with(scope) {
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha=alpha*.45f), Color(0xFF849CAA).copy(alpha=alpha*.06f)),
                center=Offset(x-radius*.25f,y-radius*.3f), radius=radius*1.4f), radius, Offset(x,y))
            drawCircle(Color.White.copy(alpha=alpha*.45f), radius*.18f, Offset(x-radius*.28f,y-radius*.32f))
        }
    }
}

@RequiresApi(33)
private class GpuWater {
    private val paints = mutableListOf<Paint>()
    private val shaders = mutableListOf<RuntimeShader>()
    fun draw(scope: DrawScope, index: Int, x: Float, y: Float, r: Float, stretch: Float, opacity: Float) {
        while (shaders.size <= index) {
            val shader = RuntimeShader(SOURCE)
            shaders += shader
            paints += Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        }
        shaders[index].apply {
            setFloatUniform("center", x, y)
            setFloatUniform("extent", r, r*stretch)
            setFloatUniform("opacity", opacity)
        }
        scope.drawContext.canvas.nativeCanvas.drawRect(x-r,y-r*stretch,x+r,y+r*stretch,paints[index])
    }
    companion object {
        private const val SOURCE = """
            uniform float2 center;
            uniform float2 extent;
            uniform float opacity;
            half4 main(float2 position) {
                float2 p = (position-center)/extent;
                float q = dot(p,p);
                if (q >= 1.0) return half4(0.0);
                float z = sqrt(max(0.001, 1.0-q));
                float3 normal = normalize(float3(p,z));
                float3 light = normalize(float3(-0.45,-0.65,1.0));
                float spec = pow(max(0.0,dot(normal,light)),32.0);
                float rim = pow(1.0-z,3.0);
                float mask = 1.0-smoothstep(0.78,1.0,q);
                float a = opacity*mask*(0.035+0.22*rim+0.62*spec);
                float3 tint = mix(float3(0.40,0.52,0.59),float3(1.0),clamp(spec+rim*0.5,0.0,1.0));
                return half4(tint*a,a);
            }
        """
    }
}
