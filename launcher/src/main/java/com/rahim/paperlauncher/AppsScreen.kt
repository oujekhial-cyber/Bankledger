package com.rahim.paperlauncher

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

internal fun appSection(label:String):String {
    val first=label.trimStart().firstOrNull() ?: return "#"
    if(!first.isLetter())return "#"
    return when(first) {'ي','ى'->"ی";'ك'->"ک";else->first.uppercaseChar().toString()}
}

internal fun cardColors(palette:String):List<Color> = when(palette) {
    "ocean"->listOf(Color(0xFF568EAB),Color(0xFF8D9DB8),Color(0xFF456A9C))
    "forest"->listOf(Color(0xFF6B9E8D),Color(0xFF98AAA0),Color(0xFF558C7F))
    else->listOf(Color(0xFFB85068),Color(0xFFAC7C92),Color(0xFFD75B76))
}
internal fun accentColor(palette:String):Color = when(palette) {"ocean"->Color(0xFFB2DDF1);"forest"->Color(0xFFB5E6CC);else->Color(0xFFF1ACBE)}

internal fun referenceCardColors(id:String):List<Color> = when((id.hashCode() and Int.MAX_VALUE)%3) {
    0 -> listOf(Color(0xFFBF8996),Color(0xFFEF8770),Color(0xFFECA574))
    1 -> listOf(Color(0xFFE9907F),Color(0xFFC28E9F),Color(0xFFB5ABC5))
    else -> listOf(Color(0xFFC3B0CA),Color(0xFFB994AC),Color(0xFFE48680))
}

@Composable
internal fun AppsScreen(apps:List<AppEntry>,settings:LauncherSettings,surfaces:MutableMap<String,RainSurface>,
    query:String,onQuery:(String)->Unit,searchRequest:Int,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit) {
    val s=settings.cardPresentation()
    val focus=remember { FocusRequester() }
    val showSearch=s.searchBar || searchRequest>0 || query.isNotEmpty()
    val state=rememberLazyListState()
    LaunchedEffect(searchRequest) { if(searchRequest>0) focus.requestFocus() }
    val groups=remember(apps,s.alphabet,s.sort,s.visualStyle) {
        if(s.alphabet && s.sort=="name") apps.groupBy { appSection(it.label) }
        else mapOf("" to apps)
    }
    val scope=rememberCoroutineScope()
    val rail=s.alphabetRail && s.alphabet && s.sort=="name" && groups.size>1
    val letters=groups.keys.toList()
    val offsets=sectionOffsets(groups.values.map {it.size},s.columns)
    Column(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalLayoutDirection provides if(s.reference) LayoutDirection.Ltr else LocalLayoutDirection.current) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(state=state,modifier=Modifier.fillMaxSize().testTag("apps-list").absolutePadding(right=if(rail)40.dp else 0.dp),contentPadding=PaddingValues(14.dp),verticalArrangement=Arrangement.spacedBy(s.gap.dp)) {
            groups.forEach { (letter,entries)->
                if(letter.isNotEmpty()) item("letter:$letter") {
                    Text(letter,color=accentColor(s.palette),modifier=Modifier.fillMaxWidth().padding(top=8.dp),textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                }
                entries.chunked(s.columns).forEach { row->
                    item("row:"+row.first().component.flattenToString()) {
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(s.gap.dp)) {
                            val empty=s.columns-row.size
                            if(s.reference && empty>0) Spacer(Modifier.weight(empty/2f))
                            row.forEach { app-> Box(Modifier.weight(1f)) { AppCard(app,s,surfaces,onOpen,onMenu) } }
                            if(s.reference && empty>0) Spacer(Modifier.weight(empty/2f))
                            if(!s.reference) repeat(empty) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            if(apps.isEmpty()) item("empty") { Text("برنامه‌ای پیدا نشد",modifier=Modifier.padding(20.dp)) }
        }
        if(rail) Box(Modifier.align(androidx.compose.ui.AbsoluteAlignment.CenterRight)) {
            AlphabetRail(letters) {index->scope.launch {state.scrollToItem(offsets[index])}}
        }
        }
        }
        if(showSearch) OutlinedTextField(value=query,onValueChange=onQuery,singleLine=true,
            placeholder={Text("جستجوی برنامه‌ها")},modifier=Modifier.fillMaxWidth().padding(12.dp).focusRequester(focus),shape=RoundedCornerShape(24.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppCard(app:AppEntry,settings:LauncherSettings,surfaces:MutableMap<String,RainSurface>,
    onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,home:Boolean=false,allowMenu:Boolean=true,surfacePrefix:String?=null) {
    val s=settings.cardPresentation()
    val id=(surfacePrefix ?: if(home)"home:" else "")+app.component.flattenToString()
    val density=LocalDensity.current.density
    DisposableEffect(id) { onDispose { surfaces.remove(id) } }
    val colors=cardColors(s.palette)
    val tint=colors[(id.hashCode() and Int.MAX_VALUE)%colors.size]
    BoxWithConstraints(Modifier.testTag("shortcut:"+id).fillMaxWidth().height(s.cardHeight.dp)
        .onGloballyPositioned { c->
            val b=c.boundsInRoot()
            if(b.width>0f && b.height>0f)surfaces[id]=RainSurface(id,b.left/density,b.top/density,b.right/density,b.bottom/density,
                minOf(s.corner.toFloat(),b.width/density/2,b.height/density/2))
            else surfaces.remove(id)
        }
        .background(Brush.linearGradient(if(s.reference) referenceCardColors(id).map {it.copy(alpha=s.cardOpacity*.94f*(1f-s.iconGlass*.65f))} else listOf(tint.copy(alpha=s.cardOpacity*.7f*(1f-s.iconGlass*.65f)),tint.copy(alpha=s.cardOpacity*(1f-s.iconGlass*.65f)))),RoundedCornerShape(s.corner.dp))
        .border(.5.dp,Color.White.copy(alpha=.08f+s.iconGlass*.45f),RoundedCornerShape(s.corner.dp))
        .drawWithContent {
            drawContent()
            if(s.iconGlass>0f) drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha=.18f*s.iconGlass),Color.Transparent,Color.White.copy(alpha=.025f*s.iconGlass))),cornerRadius=CornerRadius(s.corner.toFloat()))
        }
        .combinedClickable(onClick={onOpen(app)},onLongClick=if(allowMenu) ({onMenu(app)}) else null).padding(6.dp)) {
        val icon=minOf(s.iconSize.dp,maxHeight,if(s.showLabels) maxWidth*.46f else maxWidth)
        Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=if(s.showLabels) Arrangement.Start else Arrangement.Center) {
            Image(app.icon.asImageBitmap(),contentDescription=if(s.showLabels)null else app.label,modifier=Modifier.size(icon).graphicsLayer {alpha=1f-s.iconGlass*.25f})
            if(s.showLabels) {
                Spacer(Modifier.width(4.dp))
                Text(app.label,color=if(s.iconGlass>.6f)Color(0xFFF2EAF2) else Color(0xFF261B23),fontSize=s.labelSize.sp,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun AppActions(app:AppEntry,s:LauncherSettings,workspace:WorkspaceStore,onChange:(LauncherSettings)->Unit,onClose:()->Unit,onInfo:()->Unit) {
    val id=app.component.flattenToString()
    var folderMode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    val pinned=id in s.pinned
    val canPin=pinned || s.pinned.size<64
    fun pin() { if(!pinned) onChange(s.copy(pinned=s.pinned+id)) }
    AlertDialog(onDismissRequest=onClose,title={Text(app.label)},text={Column(Modifier.heightIn(max=460.dp).verticalScroll(rememberScrollState())) {
        if(folderMode) {
            OutlinedTextField(value=name,onValueChange={name=it.take(30)},label={Text("نام پوشهٔ جدید")},singleLine=true)
            TextButton(enabled=canPin && workspace.folders.size<30,onClick={
                pin();val folder=workspace.createFolder(name);workspace.addToFolder(id,folder.id);onClose()
            }) {Text("ساخت پوشه و افزودن برنامه")}
            workspace.folders.forEach { f->TextButton(enabled=canPin,onClick={pin();workspace.addToFolder(id,f.id);onClose()}) {Text("${f.name} — صفحهٔ ${f.page+1}")} }
            TextButton(onClick={folderMode=false}){Text("بازگشت")}
        } else {
            TextButton(enabled=canPin,onClick={
                if(pinned) {onChange(s.copy(pinned=s.pinned-id));workspace.removeFromFolder(id)}
                else {pin();workspace.moveApp(id,workspace.page)}
                onClose()
            }) {Text(if(pinned)"حذف میان‌بر خانه" else if(!canPin)"حداکثر ۶۴ میان‌بر" else "افزودن به صفحهٔ فعلی خانه")}
            val inDock=id in workspace.dock
            TextButton(enabled=!s.dock.locked && (inDock || workspace.dock.size<DockLayout.CAPACITY),onClick={
                if(inDock) workspace.removeFromDock(id) else workspace.addToDock(id)
                onClose()
            }) {Text(if(inDock)"برداشتن از داک" else if(workspace.dock.size>=DockLayout.CAPACITY)"داک پر است (۱۲ میان‌بر)" else "افزودن میان‌بر به داک")}
            if(inDock) {
                Row {
                    TextButton(enabled=!s.dock.locked && workspace.dock.indexOf(id)>0,onClick={workspace.moveInDock(id,-1)}){Text("قبلی در داک")}
                    TextButton(enabled=!s.dock.locked && workspace.dock.indexOf(id)<workspace.dock.lastIndex,onClick={workspace.moveInDock(id,1)}){Text("بعدی در داک")}
                }
            }
            if(inDock)TextButton(enabled=!s.dock.locked && canPin,onClick={
                pin();workspace.moveApp(id,workspace.page);workspace.removeFromDock(id);workspace.clearDockHistory();onClose()
            }) {Text("انتقال میان‌بر داک به خانه")}
            if(s.dock.locked)Text("چیدمان داک قفل است")
            workspace.dockFolders.forEach {folder ->
                TextButton(enabled=!s.dock.locked && (folder.members.size<64 || id in folder.members),
                    onClick={workspace.addToDockFolder(folder.key,id);onClose()}){Text("افزودن به پوشهٔ داک: ${folder.name}")}
            }
            TextButton(enabled=canPin,onClick={folderMode=true}){Text("افزودن به پوشه / ساخت پوشه")}
            if(pinned) {
                Text("انتقال به صفحه")
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    repeat(workspace.pages) { page->TextButton(onClick={workspace.moveApp(id,page);onClose()}){Text("${page+1}")} }
                }
                TextButton(onClick={workspace.removeFromFolder(id);onClose()}) {Text("بیرون آوردن از پوشه")}
            }
            TextButton(onClick={onChange(s.copy(hidden=s.hidden+id,pinned=s.pinned-id));workspace.removeFromFolder(id);workspace.hideFromDock(id);workspace.clearDockHistory();onClose()}){Text("مخفی‌کردن از این لانچر")}
            TextButton(onClick={onClose();onInfo()}){Text("اطلاعات و مدیریت برنامه در سیستم")}
        }
    }},confirmButton={TextButton(onClick=onClose){Text("بستن")}})
}
