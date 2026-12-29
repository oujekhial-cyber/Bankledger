package com.rahim.paperlauncher

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.util.UUID

@Composable
internal fun DrawerFolderDialog(id:String,apps:List<AppEntry>,s:LauncherSettings,onChange:(LauncherSettings)->Unit,
    onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,onClose:()->Unit) {
    val folder=s.drawer.folders.firstOrNull {it.id==id} ?: return
    var name by remember(id,folder.name) {mutableStateOf(folder.name)}
    var rename by remember {mutableStateOf(false)}
    var picker by remember {mutableStateOf(false)}
    var deleting by remember {mutableStateOf(false)}
    var selected by remember {mutableStateOf<AppEntry?>(null)}
    var error by remember {mutableStateOf<String?>(null)}
    val byId=apps.associateBy {it.component.flattenToString()}
    val latest by rememberUpdatedState(s)
    val currentApps by rememberUpdatedState(apps)
    val currentChange by rememberUpdatedState(onChange)
    val drag=remember(id) {DrawerDragController()}
    val state=rememberLazyListState()
    var origin by remember {mutableStateOf(Offset.Zero)}
    fun commit(edit:DrawerEdit) {
        val value=latest
        val result=DrawerEdits.apply(value.drawer,edit,currentApps.map {it.component.flattenToString()}.toSet(),value.hidden)
        if(result.error!=null)error=result.error
        else if(result.settings!=value.drawer)currentChange(value.copy(drawer=result.settings))
    }
    SideEffect {drag.onDrop={item,target ->
        when(target.kind) {
            DrawerTargetKind.EXTRACT -> commit(DrawerEdit.Extract(item.target.id,id))
            DrawerTargetKind.MEMBER -> commit(DrawerEdit.ReorderMember(id,item.target.id,target.id))
            else -> Unit
        }
    }}
    DrawerDragLifecycle(drag,!picker && !rename && !deleting && selected==null && error==null,state)
    Dialog(onDismissRequest=onClose) {
        Surface(Modifier.launcherFolderEntry(id).fillMaxWidth().fillMaxHeight(.94f),shape=MaterialTheme.shapes.large) {
            Box(Modifier.fillMaxSize().onGloballyPositioned {origin=it.positionInRoot()}) {
                Column(Modifier.fillMaxSize().padding(12.dp)) {
                    Text(folder.name,style=MaterialTheme.typography.titleLarge,maxLines=2)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically) {
                        TextButton(onClick={name=folder.name;rename=true}){Text(drawerText("تغییر نام پوشه"))}
                        TextButton(onClick={picker=true}){Text(drawerText("انتخاب برنامه‌های پوشه"))}
                    }
                    Row(Modifier.fillMaxWidth()) {
                        val index=s.drawer.folders.indexOfFirst {it.id==id}
                        TextButton(enabled=index>0,onClick={commit(DrawerEdit.ReorderFolder(id,s.drawer.folders[index-1].id))},modifier=Modifier.testTag("drawer-folder-previous")){Text(drawerText("پوشهٔ قبلی"))}
                        TextButton(enabled=index>=0 && index<s.drawer.folders.lastIndex,onClick={commit(DrawerEdit.ReorderFolder(id,s.drawer.folders[index+1].id))},modifier=Modifier.testTag("drawer-folder-next")){Text(drawerText("پوشهٔ بعدی"))}
                    }
                    Text(drawerText("برای ترتیب اعضا نگه دارید و روی عضو دیگر رها کنید. برای بیرون‌آوردن، روی ناحیهٔ زیر رها کنید."),style=MaterialTheme.typography.bodySmall)
                    val extract=DrawerTarget(DrawerTargetKind.EXTRACT,id)
                    Surface(Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("drawer-extract-target")
                        .drawerTarget(drag,extract).drawerDragFeedback(drag,extract,true),color=MaterialTheme.colorScheme.surfaceContainerHighest) {
                        Box(Modifier.padding(8.dp),contentAlignment=Alignment.Center) {Text(drawerText("بازگرداندن به فهرست برنامه‌ها"))}
                    }
                    val members=folder.members.filterNot {it in s.hidden}.mapNotNull {byId[it]}
                    val localSurfaces=remember {mutableStateMapOf<String,RainSurface>()}
                    LazyColumn(state=state,modifier=Modifier.weight(1f).fillMaxWidth().testTag("drawer-members")
                        .onGloballyPositioned {drag.viewport=it.boundsInRoot()}
                        .drawerDragArea(drag,!picker && !rename && !deleting && selected==null && error==null) {target ->
                            byId[target.id]?.let {DrawerDragItem(target,it.label)}
                        },verticalArrangement=Arrangement.spacedBy(6.dp),contentPadding=PaddingValues(vertical=8.dp)) {
                        if(members.isEmpty())item {Text(drawerText("پوشه خالی است یا اعضای آن فعلاً در دسترس نیستند."))}
                        items(members,key={it.component.flattenToString()}) {app ->
                            val target=DrawerTarget(DrawerTargetKind.MEMBER,app.component.flattenToString())
                            Row(Modifier.fillMaxWidth().drawerTarget(drag,target).drawerDragFeedback(drag,target,true),verticalAlignment=Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) {
                                    AppCard(app,s.copy(showLabels=true,iconSize=s.drawer.iconSize,cardHeight=maxOf(s.drawer.cardHeight,56),labelSize=s.drawer.labelSize),localSurfaces,
                                        {onClose();onOpen(it)},onMenu,allowMenu=false,surfacePrefix="drawer:member:")
                                }
                                TextButton(onClick={selected=app},modifier=Modifier.testTag("drawer-member-options:"+target.id)){Text(drawerText("گزینه‌ها"))}
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth()) {
                        TextButton(onClick={deleting=true},modifier=Modifier.weight(1f)){Text(drawerText("حذف پوشه و حفظ برنامه‌ها"))}
                        TextButton(onClick=onClose,modifier=Modifier.testTag("drawer-folder-close")){Text(drawerText("بستن پوشه"))}
                    }
                }
                DrawerDragGhost(drag,origin,byId)
            }
        }
    }
    if(rename)AlertDialog(onDismissRequest={rename=false},title={Text(drawerText("تغییر نام پوشه"))},text={
        OutlinedTextField(name,{name=it.take(40)},label={Text(drawerText("نام پوشه"))},singleLine=true,modifier=Modifier.testTag("drawer-folder-name"))
    },confirmButton={TextButton(onClick={
        val value=latest
        currentChange(value.copy(drawer=value.drawer.copy(folders=value.drawer.folders.map {if(it.id==id)it.copy(name=name) else it})));rename=false
    }){Text(drawerText("ذخیرهٔ نام"))}},dismissButton={TextButton(onClick={rename=false}){Text(drawerText("انصراف"))}})
    if(picker)DockAppPicker(apps.filter {it.component.flattenToString() !in s.hidden},folder.members.toSet(),64,{picker=false}) {selectedIds ->
        val value=latest
        // Picker cannot erase hidden/uninstalled members that it cannot present to the owner.
        val unavailable=value.drawer.folders.firstOrNull {it.id==id}?.members.orEmpty().filter {it in value.hidden || it !in currentApps.map {app->app.component.flattenToString()}.toSet()}
        val chosenSet=selectedIds.filter {it !in unavailable}.toSet()
        val oldMembers=value.drawer.folders.firstOrNull {it.id==id}?.members.orEmpty()
        val chosen=oldMembers.filter {it in chosenSet}+chosenSet.filter {it !in oldMembers}
        if(chosen.size+unavailable.size>64)error="پوشه پر است (۶۴ برنامه)"
        else currentChange(value.copy(drawer=value.drawer.withFolderMembers(id,chosen+unavailable)))
        picker=false
    }
    selected?.let {DrawerAppOrganizer(it,s,::commit,{selected=null},id,{onClose();onMenu(it)})}
    error?.let {message -> AlertDialog(onDismissRequest={error=null},title={Text(drawerText("تغییر انجام نشد"))},text={Text(drawerText(message))},confirmButton={TextButton(onClick={error=null}){Text(drawerText("بستن"))}})}
    if(deleting)AlertDialog(onDismissRequest={deleting=false},title={Text(drawerText("حذف پوشه؟"))},text={Text(drawerText("فقط گروه‌بندی برداشته می‌شود؛ برنامه‌ها به فهرست اصلی برمی‌گردند و حذف نمی‌شوند."))},
        confirmButton={TextButton(onClick={val value=latest;currentChange(value.copy(drawer=value.drawer.copy(folders=value.drawer.folders.filterNot {it.id==id})));onClose()}){Text(drawerText("حذف پوشه"))}},
        dismissButton={TextButton(onClick={deleting=false}){Text(drawerText("انصراف"))}})
}

/** The same validated commands are reachable without any drag gesture. */
@Composable
internal fun DrawerAppOrganizer(app:AppEntry,s:LauncherSettings,onEdit:(DrawerEdit)->Unit,onClose:()->Unit,
    sourceFolder:String?=null,onAppMenu:(()->Unit)?=null) {
    val member=app.component.flattenToString()
    val source=s.drawer.folders.firstOrNull {if(sourceFolder!=null)it.id==sourceFolder else member in it.members}
    AlertDialog(onDismissRequest=onClose,title={Text(app.label)},text={
        Column(Modifier.heightIn(max=380.dp).verticalScroll(rememberScrollState())) {
            if(source!=null) {
                val index=source.members.indexOf(member)
                Row {
                    TextButton(enabled=index>0,onClick={onEdit(DrawerEdit.ReorderMember(source.id,member,source.members[index-1]));onClose()},modifier=Modifier.testTag("drawer-member-previous")){Text(drawerText("قبلی"))}
                    TextButton(enabled=index>=0 && index<source.members.lastIndex,onClick={onEdit(DrawerEdit.ReorderMember(source.id,member,source.members[index+1]));onClose()},modifier=Modifier.testTag("drawer-member-next")){Text(drawerText("بعدی"))}
                }
                TextButton(onClick={onEdit(DrawerEdit.Extract(member,source.id));onClose()},modifier=Modifier.testTag("drawer-member-extract")){Text(drawerText("بازگرداندن به فهرست برنامه‌ها"))}
            }
            Text(drawerText("انتقال به پوشه"))
            s.drawer.folders.filterNot {it.id==source?.id}.forEach {folder ->
                TextButton(enabled=folder.members.size<64,onClick={onEdit(DrawerEdit.Assign(member,folder.id));onClose()},modifier=Modifier.testTag("drawer-assign:"+folder.id)){Text(folder.name)}
            }
            if(s.drawer.folders.isEmpty())Text(drawerText("ابتدا یک پوشه بسازید"))
            if(onAppMenu!=null)TextButton(onClick={onClose();onAppMenu()}){Text(drawerText("گزینه‌های برنامه"))}
        }
    },confirmButton={TextButton(onClick=onClose){Text(drawerText("بستن"))}})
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
