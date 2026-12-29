package com.rahim.paperlauncher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy

internal data class BackupPasswordRequest(val text:String,val decrypt:Boolean)

@Composable
internal fun BackupPasswordDialog(decrypt:Boolean,busy:Boolean,onSubmit:(CharArray)->Unit,onCancel:()->Unit) {
    // Intentionally not saveable, logged, stored in preferences or placed in a clipboard.
    var password by remember {mutableStateOf("")}
    var repeat by remember {mutableStateOf("")}
    val valid=password.length in 12..256 && (decrypt || password==repeat)
    AlertDialog(onDismissRequest={if(!busy)onCancel()},properties=DialogProperties(securePolicy=SecureFlagPolicy.SecureOn),
        title={Text(if(decrypt)"بازکردن پشتیبان رمزگذاری‌شده" else "ساخت پشتیبان رمزگذاری‌شده")},text={
            Column {
                Text("عبارت عبور ۱۲ تا ۲۵۶ نویسه. رمز ذخیره یا قابل‌بازیابی نیست؛ آن را جدا و امن نگه دارید. فایل شامل متن یادداشت‌ها و چیدمان است، نه کلید امضا یا شناسهٔ ویجت.")
                OutlinedTextField(password,{password=it.take(256)},enabled=!busy,singleLine=true,label={Text("عبارت عبور")},visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password,autoCorrectEnabled=false),modifier=Modifier.testTag("backup-password"))
                if(!decrypt)OutlinedTextField(repeat,{repeat=it.take(256)},enabled=!busy,singleLine=true,label={Text("تکرار عبارت عبور")},visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password,autoCorrectEnabled=false),modifier=Modifier.testTag("backup-password-repeat"))
                if(busy)LinearProgressIndicator()
            }
        },confirmButton={TextButton(enabled=valid && !busy,onClick={val chars=password.toCharArray();password="";repeat="";onSubmit(chars)},modifier=Modifier.testTag("backup-password-submit")){Text(if(decrypt)"بازکردن" else "رمزگذاری و انتخاب فایل")}},
        dismissButton={TextButton(enabled=!busy,onClick={password="";repeat="";onCancel()}){Text("انصراف")}})
}
