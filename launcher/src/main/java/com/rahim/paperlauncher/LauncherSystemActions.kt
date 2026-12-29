package com.rahim.paperlauncher

import android.accessibilityservice.AccessibilityService
import android.app.AlertDialog
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

/** Optional command-only service: no event subscriptions, content access, storage or networking. */
class LauncherSystemActions:AccessibilityService() {
    override fun onServiceConnected() { instance=this }
    override fun onAccessibilityEvent(event:AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit
    override fun onDestroy() {if(instance===this)instance=null;super.onDestroy()}
    companion object {
        @Volatile private var instance:LauncherSystemActions?=null
        fun request(activity:Activity,lock:Boolean) {
            if(lock && Build.VERSION.SDK_INT<28) {
                Toast.makeText(activity,"قفل با این روش به اندروید ۹ یا جدیدتر نیاز دارد.",Toast.LENGTH_LONG).show();return
            }
            val service=instance
            if(service!=null) {
                val success=service.performGlobalAction(if(lock)GLOBAL_ACTION_LOCK_SCREEN else GLOBAL_ACTION_NOTIFICATIONS)
                if(!success)Toast.makeText(activity,"اندروید این فرمان را اجرا نکرد؛ محدودیت دستگاه یا تنظیمات دسترسی را بررسی کنید.",Toast.LENGTH_LONG).show()
                return
            }
            AlertDialog.Builder(activity).setTitle("دسترسی اختیاری برای قفل و اعلان‌ها")
                .setMessage("برای قفل واقعی صفحه و بازکردن پنل اعلان، می‌توانید سرویس FasaLauncher را در تنظیمات دسترس‌پذیری اندروید فعال کنید. این سرویس متن صفحه، اعلان‌ها یا لمس‌های شما را نمی‌خواند و ذخیره یا ارسال نمی‌کند؛ فقط همین دو فرمان سیستمی را اجرا می‌کند. رمز و امنیت قفل اندروید تغییر نمی‌کند. فعال‌کردن کاملاً اختیاری است و هر زمان از همان تنظیمات قابل لغو است. پس از فعال‌سازی، حرکت را دوباره انجام دهید.")
                .setNegativeButton("فعلاً نه",null)
                .setPositiveButton("رفتن به تنظیمات") {_,_->
                    try {activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
                    catch(_:android.content.ActivityNotFoundException) {Toast.makeText(activity,"تنظیمات دسترس‌پذیری در دسترس نیست.",Toast.LENGTH_LONG).show()}
                }.show()
        }
    }
}
