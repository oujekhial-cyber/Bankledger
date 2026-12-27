package com.rahim.paperlauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun HomeScreen(widgets: WidgetController, surfaces: MutableMap<String,RainSurface>, onApps: () -> Unit) {
    var picker by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(Date()) }
    val density = LocalDensity.current.density
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000) } }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal=14.dp), verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick={ picker=true }) { Text("افزودن ویجت") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick={ editing=!editing }) { Text(if(editing) "پایان ویرایش" else "ویرایش ویجت‌ها") }
        }
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(14.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            item("clock") {
                Column(Modifier.fillMaxWidth().padding(end=18.dp),horizontalAlignment=Alignment.End) {
                    Text(SimpleDateFormat("HH\nmm",Locale.getDefault()).format(now),fontSize=68.sp,lineHeight=68.sp,
                        fontWeight=FontWeight.ExtraLight,color=Color(0xFFE6BCC8))
                    Text(SimpleDateFormat("EEE, MMM d",Locale.getDefault()).format(now),fontSize=12.sp,color=Color(0xFFE6BCC8))
                }
            }
            if(widgets.ids.isEmpty()) item("empty") {
                Text("برای قرار دادن ویجت واقعی روی صفحهٔ هوم، «افزودن ویجت» را بزنید.",color=Color(0xFFD5BBC7),modifier=Modifier.padding(vertical=20.dp))
            }
            items(widgets.ids,key={ it }) { id ->
                val key="widget:$id"
                var height by remember(id) { mutableIntStateOf(widgets.height(id)) }
                DisposableEffect(key) { onDispose { surfaces.remove(key) } }
                Column {
                    val info=widgets.info(id)
                    if(info!=null) {
                        AndroidView(factory={ widgets.createView(id) },modifier=Modifier.fillMaxWidth().height(height.dp)
                            .onGloballyPositioned { c ->
                                val p=c.positionInRoot()
                                surfaces[key]=RainSurface(key,p.x/density,p.y/density,(p.x+c.size.width)/density,(p.y+c.size.height)/density,12f)
                            },update={ view ->
                                view.post {
                                    val width=(view.width/density).toInt()
                                    if(width>0 && view.tag != Pair(width,height)) {
                                        widgets.setSize(view,width,height); view.tag=Pair(width,height)
                                    }
                                }
                            })
                    } else {
                        Text("این ویجت دیگر در دسترس نیست؛ از حالت ویرایش حذفش کنید.",color=Color.White)
                    }
                    if(editing) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        TextButton(onClick={ widgets.moveUp(id) }) { Text("بالاتر") }
                        TextButton(onClick={ height=(height-40).coerceAtLeast(80); widgets.resize(id,height) }) { Text("−") }
                        TextButton(onClick={ height=(height+40).coerceAtMost(480); widgets.resize(id,height) }) { Text("+") }
                        TextButton(onClick={ widgets.remove(id) }) { Text("حذف") }
                    }
                }
            }
        }
        FilledTonalButton(onClick=onApps,modifier=Modifier.fillMaxWidth().padding(14.dp)) { Text("همهٔ برنامه‌ها") }
    }
    if(picker) {
        val providers=remember { widgets.providers() }
        AlertDialog(onDismissRequest={picker=false},title={Text("انتخاب ویجت اندروید")},text={
            LazyColumn(Modifier.heightIn(max=440.dp)) {
                if(providers.isEmpty()) item { Text("ویجتی روی دستگاه پیدا نشد") }
                items(providers,key={it.provider.flattenToString()}) { provider ->
                    TextButton(onClick={picker=false;widgets.add(provider)},modifier=Modifier.fillMaxWidth()) {
                        Text(provider.loadLabel(androidx.compose.ui.platform.LocalContext.current.packageManager).toString())
                    }
                }
            }
        },confirmButton={TextButton(onClick={picker=false}){Text("بستن")}})
    }
}
