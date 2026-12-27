package com.rahim.paperlauncher

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun cardColors(palette:String):List<Color> = when(palette) {
    "ocean"->listOf(Color(0xFF568EAB),Color(0xFF8D9DB8),Color(0xFF456A9C))
    "forest"->listOf(Color(0xFF6B9E8D),Color(0xFF98AAA0),Color(0xFF558C7F))
    else->listOf(Color(0xFFB85068),Color(0xFFAC7C92),Color(0xFFD75B76))
}
internal fun accentColor(palette:String):Color = when(palette) {"ocean"->Color(0xFFB2DDF1);"forest"->Color(0xFFB5E6CC);else->Color(0xFFF1ACBE)}

@Composable
internal fun AppsScreen(apps:List<AppEntry>,s:LauncherSettings,surfaces:MutableMap<String,RainSurface>,
    query:String,onQuery:(String)->Unit,searchRequest:Int,onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit) {
    val focus=remember { FocusRequester() }
    val showSearch=s.searchBar || searchRequest>0 || query.isNotEmpty()
    val state=rememberLazyListState()
    LaunchedEffect(searchRequest) { if(searchRequest>0) focus.requestFocus() }
    val groups=remember(apps,s.alphabet,s.sort) {
        if(s.alphabet && s.sort=="name") apps.groupBy { it.label.firstOrNull()?.uppercaseChar()?.toString() ?: "#" }
        else mapOf("" to apps)
    }
    Column(Modifier.fillMaxSize()) {
        LazyColumn(state=state,modifier=Modifier.weight(1f),contentPadding=PaddingValues(14.dp),verticalArrangement=Arrangement.spacedBy(s.gap.dp)) {
            groups.forEach { (letter,entries)->
                if(letter.isNotEmpty()) item("letter:$letter") {
                    Text(letter,color=accentColor(s.palette),modifier=Modifier.fillMaxWidth().padding(top=8.dp),textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                }
                entries.chunked(s.columns).forEach { row->
                    item("row:"+row.first().component.flattenToString()) {
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(s.gap.dp)) {
                            row.forEach { app-> Box(Modifier.weight(1f)) { AppCard(app,s,surfaces,onOpen,onMenu) } }
                            repeat(s.columns-row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            if(apps.isEmpty()) item("empty") { Text("برنامه‌ای پیدا نشد",modifier=Modifier.padding(20.dp)) }
        }
        if(showSearch) OutlinedTextField(value=query,onValueChange=onQuery,singleLine=true,
            placeholder={Text("جستجوی برنامه‌ها")},modifier=Modifier.fillMaxWidth().padding(12.dp).focusRequester(focus),shape=RoundedCornerShape(24.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppCard(app:AppEntry,s:LauncherSettings,surfaces:MutableMap<String,RainSurface>,
    onOpen:(AppEntry)->Unit,onMenu:(AppEntry)->Unit,home:Boolean=false) {
    val id=(if(home)"home:" else "")+app.component.flattenToString()
    val density=LocalDensity.current.density
    DisposableEffect(id) { onDispose { surfaces.remove(id) } }
    val colors=cardColors(s.palette)
    val tint=colors[(id.hashCode() and Int.MAX_VALUE)%colors.size]
    BoxWithConstraints(Modifier.fillMaxWidth().height(s.cardHeight.dp)
        .onGloballyPositioned { c-> val p=c.positionInRoot(); surfaces[id]=RainSurface(id,p.x/density,p.y/density,
            (p.x+c.size.width)/density,(p.y+c.size.height)/density,s.corner.toFloat()) }
        .background(Brush.linearGradient(listOf(tint.copy(alpha=s.cardOpacity*.7f),tint.copy(alpha=s.cardOpacity))),RoundedCornerShape(s.corner.dp))
        .combinedClickable(onClick={onOpen(app)},onLongClick={onMenu(app)}).padding(6.dp)) {
        val icon=minOf(s.iconSize.dp,maxHeight,if(s.showLabels) maxWidth*.46f else maxWidth)
        Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=if(s.showLabels) Arrangement.Start else Arrangement.Center) {
            Image(app.icon.asImageBitmap(),contentDescription=if(s.showLabels)null else app.label,modifier=Modifier.size(icon))
            if(s.showLabels) {
                Spacer(Modifier.width(4.dp))
                Text(app.label,color=Color(0xFF20151E),fontSize=s.labelSize.sp,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun AppActions(app:AppEntry,s:LauncherSettings,onChange:(LauncherSettings)->Unit,onClose:()->Unit,onInfo:()->Unit) {
    val id=app.component.flattenToString()
    AlertDialog(onDismissRequest=onClose,title={Text(app.label)},text={Column {
        val pinned=id in s.pinned
        TextButton(enabled=pinned || s.pinned.size<8,onClick={onChange(s.copy(pinned=if(pinned)s.pinned-id else s.pinned+id));onClose()}) {
            Text(if(pinned)"حذف میان‌بر خانه" else if(s.pinned.size>=8)"خانه ۸ میان‌بر دارد" else "افزودن به خانه")
        }
        TextButton(onClick={onChange(s.copy(hidden=s.hidden+id,pinned=s.pinned-id));onClose()}){Text("مخفی‌کردن از این لانچر")}
        TextButton(onClick={onClose();onInfo()}){Text("اطلاعات و مدیریت برنامه در سیستم")}
    }},confirmButton={TextButton(onClick=onClose){Text("بستن")}})
}
