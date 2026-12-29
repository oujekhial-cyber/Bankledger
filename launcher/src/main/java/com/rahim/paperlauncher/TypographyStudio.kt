package com.rahim.paperlauncher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Draft is local: dismiss/back/cancel never modifies live settings. Existing palettes only. */
@Composable
internal fun TypographyStudio(s:LauncherSettings,onChange:(LauncherSettings)->Unit,onClose:()->Unit) {
    var draft by remember {mutableStateOf(s.typography)}
    var palette by remember {mutableStateOf(s.palette)}
    AlertDialog(onDismissRequest=onClose,title={Text("پیش‌نمایش قلم و رنگ")},text={
        Column(Modifier.heightIn(max=480.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            SettingChoices("قلم داخلی",draft.family,listOf("system" to "سیستم","serif" to "Serif","mono" to "Monospace")) {draft=draft.copy(family=it)}
            SettingSlider("اندازهٔ متن تم (%)",draft.scalePercent.toFloat(),85f..125f) {draft=draft.copy(scalePercent=it.roundToInt())}
            SettingChoices("پالت موجود",palette,listOf("rose" to "رز","ocean" to "اقیانوس","forest" to "جنگل")) {palette=it}
            MaterialTheme(typography=draft.styles(),colorScheme=MaterialTheme.colorScheme.copy(primary=accentColor(palette))) {
                Surface(tonalElevation=2.dp) {Column(Modifier.padding(12.dp)) {
                    Text("خانهٔ شما · Your Home",style=MaterialTheme.typography.titleLarge)
                    Text("پیش‌نمایش فارسی و English 123",style=MaterialTheme.typography.bodyMedium)
                    Text("رنگ انتخاب‌شده",color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelLarge)
                }}
            }
            Text("قلم و مقیاس روی متن‌های وابسته به تم اعمال می‌شود؛ اندازهٔ اختصاصی ساعت و برچسب آیکون مستقل است. مقیاس دسترس‌پذیری سیستم حفظ می‌شود.",style=MaterialTheme.typography.bodySmall)
        }
    },confirmButton={TextButton(onClick={onChange(s.copy(typography=draft.validated(),palette=palette));onClose()},modifier=Modifier.testTag("typography-apply")){Text("اعمال")}},
        dismissButton={TextButton(onClick=onClose,modifier=Modifier.testTag("typography-cancel")){Text("انصراف")}})
}
