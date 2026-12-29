package com.rahim.paperlauncher

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch

@Composable
internal fun OnlineWeatherPanel(controller:WeatherController) {
    val scope=rememberCoroutineScope()
    var now by remember {mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(controller.reading) {
        if(controller.reading!=null)while(true) {now=System.currentTimeMillis();kotlinx.coroutines.delay(60_000)}
    }
    var query by remember {mutableStateOf("")}
    SettingChoices("منبع آب‌وهوا",if(controller.online)"online" else "manual",listOf("manual" to "دستی (بدون اینترنت)","online" to "Open-Meteo · شهر دستی")) {controller.source(it=="online")}
    if(controller.online) {
        Text("با تأیید زیر، جست‌وجوی شما به geocoding-api.open-meteo.com و مختصات شهر انتخاب‌شده به api.open-meteo.com ارسال می‌شود. این سرویس IP اتصال را نیز می‌بیند. GPS درخواست نمی‌شود. فقط با دکمهٔ جست‌وجو/دریافت ارتباط برقرار می‌شود.",style=MaterialTheme.typography.bodySmall)
        Row {
            Checkbox(controller.consent,{controller.allow(it)},modifier=Modifier.testTag("weather-consent"))
            Text("ارسال اطلاعات بالا را تأیید می‌کنم؛ لغو تأیید، شهر و کش را پاک می‌کند.",modifier=Modifier.weight(1f),style=MaterialTheme.typography.bodySmall)
        }
        if(controller.consent) {
            OutlinedTextField(query,{query=it.take(80)},singleLine=true,label={Text("نام شهر؛ کشور را هم می‌توانید بنویسید")},modifier=Modifier.testTag("weather-city-input"))
            TextButton(enabled=!controller.busy,onClick={scope.launch {controller.search(query)}},modifier=Modifier.testTag("weather-city-search")){Text("جست‌وجوی شهر")}
            controller.results.forEach {city ->
                TextButton(onClick={controller.select(city)},modifier=Modifier.fillMaxWidth()){Text("${city.name} · ${city.region}")}
            }
            controller.city?.let {city ->
                Text("شهر: ${city.name} · ${city.region}")
                TextButton(enabled=!controller.busy,onClick={scope.launch {controller.refresh()}},modifier=Modifier.testTag("weather-refresh")){Text("دریافت / تازه‌سازی وضعیت فعلی")}
            }
            if(controller.busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            controller.error?.let {Text(it,color=MaterialTheme.colorScheme.error)}
            controller.reading?.let {reading ->
                Text("${reading.temperature} °C · ${reading.description()} · WMO ${reading.code}\nزمان محلیِ گزارش: ${reading.observed}")
                Text(if(reading.fresh(now))"دریافت‌شده در یک ساعت اخیر" else "کش قدیمی؛ برای وضعیت تازه دوباره دریافت کنید. جلوهٔ خودکار روی دادهٔ قدیمی اعمال نمی‌شود.",style=MaterialTheme.typography.bodySmall)
            }
            controller.reading?.forecast?.forEach {day ->
                Text("${day.date} · ${day.description()} · ${day.minimum} تا ${day.maximum} °C",style=MaterialTheme.typography.bodySmall)
            }
            Row {
                Checkbox(controller.manualEffects,{controller.manual(it)},modifier=Modifier.testTag("weather-manual-effects"))
                Text("انتخاب دستی جلوه برای تست (پیش‌فرض روشن)",modifier=Modifier.weight(1f))
            }
            Text("اگر انتخاب دستی خاموش باشد، گزارش تازه جلوهٔ سازگار را انتخاب می‌کند. برای وضعیت ابریِ بدون جلوهٔ اختصاصی، خطا یا کش قدیمی، جلوهٔ دستی فعلی حفظ می‌شود. تنظیمات دستی هیچ‌وقت بازنویسی نمی‌شوند.",style=MaterialTheme.typography.bodySmall)
        }
        Text("Weather data: Open-Meteo.com · CC BY 4.0. مناسب نسخهٔ شخصی؛ شرایط سرویس/مجوز انتشار تجاری باید پیش از فروش بررسی شود. این بخش وضعیت فعلی و پیش‌بینی حداکثر پنج روز را نشان می‌دهد؛ تاریخ‌ها محلیِ شهرند.",style=MaterialTheme.typography.bodySmall)
    } else Text("حالت دستی فعال است؛ انتخاب جلوه در پایین برای تست در دسترس است و هیچ درخواست آب‌وهوایی ارسال نمی‌شود.",style=MaterialTheme.typography.bodySmall)
}
