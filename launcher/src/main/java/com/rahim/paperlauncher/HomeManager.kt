package com.rahim.paperlauncher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import java.util.UUID

@Composable
internal fun HomeManager(s:LauncherSettings,w:WorkspaceSnapshot,apps:List<AppEntry>,onEdit:(HomeEdit)->Boolean,onClose:()->Unit,canUndo:Boolean=false,canRedo:Boolean=false,onUndo:()->Boolean={false},onRedo:()->Boolean={false}) {
    var selected by rememberSaveable {mutableStateOf(emptyList<String>())}
    var name by rememberSaveable {mutableStateOf("")}
    var removing by remember {mutableStateOf(false)}
    var failed by remember {mutableStateOf(false)}
    val labels=apps.associate {it.component.flattenToString() to it.label}
    val valid=selected.filter {it in s.pinned && it !in s.hidden}
    val enabled=valid.isNotEmpty() && !s.homeLocked
    LaunchedEffect(s.pinned,s.hidden,s.homeLocked) {selected=if(s.homeLocked)emptyList() else valid}
    fun apply(edit:HomeEdit) {if(onEdit(edit)) {failed=false;selected=emptyList()} else failed=true}
    AlertDialog(onDismissRequest=onClose,title={Text("مدیریت گروهی خانه")},text={
        Column(Modifier.heightIn(max=470.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Row {
                TextButton(enabled=canUndo,onClick={failed=!onUndo();selected=emptyList()},modifier=Modifier.testTag("home-undo")){Text("واگرد")}
                TextButton(enabled=canRedo,onClick={failed=!onRedo();selected=emptyList()},modifier=Modifier.testTag("home-redo")){Text("ازنو")}
            }
            Text("واگرد/ازنو فقط برای عملیات گروهی این نشست و حذف آخرین صفحه است؛ تغییر ساختاری خارج از آن، سابقهٔ ناسازگار را غیرفعال می‌کند.",style=MaterialTheme.typography.bodySmall)
            Text("${valid.size} میان‌بر انتخاب شده؛ برنامه‌ها حذف یا متوقف نمی‌شوند.")
            if(s.homeLocked)Text("چیدمان خانه قفل است؛ از تنظیمات یا منوی خانه بازش کنید.")
            Row {
                TextButton(enabled=!s.homeLocked,onClick={selected=s.pinned.filterNot {it in s.hidden}}){Text("انتخاب همه")}
                TextButton(onClick={selected=emptyList()}){Text("پاک‌کردن انتخاب")}
            }
            s.pinned.forEach {id ->
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Checkbox(checked=id in valid,enabled=!s.homeLocked,onCheckedChange={checked->selected=if(checked)(selected+id).distinct() else selected-id},modifier=Modifier.testTag("home-select:$id").semantics {contentDescription=labels[id] ?: id})
                    Text(labels[id] ?: id,modifier=Modifier.weight(1f))
                }
            }
            if(s.pinned.isEmpty())Text("میان‌بری در خانه نیست؛ از منوی برنامه به خانه اضافه کنید.")
            Text("انتقال انتخاب‌ها به صفحه")
            Row(Modifier.fillMaxWidth()) {repeat(w.pages) {page ->
                TextButton(enabled=enabled,onClick={apply(HomeEdit.Page(valid,page))},modifier=Modifier.testTag("home-bulk-page:$page")){Text("${page+1}")}
            }}
            Text("انتقال انتخاب‌ها به پوشه")
            w.folders.forEach {folder ->
                TextButton(enabled=enabled,onClick={apply(HomeEdit.Folder(valid,folder.id))},modifier=Modifier.testTag("home-bulk-folder:"+folder.id)){Text(folder.name)}
            }
            OutlinedTextField(name,{name=it.take(30)},singleLine=true,label={Text("نام پوشهٔ تازه")},modifier=Modifier.testTag("home-bulk-folder-name"))
            TextButton(enabled=enabled && w.folders.size<30,onClick={apply(HomeEdit.Group(valid,UUID.randomUUID().toString(),name))},modifier=Modifier.testTag("home-bulk-create")){Text("ساخت پوشه از انتخاب‌ها")}
            TextButton(enabled=enabled,onClick={removing=true},modifier=Modifier.testTag("home-bulk-remove")){Text("برداشتن میان‌برهای انتخابی")}
            if(failed)Text("تغییر انجام نشد: چیدمان قفل، مقصد نامعتبر یا پر است؛ یا ذخیره کامل نشد. پشتیبان را نگه دارید.")
        }
    },confirmButton={TextButton(onClick=onClose){Text("بستن")}})
    if(removing)AlertDialog(onDismissRequest={removing=false},title={Text("برداشتن ${valid.size} میان‌بر از خانه؟")},text={Text("فقط میان‌برهای خانه برداشته می‌شوند. خود برنامه، داده‌هایش و میان‌بر داک حذف نمی‌شوند.")},
        confirmButton={TextButton(onClick={apply(HomeEdit.Remove(valid));removing=false},modifier=Modifier.testTag("home-bulk-remove-confirm")){Text("برداشتن میان‌برها")}},
        dismissButton={TextButton(onClick={removing=false}){Text("انصراف")}})
}
