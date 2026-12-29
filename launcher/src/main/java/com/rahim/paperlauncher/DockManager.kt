package com.rahim.paperlauncher

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DockManager(apps:List<AppEntry>,s:LauncherSettings,workspace:WorkspaceStore,editing:Boolean,
    onEdit:()->Unit,onSettings:()->Unit,onFolder:(String)->Unit,onClose:()->Unit) {
    var picker by remember {mutableStateOf(false)}
    var newFolder by remember {mutableStateOf(false)}
    var folderName by remember {mutableStateOf("")}
    val defaultFolderName=dockText("پوشه")
    val names=apps.associate {it.component.flattenToString() to it.label}
    ModalBottomSheet(onDismissRequest=onClose,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxWidth().heightIn(max=540.dp).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(dockText("مدیریت داک"),style=MaterialTheme.typography.titleLarge)
            Text("${workspace.dock.size} / ${DockAdmission.limit(s.dock)} "+dockText("جایگاه؛ پوشه یک جایگاه است."))
            Text(dockText("واگرد فقط ویرایش محتوای داک در همین نشست است؛ انتقال بین خانه و داک تاریخچه را پاک می‌کند."))
            TextButton(onClick={onClose();onSettings()}) {Text(dockText("تنظیمات و ظاهر داک"))}
            if(s.dock.locked)Text(dockText("چیدمان داک قفل است؛ برای تغییر، قفل را در تنظیمات داک بردارید."))
            else {
                TextButton(onClick={onClose();onEdit()}) {Text(dockText(if(editing)"پایان جابه‌جایی داک" else "جابه‌جایی لمسی خانه و داک"))}
                Text(dockText("در حالت ویرایش، نگه دارید و بکشید؛ رهاکردن روی پوشه، برنامه را به آن اضافه می‌کند. انتقال بین خانه و داک نیاز به جای خالی دارد."),style=MaterialTheme.typography.bodySmall)
                Row {
                    TextButton(enabled=workspace.canUndoDock,onClick=workspace::undoDock){Text(dockText("واگرد داک"))}
                    TextButton(enabled=workspace.canRedoDock,onClick=workspace::redoDock){Text(dockText("ازنو داک"))}
                }
                TextButton(enabled=workspace.dock.size<DockAdmission.limit(s.dock),onClick={picker=true}){Text(dockText("افزودن برنامه به داک"))}
                TextButton(enabled=workspace.dock.size<DockAdmission.limit(s.dock),onClick={newFolder=true}){Text(dockText("ساخت پوشه در داک"))}
                workspace.dock.forEachIndexed {index,id ->
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        val folder=workspace.dockFolders.firstOrNull {it.key==id}
                        Text(folder?.name ?: names[id] ?: id.substringAfterLast('/'),modifier=Modifier.weight(1f))
                        TextButton(enabled=index>0,onClick={workspace.moveInDock(id,-1)}){Text(dockText("قبلی"))}
                        TextButton(enabled=index<workspace.dock.lastIndex,onClick={workspace.moveInDock(id,1)}){Text(dockText("بعدی"))}
                        // Folder deletion is confirmed in its own editor; never silently discard membership.
                        TextButton(onClick={if(folder!=null)onFolder(id) else workspace.removeFromDock(id)}){Text(dockText(if(folder!=null)"ویرایش" else "برداشتن"))}
                    }
                }
            }
            TextButton(onClick=onClose){Text(dockText("بستن مدیریت داک"))}
        }
    }
    if(picker) DockAppPicker(apps.filter {it.component.flattenToString() !in s.hidden},workspace.dock.filterNot {it.startsWith(DOCK_FOLDER_PREFIX)}.toSet(),
        (DockAdmission.limit(s.dock)-workspace.dock.count {it.startsWith(DOCK_FOLDER_PREFIX)}).coerceAtLeast(0),onClose={picker=false}) {selected ->
        workspace.dock.filterNot {it.startsWith(DOCK_FOLDER_PREFIX)}.filterNot {it in selected}.forEach(workspace::removeFromDock)
        selected.forEach {workspace.addToDock(it,DockAdmission.limit(s.dock))};picker=false
    }
    if(newFolder) AlertDialog(onDismissRequest={newFolder=false},title={Text(dockText("پوشهٔ داک"))},text={
        OutlinedTextField(folderName,{folderName=it.take(30)},label={Text(dockText("نام پوشه"))},singleLine=true)
    },confirmButton={TextButton(onClick={if(workspace.dock.size<DockAdmission.limit(s.dock))workspace.createDockFolder(folderName.ifBlank {defaultFolderName})?.let(onFolder);newFolder=false}){Text(dockText("ساخت"))}},
        dismissButton={TextButton(onClick={newFolder=false}){Text(dockText("انصراف"))}})
}

@Composable
internal fun DockAppPicker(apps:List<AppEntry>,initial:Set<String>,limit:Int,onClose:()->Unit,onSave:(Set<String>)->Unit) {
    var selected by remember {mutableStateOf(initial)}
    var query by remember {mutableStateOf("")}
    AlertDialog(onDismissRequest=onClose,title={Text(dockText("انتخاب برنامه‌ها")+" (${selected.size}/$limit)")},text={
        Column {
            OutlinedTextField(query,{query=it},label={Text(dockText("جستجوی برنامه"))},singleLine=true)
            LazyColumn(Modifier.heightIn(max=320.dp)) {
                items(apps.filter {it.label.contains(query,true)},key={it.component.flattenToString()}) {app ->
                    val id=app.component.flattenToString()
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        Checkbox(checked=id in selected,enabled=id in selected || selected.size<limit,
                            onCheckedChange={selected=if(it)selected+id else selected-id},modifier=Modifier.testTag("dock-pick:$id").semantics {contentDescription=app.label})
                        Image(app.icon.asImageBitmap(),null,Modifier.size(28.dp))
                        Text(app.label,modifier=Modifier.padding(start=8.dp).weight(1f))
                    }
                }
            }
        }
    },confirmButton={TextButton(onClick={onSave(selected)}){Text(dockText("ذخیرهٔ انتخاب"))}},
        dismissButton={TextButton(onClick=onClose){Text(dockText("انصراف"))}})
}

@Composable
internal fun DockFolderDialog(key:String,apps:List<AppEntry>,s:LauncherSettings,workspace:WorkspaceStore,
    onOpen:(AppEntry)->Unit,onToHome:((String)->Unit)?,onClose:()->Unit) {
    val folder=workspace.dockFolders.firstOrNull {it.key==key} ?: return
    var name by remember(key) {mutableStateOf(folder.name)}
    var picker by remember {mutableStateOf(false)}
    var deleting by remember {mutableStateOf(false)}
    val byId=apps.associateBy {it.component.flattenToString()}
    AlertDialog(onDismissRequest=onClose,title={Text(folder.name)},text={
        Column(Modifier.launcherFolderEntry(key).heightIn(max=440.dp).verticalScroll(rememberScrollState())) {
            if(!s.dock.locked) {
                OutlinedTextField(name,{name=it.take(30)},label={Text(dockText("نام پوشهٔ داک"))},singleLine=true,modifier=Modifier.testTag("dock-folder-name"))
                TextButton(onClick={workspace.editDockFolder(key,name,folder.cover)}){Text(dockText("ذخیرهٔ نام پوشه"))}
                TextButton(onClick={picker=true}){Text(dockText("انتخاب محتوای پوشه"))}
                Text(dockText("روی «جلد» بزنید تا آیکون اصلی همان برنامه، جلد پوشه شود؛ در حالت خودکار چند آیکون دیده می‌شود."),style=MaterialTheme.typography.bodySmall)
                TextButton(onClick={workspace.editDockFolder(key,name,"")}){Text(dockText("جلد خودکار پوشه"))}
            }
            if(folder.members.isEmpty())Text(dockText("پوشه خالی است"))
            folder.members.filterNot {it in s.hidden}.forEach {id ->
                val app=byId[id]
                Row(verticalAlignment=Alignment.CenterVertically) {
                    TextButton(enabled=app!=null,onClick={if(app!=null){onClose();onOpen(app)}},modifier=Modifier.weight(1f)) {
                        if(app!=null)Image(app.icon.asImageBitmap(),null,Modifier.size(28.dp))
                        Text(app?.label ?: dockText("برنامه فعلاً در دسترس نیست"))
                    }
                    if(!s.dock.locked) {
                        TextButton(onClick={workspace.editDockFolder(key,name,id)}){Text(dockText(if(folder.cover==id)"جلد ✓" else "جلد"))}
                        TextButton(enabled=workspace.dock.size<DockAdmission.limit(s.dock) || id in workspace.dock,
                            onClick={if(id in workspace.dock || workspace.dock.size<DockAdmission.limit(s.dock))workspace.extractFromDockFolder(key,id)}){Text(dockText("به داک"))}
                    }
                }
            }
            if(!s.dock.locked) {
                if(onToHome!=null)TextButton(onClick={onToHome(key);onClose()}){Text(dockText("انتقال پوشه به صفحهٔ فعلی خانه"))}
                TextButton(onClick={deleting=true}){Text(dockText("حذف پوشهٔ داک"))}
            }
        }
    },confirmButton={TextButton(onClick=onClose){Text(dockText("بستن پوشه"))}})
    if(picker) DockAppPicker(apps.filter {it.component.flattenToString() !in s.hidden},folder.members.toSet(),64,{picker=false}) {selected ->
        folder.members.filterNot {it in selected}.forEach {workspace.removeDockMember(key,it)}
        selected.forEach {workspace.addToDockFolder(key,it)};picker=false
    }
    if(deleting)AlertDialog(onDismissRequest={deleting=false},title={Text(dockText("حذف پوشه؟"))},text={Text(dockText("پوشه و میان‌برهای داخل آن از داک برداشته می‌شوند؛ خود برنامه‌ها و میان‌برهای خانه حذف نمی‌شوند. واگرد داک در همین نشست قابل استفاده است."))},
        confirmButton={TextButton(onClick={workspace.removeFromDock(key);onClose()}){Text(dockText("تأیید حذف پوشه"))}},dismissButton={TextButton(onClick={deleting=false}){Text(dockText("انصراف"))}})
}
