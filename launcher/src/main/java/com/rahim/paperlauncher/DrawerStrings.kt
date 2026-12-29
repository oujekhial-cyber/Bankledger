package com.rahim.paperlauncher

import android.content.res.Configuration
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Composable internal fun drawerText(text:String):String {
    val context=LocalContext.current
    val language=LocalDockLanguage.current
    val resources=remember(context,language) {context.createConfigurationContext(Configuration(context.resources.configuration).apply {setLocale(Locale(language))}).resources}
    return drawerTextIds[text]?.let {resources.getString(it)} ?: text
}
internal fun drawerCategoryTitle(id:String)=when(id) {
    "all"->"همه";"games"->"بازی‌ها";"audio"->"صدا و موسیقی";"video"->"ویدیو";"photos"->"عکس";"social"->"اجتماعی";
    "news"->"خبر";"maps"->"نقشه";"productivity"->"بهره‌وری";"accessibility"->"دسترس‌پذیری";else->"سایر"
}
private val drawerTextIds=mapOf(
    "همه" to R.string.drawer_text_0,
    "اخیر" to R.string.drawer_text_1,
    "پرتکرار" to R.string.drawer_text_2,
    "نمای فهرستی" to R.string.drawer_text_3,
    "نمای شبکه‌ای" to R.string.drawer_text_4,
    "پوشهٔ جدید" to R.string.drawer_text_5,
    "تنظیمات فهرست" to R.string.drawer_text_6,
    "جستجو" to R.string.drawer_text_7,
    "اخیر و پرتکرار فقط بر اساس اجرا از همین لانچر است؛ دسترسی مصرف سیستم درخواست نمی‌شود." to R.string.drawer_text_8,
    "برنامه‌ای پیدا نشد" to R.string.drawer_text_9,
    "جستجوی برنامه‌ها" to R.string.drawer_text_10,
    "پاک‌کردن" to R.string.drawer_text_11,
    "نام پوشه" to R.string.drawer_text_12,
    "ذخیرهٔ نام" to R.string.drawer_text_13,
    "انتخاب برنامه‌های پوشه" to R.string.drawer_text_14,
    "پوشه خالی است یا اعضای آن فعلاً در دسترس نیستند." to R.string.drawer_text_15,
    "حذف پوشه و حفظ برنامه‌ها" to R.string.drawer_text_16,
    "بستن پوشه" to R.string.drawer_text_17,
    "حذف پوشه؟" to R.string.drawer_text_18,
    "فقط گروه‌بندی برداشته می‌شود؛ برنامه‌ها به فهرست اصلی برمی‌گردند و حذف نمی‌شوند." to R.string.drawer_text_19,
    "حذف پوشه" to R.string.drawer_text_20,
    "انصراف" to R.string.drawer_text_21,
    "پوشه" to R.string.drawer_text_22,
    "ساخت پوشه" to R.string.drawer_text_23,
    "فهرست برنامه‌ها" to R.string.drawer_text_24,
    "زبان فهرست" to R.string.drawer_text_25,
    "این تنظیمات مستقل از خانه و داک‌اند؛ نام برنامه‌ها از سیستم گرفته می‌شود." to R.string.drawer_text_26,
    "نوع نمایش" to R.string.drawer_text_27,
    "شبکه‌ای" to R.string.drawer_text_28,
    "فهرستی" to R.string.drawer_text_29,
    "مرتب‌سازی فهرست" to R.string.drawer_text_30,
    "نام" to R.string.drawer_text_31,
    "تازه نصب‌شده" to R.string.drawer_text_32,
    "آخرین اجرا در لانچر" to R.string.drawer_text_33,
    "پرتکرار در لانچر" to R.string.drawer_text_34,
    "دسته‌بندی خودکار" to R.string.drawer_text_35,
    "دسته‌بندی از اطلاعات اعلام‌شدهٔ برنامه در اندروید است؛ موارد بدون اطلاعات در «سایر» قرار می‌گیرند." to R.string.drawer_text_36,
    "ستون‌های فهرست" to R.string.drawer_text_37,
    "آیکون فهرست (dp)" to R.string.drawer_text_38,
    "ارتفاع کارت فهرست (dp)" to R.string.drawer_text_39,
    "نوشتهٔ فهرست (sp)" to R.string.drawer_text_40,
    "فاصلهٔ فهرست (dp)" to R.string.drawer_text_41,
    "نام برنامه‌ها در شبکه" to R.string.drawer_text_42,
    "سرصفحه‌های الفبایی" to R.string.drawer_text_43,
    "ریل حروف با بزرگ‌نمایی" to R.string.drawer_text_44,
    "جستجوی همیشگی فهرست" to R.string.drawer_text_45,
    "مدت ورود و خروج فهرست (ms)" to R.string.drawer_text_46,
    "خاموشی انیمیشن سیستم و لانچر رعایت می‌شود. آمار اخیر/پرتکرار محلی است و مجوز مصرف سیستم نمی‌خواهد." to R.string.drawer_text_47,
    "بازنشانی ظاهر فهرست بدون حذف پوشه‌ها" to R.string.drawer_text_48,
    "بازی‌ها" to R.string.drawer_text_49,
    "صدا و موسیقی" to R.string.drawer_text_50,
    "ویدیو" to R.string.drawer_text_51,
    "عکس" to R.string.drawer_text_52,
    "اجتماعی" to R.string.drawer_text_53,
    "خبر" to R.string.drawer_text_54,
    "نقشه" to R.string.drawer_text_55,
    "بهره‌وری" to R.string.drawer_text_56,
    "دسترس‌پذیری" to R.string.drawer_text_57,
    "سایر" to R.string.drawer_text_58,
)
