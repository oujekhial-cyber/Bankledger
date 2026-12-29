package com.rahim.paperlauncher

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import org.json.JSONObject

internal data class LauncherTypography(val family:String="system",val scalePercent:Int=100) {
    fun validated()=copy(family=family.takeIf {it in listOf("system","serif","mono")} ?: "system",scalePercent=scalePercent.coerceIn(85,125))
    fun encode()=validated().let {JSONObject().put("family",it.family).put("scalePercent",it.scalePercent)}
    fun styles():Typography {
        val s=validated();val base=Typography()
        val family=when(s.family) {"serif"->FontFamily.Serif;"mono"->FontFamily.Monospace;else->FontFamily.Default}
        fun TextStyle.scaled()=copy(fontFamily=family,fontSize=fontSize*(s.scalePercent/100f),lineHeight=lineHeight*(s.scalePercent/100f))
        return Typography(displayLarge=base.displayLarge.scaled(),displayMedium=base.displayMedium.scaled(),displaySmall=base.displaySmall.scaled(),
            headlineLarge=base.headlineLarge.scaled(),headlineMedium=base.headlineMedium.scaled(),headlineSmall=base.headlineSmall.scaled(),
            titleLarge=base.titleLarge.scaled(),titleMedium=base.titleMedium.scaled(),titleSmall=base.titleSmall.scaled(),
            bodyLarge=base.bodyLarge.scaled(),bodyMedium=base.bodyMedium.scaled(),bodySmall=base.bodySmall.scaled(),
            labelLarge=base.labelLarge.scaled(),labelMedium=base.labelMedium.scaled(),labelSmall=base.labelSmall.scaled())
    }
    companion object {
        fun decode(j:JSONObject?)=if(j==null)LauncherTypography() else LauncherTypography(j.optString("family","system"),j.optInt("scalePercent",100)).validated()
    }
}
