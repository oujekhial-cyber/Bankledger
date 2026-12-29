package com.rahim.paperlauncher

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.util.UUID

@Composable
internal fun DrawerFolderDialog(id:String,apps:List<AppEntry>,s:LauncherSettings,onChange:(LauncherSettings)->Unit,
    onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,onClose:()->Unit) {
    val folder=s.drawer.folders.firstOrNull {it.id==id} ?: return
    var name by remember(id) {mutableStateOf(folder.name)}
    var picker by remember {mutableStateOf(false)}
    var deleting by remember {mutableStateOf(false)}
    val byId=apps.associateBy {it.component.flattenToString()}
    val localSurfaces=remember {mutableStateMapOf<String,RainSurface>()}
    AlertDialog(onDismissRequest=onClose,title={Text(folder.name)},text={
        Column(Modifier.heightIn(max=440.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name,{name=it.take(40)},label={Text(drawerText("نام پوشه"))},singleLine=true,modifier=Modifier.testTag("drawer-folder-name"))
            TextButton(onClick={onChange(s.copy(drawer=s.drawer.copy(folders=s.drawer.folders.map {if(it.id==id)it.copy(name=name) else it})))}) {Text(drawerText("ذخیرهٔ نام"))}
            TextButton(onClick={picker=true}){Text(drawerText("انتخاب برنامه‌های پوشه"))}
            val members=folder.members.filterNot {it in s.hidden}.mapNotNull {byId[it]}
            if(members.isEmpty())Text(drawerText("پوشه خالی است یا اعضای آن فعلاً در دسترس نیستند."))
            members.forEach {app ->
                AppCard(app,s.copy(showLabels=true,iconSize=s.drawer.iconSize,cardHeight=s.drawer.cardHeight,labelSize=s.drawer.labelSize),localSurfaces,
                    {onClose();onOpen(it)},onMenu,surfacePrefix="drawer:member:")
            }
            TextButton(onClick={deleting=true}){Text(drawerText("حذف پوشه و حفظ برنامه‌ها"))}
        }
    },confirmButton={TextButton(onClick=onClose){Text(drawerText("بستن پوشه"))}})
    if(picker)DockAppPicker(apps.filter {it.component.flattenToString() !in s.hidden},folder.members.toSet(),64,{picker=false}) {selected ->
        onChange(s.copy(drawer=s.drawer.withFolderMembers(id,selected.toList())));picker=false
    }
    if(deleting)AlertDialog(onDismissRequest={deleting=false},title={Text(drawerText("حذف پوشه؟"))},text={Text(drawerText("فقط گروه‌بندی برداشته می‌شود؛ برنامه‌ها به فهرست اصلی برمی‌گردند و حذف نمی‌شوند."))},
        confirmButton={TextButton(onClick={onChange(s.copy(drawer=s.drawer.copy(folders=s.drawer.folders.filterNot {it.id==id})));onClose()}){Text(drawerText("حذف پوشه"))}},
        dismissButton={TextButton(onClick={deleting=false}){Text(drawerText("انصراف"))}})
}

@Composable
internal fun NewDrawerFolder(s:LauncherSettings,onChange:(LauncherSettings)->Unit,onCreated:(String)->Unit,onClose:()->Unit) {
    var name by remember {mutableStateOf("")}
    val fallback=drawerText("پوشه")
    AlertDialog(onDismissRequest=onClose,title={Text(drawerText("پوشهٔ جدید"))},text={
        OutlinedTextField(name,{name=it.take(40)},label={Text(drawerText("نام پوشه"))},singleLine=true,modifier=Modifier.testTag("drawer-new-folder-name"))
    },confirmButton={TextButton(enabled=s.drawer.folders.size<20,onClick={
        val id=UUID.randomUUID().toString()
        onChange(s.copy(drawer=s.drawer.copy(folders=s.drawer.folders+DrawerFolder(id,name.ifBlank {fallback},emptyList()))))
        onClose();onCreated(id)
    }){Text(drawerText("ساخت پوشه"))}},dismissButton={TextButton(onClick=onClose){Text(drawerText("انصراف"))}})
}
