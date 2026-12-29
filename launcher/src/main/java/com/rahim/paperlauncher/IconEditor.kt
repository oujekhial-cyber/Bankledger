package com.rahim.paperlauncher

import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
internal fun IconEditor(app:AppEntry,s:LauncherSettings,onChange:(LauncherSettings)->Unit,onPick:()->Unit,onClose:()->Unit) {
    val id=app.component.flattenToString()
    val item=s.icons.overrides.firstOrNull {it.component==id} ?: AppIconOverride(id)
    var label by rememberSaveable(id) {mutableStateOf(item.label)}
    var error by remember {mutableStateOf(false)}
    fun save(candidate:AppIconOverride) {
        val next=s.icons.replacing(candidate)
        if(next==null)error=true else {onChange(s.copy(icons=next));error=false}
    }
    AlertDialog(onDismissRequest=onClose,title={Text("نام و آیکون اختصاصی")},text={
        Column(Modifier.heightIn(max=460.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Image(app.icon.asImageBitmap(),app.label,Modifier.size(64.dp).testTag("custom-icon-preview"))
            Text("نام اصلی: ${app.originalLabel}",style=MaterialTheme.typography.bodySmall)
            OutlinedTextField(label,{label=it.take(60)},singleLine=true,label={Text("نام دلخواه؛ خالی یعنی نام اصلی")},modifier=Modifier.testTag("custom-icon-label"))
            Text("این تغییر فقط در لانچر است؛ نام و آیکون برنامه در اندروید عوض نمی‌شود. نام اصلی همچنان قابل جستجو است.",style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={save(item.copy(label=label))},modifier=Modifier.testTag("custom-icon-save")){Text("ذخیرهٔ نام")}
            TextButton(onClick=onPick,modifier=Modifier.testTag("custom-icon-pick")){Text("انتخاب عکس برای آیکون")}
            Text("تصویر تا ۲ مگابایت؛ برش مربعی مرکزی و تبدیل به PNG کوچک. فایل داخل پشتیبان ذخیره می‌شود و به مجوز گالری عمومی نیاز ندارد.",style=MaterialTheme.typography.bodySmall)
            TextButton(enabled=item.image.isNotEmpty(),onClick={save(item.copy(image=""))},modifier=Modifier.testTag("custom-icon-remove-image")){Text("بازگرداندن آیکون اصلی/بسته")}
            TextButton(enabled=item.label.isNotEmpty() || item.image.isNotEmpty(),onClick={save(AppIconOverride(id));label=""},modifier=Modifier.testTag("custom-icon-reset")){Text("بازنشانی نام و آیکون این برنامه")}
            if(error)Text("فضای آیکون‌ها پر است؛ ابتدا یک تصویر اختصاصی را حذف کنید.")
        }
    },confirmButton={TextButton(onClick=onClose){Text("بستن")}})
}
