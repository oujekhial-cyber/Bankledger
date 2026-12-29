package com.rahim.paperlauncher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import java.util.UUID

/** Real local editable content. This is not an Android AppWidget or an image placeholder. */
@Composable
internal fun NoteWidget(note:HomeNote,s:LauncherSettings,surfaces:MutableMap<String,RainSurface>,onEdit:()->Unit) {
    val key="home:note:"+note.id
    val density=LocalDensity.current.density
    DisposableEffect(key) {onDispose {surfaces.remove(key)}}
    Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
        Surface(onClick=onEdit,modifier=Modifier.fillMaxWidth(note.widthPercent/100f).height(note.height.dp).testTag("home-note:"+note.id)
            .onGloballyPositioned {coordinates ->
                val b=coordinates.boundsInRoot()
                if(b.width>0f && b.height>0f)surfaces[key]=RainSurface(key,b.left/density,b.top/density,b.right/density,b.bottom/density,14f)
                else surfaces.remove(key)
            },shape=RoundedCornerShape(14.dp),color=accentColor(s.palette).copy(alpha=.18f)) {
            Column(Modifier.padding(12.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Text(note.title.ifBlank {"یادداشت"},style=MaterialTheme.typography.titleMedium)
                Text(note.text.ifBlank {"برای نوشتن لمس کنید"},style=MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
internal fun NoteEditor(id:String?,s:LauncherSettings,pages:Int,page:Int,onChange:(LauncherSettings)->Unit,onClose:()->Unit) {
    val original=s.notes.items.firstOrNull {it.id==id}
    // A deleted note must never be recreated by an editor left open across a restore.
    if(id!=null && original==null)return
    val newId=rememberSaveable {UUID.randomUUID().toString()}
    var title by rememberSaveable(id) {mutableStateOf(original?.title.orEmpty())}
    var text by rememberSaveable(id) {mutableStateOf(original?.text.orEmpty())}
    var target by rememberSaveable(id) {mutableIntStateOf((original?.page ?: page).coerceIn(0,pages-1))}
    var width by rememberSaveable(id) {mutableIntStateOf(original?.widthPercent ?: 100)}
    var height by rememberSaveable(id) {mutableIntStateOf(original?.height ?: 160)}
    var deleting by remember {mutableStateOf(false)}
    var failed by remember {mutableStateOf(false)}
    val latest by rememberUpdatedState(s)
    AlertDialog(onDismissRequest=onClose,title={Text(if(original==null)"یادداشت تازه" else "ویرایش یادداشت")},text={
        Column(Modifier.heightIn(max=460.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(title,{title=it.take(60)},singleLine=true,label={Text("عنوان")},modifier=Modifier.testTag("note-title"))
            OutlinedTextField(text,{text=it.take(2000)},label={Text("متن یادداشت")},minLines=3,maxLines=6,modifier=Modifier.testTag("note-text"))
            Text("${text.length}/۲۰۰۰ · ذخیره فقط با دکمهٔ ذخیره انجام می‌شود؛ انصراف نوشتهٔ قبلی را نگه می‌دارد.",style=MaterialTheme.typography.bodySmall)
            if(s.homeLocked)Text("چیدمان قفل است؛ فقط عنوان و متن قابل ویرایش است.")
            else {
                Text("صفحه")
                Row {repeat(pages) {index ->FilterChip(selected=target==index,onClick={target=index},label={Text("${index+1}")},modifier=Modifier.testTag("note-page:$index"))}}
                Text("عرض: $width٪")
                Slider(width.toFloat(),{width=it.toInt()},valueRange=35f..100f,modifier=Modifier.testTag("note-width").semantics {contentDescription="عرض یادداشت"})
                Text("ارتفاع: $height dp")
                Slider(height.toFloat(),{height=it.toInt()},valueRange=96f..360f,modifier=Modifier.testTag("note-height").semantics {contentDescription="ارتفاع یادداشت"})
                if(original!=null) {
                    Row {
                        TextButton(onClick={onChange(s.copy(notes=s.notes.move(original.id,-1,false)));onClose()}){Text("یادداشت قبل‌تر")}
                        TextButton(onClick={onChange(s.copy(notes=s.notes.move(original.id,1,false)));onClose()}){Text("یادداشت بعدتر")}
                    }
                    TextButton(onClick={deleting=true},modifier=Modifier.testTag("note-delete")){Text("حذف یادداشت")}
                }
            }
            Text("یادداشت محلی است و داخل پشتیبان JSON قرار می‌گیرد. برای رمز یا اطلاعات محرمانه مناسب نیست؛ پشتیبان رمزگذاری‌شده نیست.",style=MaterialTheme.typography.bodySmall)
            if(failed)Text("ذخیره انجام نشد؛ چیدمان قفل یا ظرفیت ۲۰ یادداشت پر است.")
        }
    },confirmButton={TextButton(onClick={
        val value=latest
        val candidate=HomeNote(id ?: newId,title,text,target.coerceIn(0,pages-1),width,height)
        val next=value.notes.save(candidate,value.homeLocked)
        if(next==null)failed=true else {onChange(value.copy(notes=next));onClose()}
    },modifier=Modifier.testTag("note-save")){Text("ذخیره")}},dismissButton={TextButton(onClick=onClose,modifier=Modifier.testTag("note-cancel")){Text("انصراف")}})
    if(deleting)AlertDialog(onDismissRequest={deleting=false},title={Text("حذف یادداشت؟")},text={Text("متن از این لانچر حذف می‌شود. پشتیبان قبلی خودبه‌خود پاک نمی‌شود.")},
        confirmButton={TextButton(enabled=!s.homeLocked,onClick={val value=latest;onChange(value.copy(notes=value.notes.remove(id.orEmpty(),value.homeLocked)));onClose()},modifier=Modifier.testTag("note-delete-confirm")){Text("حذف")}},
        dismissButton={TextButton(onClick={deleting=false}){Text("انصراف")}})
}
