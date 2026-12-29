package com.rahim.paperlauncher

import androidx.activity.compose.BackHandler
import androidx.compose.ui.geometry.Offset
import java.util.UUID
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onLongClick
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppsScreen(apps:List<AppEntry>,settings:LauncherSettings,surfaces:MutableMap<String,RainSurface>,
    query:String,onQuery:(String)->Unit,searchRequest:Int,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,
    usage:Map<String,DrawerUsage> = emptyMap(),onChange:(LauncherSettings)->Unit={},onSettings:()->Unit={},onExternalDrop:((String,DrawerDestination)->Boolean)?=null,dockCount:Int=0,externalController:DrawerDragController?=null) {
    val d=settings.drawer
    CompositionLocalProvider(LocalDockLanguage provides d.language,
        LocalLayoutDirection provides if(d.language=="en")LayoutDirection.Ltr else LayoutDirection.Rtl) {
    var rootOrigin by remember {mutableStateOf(Offset.Zero)}
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned {rootOrigin=it.positionInRoot()}) {
    val availableWidth=maxWidth.value
    val focus=remember {FocusRequester()}
    var expanded by androidx.compose.runtime.saveable.rememberSaveable {mutableStateOf(false)}
    var category by androidx.compose.runtime.saveable.rememberSaveable {mutableStateOf("all")}
    var quick by androidx.compose.runtime.saveable.rememberSaveable {mutableStateOf("all")}
    var newFolder by remember {mutableStateOf(false)}
    var openFolder by androidx.compose.runtime.saveable.rememberSaveable {mutableStateOf<String?>(null)}
    var organizing by androidx.compose.runtime.saveable.rememberSaveable {mutableStateOf(false)}
    var organizeApp by remember {mutableStateOf<AppEntry?>(null)}
    var editError by remember {mutableStateOf<String?>(null)}
    val localDrag=remember {DrawerDragController()}
    val drag=if(organizing)localDrag else externalController ?: localDrag
    val latestSettings by rememberUpdatedState(settings)
    val latestApps by rememberUpdatedState(apps)
    val latestChange by rememberUpdatedState(onChange)
    val groupName=drawerText("پوشه")
    fun commit(edit:DrawerEdit) {
        val current=latestSettings
        val result=DrawerEdits.apply(current.drawer,edit,latestApps.map {it.component.flattenToString()}.toSet(),current.hidden)
        if(result.error!=null)editError=result.error
        else if(result.settings!=current.drawer)latestChange(current.copy(drawer=result.settings))
    }
    SideEffect {
        drag.onHold={item ->if(!organizing)apps.firstOrNull {it.component.flattenToString()==item.target.id}?.let(onMenu)}
        drag.onDrop={item,target ->
        when {
            target.kind in listOf(DrawerTargetKind.HOME,DrawerTargetKind.DOCK) && item.target.kind==DrawerTargetKind.APP -> {
                val destination=if(target.kind==DrawerTargetKind.HOME)DrawerDestination.HOME else DrawerDestination.DOCK
                if(onExternalDrop?.invoke(item.target.id,destination)==false)editError="خانه/داک قفل یا پر است؛ میان‌بر اضافه نشد."
            }
            organizing && item.target.kind==DrawerTargetKind.APP && target.kind==DrawerTargetKind.FOLDER -> commit(DrawerEdit.Assign(item.target.id,target.id))
            organizing && item.target.kind==DrawerTargetKind.APP && target.kind==DrawerTargetKind.APP -> commit(DrawerEdit.Group(item.target.id,target.id,UUID.randomUUID().toString(),groupName))
            organizing && item.target.kind==DrawerTargetKind.FOLDER && target.kind==DrawerTargetKind.FOLDER -> commit(DrawerEdit.ReorderFolder(item.target.id,target.id))
        }
    }}
    BackHandler(enabled=organizing && openFolder==null && organizeApp==null) {organizing=false;drag.cancel()}
    val showSearch=!organizing && (d.searchBar || searchRequest>0 || query.isNotEmpty() || expanded)
    val state=rememberLazyListState()
    val scope=rememberCoroutineScope()
    val externalDrag=!organizing && onExternalDrop!=null && openFolder==null && organizeApp==null
    val active=LocalLauncherMotion.current.active
    DrawerDragLifecycle(drag,(organizing || externalDrag) && openFolder==null && organizeApp==null && active,state,retainHandoff=externalController===drag)
    val byId=remember(apps) {apps.associateBy {it.component.flattenToString()}}
    val catalog=remember(apps) {apps.map {DrawerItem(it.component.flattenToString(),it.label,it.installedAt,it.category,it.originalLabel)}}
    val activeCategory=if(d.categories && !organizing)category else "all"
    val selected=remember(catalog,settings.hidden,query,d,usage,activeCategory,quick) {
        DrawerCatalog.select(catalog,settings.hidden,query,d,usage,activeCategory,quick)
    }
    val folders=remember(selected,d.folders,query,quick,activeCategory) {
        val matchingIds=selected.map {it.id}.toSet()
        if(query.isBlank() && quick=="all")d.folders.filter {activeCategory=="all" || it.members.any {id->id in matchingIds}} else emptyList()
    }
    val entries=remember(selected,folders,byId) {
        val groupedIds=folders.flatMap {it.members}.toSet()
        selected.filterNot {it.id in groupedIds}.mapNotNull {byId[it.id]}
    }
    val alphabet=d.alphabet && d.sort=="name" && (quick=="all" || query.isNotBlank())
    val groups=remember(entries,alphabet) {if(alphabet)entries.groupBy {appSection(it.label)} else mapOf("" to entries)}
    val rail=d.rail && alphabet && groups.size>1
    val columns=DrawerGeometry.columns(d.columns,availableWidth,d.gap,rail,d.layout=="list")
    val fontScale=LocalDensity.current.fontScale
    val s=remember(settings,columns,fontScale) {settings.copy(columns=columns,iconSize=d.iconSize,cardHeight=maxOf(d.cardHeight,d.iconSize+12,(d.labelSize*fontScale+12).toInt()),
        labelSize=d.labelSize,gap=d.gap,showLabels=d.showLabels || d.layout=="list")}
    val folderChunks=remember(folders,columns) {folders.chunked(columns)}
    val appRows=remember(groups,columns) {groups.mapValues {it.value.chunked(columns)}}
    val letters=groups.keys.toList()
    val folderRows=(folders.size+columns-1)/columns
    val offsets=sectionOffsets(groups.values.map {it.size},columns).map {it+folderRows}
    LaunchedEffect(showSearch,searchRequest) {if(showSearch && (searchRequest>0 || expanded))focus.requestFocus()}
    LaunchedEffect(query,d.sort,d.layout,activeCategory,quick) {drag.cancel();state.scrollToItem(0)}
    LaunchedEffect(settings.hidden,openFolder,organizeApp) {drag.cancel()}
    Box(Modifier.fillMaxSize().drawerDragArea(drag,(organizing || externalController==null && externalDrag) && active && openFolder==null && organizeApp==null) {target ->
        val label=if(organizing && target.kind==DrawerTargetKind.FOLDER)d.folders.firstOrNull {it.id==target.id}?.name
            else if(target.kind==DrawerTargetKind.APP)byId[target.id]?.label else null
        label?.let {DrawerDragItem(target,it)}
    }) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick={organizing=!organizing;drag.cancel();onQuery("");quick="all";category="all"},modifier=Modifier.testTag("drawer-organize")) {
                Text(drawerText(if(organizing)"پایان چیدمان" else "چیدمان پوشه‌ها"))
            }
            if(!organizing)listOf("all" to "همه","recent" to "اخیر","frequent" to "پرتکرار").forEach {(id,title)->
                FilterChip(selected=quick==id,onClick={quick=id},label={Text(drawerText(title))},modifier=Modifier.testTag("drawer-quick:$id").padding(horizontal=3.dp))
            }
            TextButton(enabled=!organizing,onClick={onChange(settings.copy(drawer=d.copy(layout=if(d.layout=="grid")"list" else "grid")))},modifier=Modifier.testTag("drawer-layout")) {
                Text(drawerText(if(d.layout=="grid")"نمای فهرستی" else "نمای شبکه‌ای"))
            }
            TextButton(enabled=d.folders.size<20,onClick={newFolder=true},modifier=Modifier.testTag("drawer-new-folder")){Text(drawerText("پوشهٔ جدید"))}
            TextButton(enabled=!organizing,onClick=onSettings,modifier=Modifier.testTag("drawer-settings")){Text(drawerText("تنظیمات فهرست"))}
            if(!showSearch && !organizing)TextButton(onClick={expanded=true}){Text(drawerText("جستجو"))}
        }
        if(organizing)Text(drawerText("نگه دارید و بکشید: برنامه روی پوشه برای افزودن، برنامه روی برنامه برای پوشهٔ تازه؛ برای گزینه‌های بدون کشیدن ضربه بزنید."),style=MaterialTheme.typography.bodySmall,modifier=Modifier.padding(horizontal=14.dp))
        if(d.categories && !organizing)Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            DrawerCatalog.categories.forEach {id ->
                FilterChip(selected=activeCategory==id,onClick={category=id},label={Text(drawerText(drawerCategoryTitle(id)))},modifier=Modifier.testTag("drawer-category:$id").padding(horizontal=3.dp))
            }
        }
        if(quick!="all" || d.sort in listOf("recent","frequent"))Text(drawerText("اخیر و پرتکرار فقط بر اساس اجرا از همین لانچر است؛ دسترسی مصرف سیستم درخواست نمی‌شود."),style=MaterialTheme.typography.bodySmall,modifier=Modifier.padding(horizontal=14.dp))
        Box(Modifier.weight(1f).fillMaxWidth().onGloballyPositioned {drag.viewport=it.boundsInRoot()}) {
            LazyColumn(state=state,modifier=Modifier.fillMaxSize().testTag("apps-list").absolutePadding(right=if(rail)40.dp else 0.dp),
                contentPadding=PaddingValues(14.dp),verticalArrangement=Arrangement.spacedBy(d.gap.dp)) {
                folderChunks.forEach {row -> item("drawer-folder-row:"+row.first().id,contentType="folder-row") {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(d.gap.dp)) {
                        row.forEach {folder ->
                            val key="drawer:folder:"+folder.id
                            val density=LocalDensity.current.density
                            DisposableEffect(key) {onDispose {surfaces.remove(key)}}
                            val target=DrawerTarget(DrawerTargetKind.FOLDER,folder.id)
                            Column(Modifier.weight(1f).height(s.cardHeight.dp).testTag("drawer-folder:"+folder.id)
                                .drawerTarget(drag,target).drawerDragFeedback(drag,target,organizing)

                                .onGloballyPositioned {coordinates ->
                                    val b=coordinates.boundsInRoot()
                                    if(b.width>0f && b.height>0f)surfaces[key]=RainSurface(key,b.left/density,b.top/density,b.right/density,b.bottom/density,s.corner.toFloat())
                                    else surfaces.remove(key)
                                }.background(accentColor(s.palette).copy(alpha=.22f),RoundedCornerShape(s.corner.dp))
                                .combinedClickable(onClick={openFolder=folder.id},onLongClick=if(organizing)null else ({openFolder=folder.id})).padding(6.dp),
                                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                                Row(horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                                    folder.members.filterNot {it in settings.hidden}.mapNotNull {byId[it]}.take(3).forEach {Image(it.icon.asImageBitmap(),null,Modifier.size(20.dp))}
                                }
                                Text(folder.name,maxLines=1,style=MaterialTheme.typography.labelSmall)
                            }
                        }
                        repeat(columns-row.size) {Spacer(Modifier.weight(1f))}
                    }
                }}
                groups.forEach {(letter,group) ->
                    if(letter.isNotEmpty())item("letter:$letter",contentType="section-heading") {Text(letter,color=accentColor(s.palette),modifier=Modifier.fillMaxWidth().padding(top=8.dp),textAlign=androidx.compose.ui.text.style.TextAlign.Center)}
                    appRows.getValue(letter).forEach {row -> item("row:"+row.first().component.flattenToString(),contentType="app-row") {
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(d.gap.dp)) {
                            val empty=columns-row.size
                            if(s.reference && empty>0)Spacer(Modifier.weight(empty/2f))
                            row.forEach {app ->
                                val target=DrawerTarget(DrawerTargetKind.APP,app.component.flattenToString())
                                Box(Modifier.weight(1f).drawerTarget(drag,target).drawerDragFeedback(drag,target,organizing)
                                    ) {
                                    AppCard(app,s,surfaces,{if(organizing)organizeApp=it else onOpen(it)},onMenu,allowMenu=!organizing && !externalDrag,accessibleMenu=externalDrag)
                                }
                            }
                            if(s.reference && empty>0)Spacer(Modifier.weight(empty/2f))
                            if(!s.reference)repeat(empty) {Spacer(Modifier.weight(1f))}
                        }
                    }}
                }
                if(entries.isEmpty() && folders.isEmpty())item("empty") {Text(drawerText("برنامه‌ای پیدا نشد"),modifier=Modifier.padding(20.dp))}
            }
            if(rail)Box(Modifier.align(androidx.compose.ui.AbsoluteAlignment.CenterRight)) {AlphabetRail(letters) {index->scope.launch {state.scrollToItem(offsets[index])}}}
        }
        if(showSearch)OutlinedTextField(query,onQuery,singleLine=true,placeholder={Text(drawerText("جستجوی برنامه‌ها"))},
            modifier=Modifier.fillMaxWidth().padding(12.dp).focusRequester(focus).testTag("drawer-search"),shape=RoundedCornerShape(24.dp),
            trailingIcon={if(query.isNotEmpty())TextButton(onClick={onQuery("")}){Text(drawerText("پاک‌کردن"))}})
    }
    if(externalController!==drag)DrawerDragGhost(drag,rootOrigin,byId)
    }
    organizeApp?.let {app -> DrawerAppOrganizer(app,settings,::commit,{organizeApp=null})}
    editError?.let {message -> AlertDialog(onDismissRequest={editError=null},title={Text(drawerText("تغییر انجام نشد"))},text={Text(drawerText(message))},confirmButton={TextButton(onClick={editError=null}){Text(drawerText("بستن"))}})}
    if(newFolder)NewDrawerFolder(settings,onChange,{openFolder=it},{newFolder=false})
    openFolder?.let {DrawerFolderDialog(it,apps,settings,onChange,onOpen,onMenu,{openFolder=null})}
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppCard(app:AppEntry,settings:LauncherSettings,surfaces:MutableMap<String,RainSurface>,
    onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,home:Boolean=false,allowMenu:Boolean=true,surfacePrefix:String?=null,accessibleMenu:Boolean=false) {
    val s=settings.cardPresentation()
    val id=(surfacePrefix ?: if(home)"home:" else "")+app.component.flattenToString()
    val density=LocalDensity.current.density
    DisposableEffect(id) { onDispose { surfaces.remove(id) } }
    val interaction=remember {MutableInteractionSource()}
    val pressScale=launcherPressScale(interaction)
    val background=remember(id,s.palette,s.reference,s.cardOpacity,s.iconGlass) {
        val colors=cardColors(s.palette)
        val tint=colors[(id.hashCode() and Int.MAX_VALUE)%colors.size]
        Brush.linearGradient(if(s.reference)referenceCardColors(id).map {it.copy(alpha=s.cardOpacity*.94f*(1f-s.iconGlass*.65f))}
            else listOf(tint.copy(alpha=s.cardOpacity*.7f*(1f-s.iconGlass*.65f)),tint.copy(alpha=s.cardOpacity*(1f-s.iconGlass*.65f))))
    }
    val iconBitmap=remember(app.icon) {app.icon.asImageBitmap()}
    BoxWithConstraints(Modifier.graphicsLayer {scaleX=pressScale;scaleY=pressScale}.testTag("shortcut:"+id).fillMaxWidth().height(s.cardHeight.dp)
        .onGloballyPositioned { c->
            val b=c.boundsInRoot()
            if(b.width>0f && b.height>0f)surfaces[id]=RainSurface(id,b.left/density,b.top/density,b.right/density,b.bottom/density,
                minOf(s.corner.toFloat(),b.width/density/2,b.height/density/2))
            else surfaces.remove(id)
        }
        .background(background,RoundedCornerShape(s.corner.dp))
        .border(.5.dp,Color.White.copy(alpha=.08f+s.iconGlass*.45f),RoundedCornerShape(s.corner.dp))
        .drawWithCache {
            val glass=Brush.verticalGradient(listOf(Color.White.copy(alpha=.18f*s.iconGlass),Color.Transparent,Color.White.copy(alpha=.025f*s.iconGlass)))
            onDrawWithContent {
                drawContent()
                if(s.iconGlass>0f)drawRoundRect(glass,cornerRadius=CornerRadius(s.corner.toFloat()))
            }
        }
        .semantics {if(accessibleMenu)onLongClick(label="گزینه‌های برنامه") {onMenu(app);true}}
        .combinedClickable(interactionSource=interaction,indication=LocalIndication.current,onClick={onOpen(app)},onLongClick=if(allowMenu) ({onMenu(app)}) else null).padding(6.dp)) {
        val icon=minOf(s.iconSize.dp,maxHeight,if(s.showLabels) maxWidth*.46f else maxWidth)
        Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=if(s.showLabels) Arrangement.Start else Arrangement.Center) {
            Image(iconBitmap,contentDescription=if(s.showLabels)null else app.label,modifier=Modifier.size(icon).graphicsLayer {alpha=1f-s.iconGlass*.25f})
            if(s.showLabels) {
                Spacer(Modifier.width(4.dp))
                Text(app.label,color=if(s.iconGlass>.6f)Color(0xFFF2EAF2) else Color(0xFF261B23),fontSize=s.labelSize.sp,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun AppActions(app:AppEntry,s:LauncherSettings,workspace:WorkspaceStore,onChange:(LauncherSettings)->Unit,onClose:()->Unit,onTransfer:((String)->Unit)?=null,onCustomize:(()->Unit)?=null,onInfo:()->Unit) {
    val id=app.component.flattenToString()
    var folderMode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    val pinned=id in s.pinned
    val canPin=!s.homeLocked && (pinned || s.pinned.size<64)
    fun pin() { if(!s.homeLocked && !pinned) onChange(s.copy(pinned=s.pinned+id)) }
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
            }) {Text(if(pinned)"حذف میان‌بر خانه" else if(s.homeLocked)"چیدمان خانه قفل است" else if(!canPin)"حداکثر ۶۴ میان‌بر" else "افزودن به صفحهٔ فعلی خانه")}
            if(onCustomize!=null)TextButton(onClick={onClose();onCustomize()}){Text("نام و آیکون اختصاصی")}
            val inDock=id in workspace.dock
            TextButton(enabled=!s.dock.locked && (inDock || workspace.dock.size<DockAdmission.limit(s.dock)),onClick={
                if(inDock) workspace.removeFromDock(id) else workspace.addToDock(id,DockAdmission.limit(s.dock))
                onClose()
            }) {Text(if(inDock)"برداشتن از داک" else if(workspace.dock.size>=DockAdmission.limit(s.dock))"داک پر است (${DockAdmission.limit(s.dock)} جایگاه)" else "افزودن میان‌بر به داک")}
            if(inDock) {
                Row {
                    TextButton(enabled=!s.dock.locked && workspace.dock.indexOf(id)>0,onClick={workspace.moveInDock(id,-1)}){Text("قبلی در داک")}
                    TextButton(enabled=!s.dock.locked && workspace.dock.indexOf(id)<workspace.dock.lastIndex,onClick={workspace.moveInDock(id,1)}){Text("بعدی در داک")}
                }
            }
            if(inDock && onTransfer!=null)TextButton(enabled=!s.dock.locked && canPin,onClick={
                onTransfer(id);onClose()
            }) {Text("انتقال میان‌بر داک به خانه")}
            if(s.dock.locked)Text("چیدمان داک قفل است")
            if(s.homeLocked)Text("چیدمان خانه قفل است؛ اجرای برنامه و ویرایش متن یادداشت آزاد است.")
            workspace.dockFolders.forEach {folder ->
                TextButton(enabled=!s.dock.locked && (folder.members.size<64 || id in folder.members),
                    onClick={workspace.addToDockFolder(folder.key,id);onClose()}){Text("افزودن به پوشهٔ داک: ${folder.name}")}
            }
            TextButton(enabled=canPin,onClick={folderMode=true}){Text("افزودن به پوشه / ساخت پوشه")}
            if(pinned) {
                Text("انتقال به صفحه")
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    repeat(workspace.pages) { page->TextButton(enabled=!s.homeLocked,onClick={workspace.moveApp(id,page);onClose()}){Text("${page+1}")} }
                }
                TextButton(enabled=!s.homeLocked,onClick={workspace.removeFromFolder(id);onClose()}) {Text("بیرون آوردن از پوشه")}
            }
            TextButton(enabled=!s.homeLocked || !pinned,onClick={onChange(s.copy(hidden=s.hidden+id,pinned=s.pinned-id));workspace.removeFromFolder(id);workspace.hideFromDock(id);workspace.clearDockHistory();onClose()}){Text("مخفی‌کردن از این لانچر")}
            TextButton(onClick={onClose();onInfo()}){Text("اطلاعات و مدیریت برنامه در سیستم")}
        }
    }},confirmButton={TextButton(onClick=onClose){Text("بستن")}})
}
